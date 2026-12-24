package local.focuspad;

import android.app.*;
import android.content.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;

final class Safety {
 static final int VERIFY=61;
 static final String WIFI="managedWifi", WAS_ON="wasWifiOn", RETRY="retryRestore";
 static final String CHANGE=UserManager.DISALLOW_CHANGE_WIFI_STATE;
 static WifiManager radio(Context c){return c.getApplicationContext().getSystemService(WifiManager.class);}
 static boolean restricted(Context c){return c.getSystemService(UserManager.class).hasUserRestriction(CHANGE);}
 static boolean supported(Context c){return Build.VERSION.SDK_INT>=33&&c.getPackageManager().hasSystemFeature("android.hardware.wifi")&&radio(c)!=null;}
 static boolean exact(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static String wifiStatus(Context c){
  if(!supported(c))return "此设备不支持强制关闭";
  int state=radio(c).getWifiState();
  return (state==3?"已开":state==1?"已关":"切换中")+(restricted(c)?" · 开关已限制":" · 开关可用");
 }
 static void panel(Main a){
  boolean own=Managed.owner(a), admin=Managed.manager(a).isAdminActive(Managed.admin(a));
  boolean alarm=exact(a);
  String state="留白设备所有者     "+(own?"已激活":"未激活")+"\n设备管理员             "+(admin?"已激活":"未激活")+"\n精确闹钟                 "+(alarm?"可用":"未授权")+"\nWi-Fi                       "+wifiStatus(a);
  if(own)state+="\n\n"+Daily.status(a)+(Daily.testing(a.p)?" · 测试中":"");
  if(!own)state+="\n\n强制关闭 Wi-Fi、全局禁装和锁定任务需要设备所有者。";
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("设备管理").setMessage(state);
  if(own){
   b.setNegativeButton("退出管理",(d,i)->leave(a));
   b.setPositiveButton(alarm?"选择策略":"闹钟授权",(d,i)->{
    if(alarm)Managed.options(a);
    else try{a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+a.getPackageName())));}catch(Exception ex){a.toast("请在系统设置中允许精确闹钟");}
   });
  }else b.setPositiveButton("关闭",null);
  AlertDialog dialog=b.show();
  if(Daily.testing(a.p)){final String base=state.split("\\n\\n")[0];a.h.post(new Runnable(){public void run(){if(!dialog.isShowing()||a.isDestroyed())return;long left=Math.max(0,(a.p.getLong(Daily.TEST,0)-SystemClock.elapsedRealtime()+999)/1000);dialog.setMessage(base+"\n\n"+Daily.status(a)+(left>0?" · "+Schedule.durationText(left):""));if(left>0||a.p.contains(Managed.ACTIVE))a.h.postDelayed(this,1000);}});}
 }
 static boolean clean(Main a){
  return !a.p.contains(Managed.ACTIVE)&&!a.p.contains(SystemPause.KEY)&&!SystemPause.running&&!Offline.running&&
   Schedule.seconds(a.p)==0&&!a.p.getBoolean("daily",false)&&
   a.getSystemService(ActivityManager.class).getLockTaskModeState()==0&&
   Managed.manager(a).getLockTaskPackages(Managed.admin(a)).length==0&&
   !a.getSystemService(UserManager.class).hasUserRestriction(UserManager.DISALLOW_INSTALL_APPS)&&!restricted(a);
 }
 static void leave(Main a){
  if(!Managed.owner(a))return;
  try{
   if(!clean(a)){a.toast("仍有计划或限制，请等限制解除后再退出");return;}
   new AlertDialog.Builder(a).setTitle("解除留白的设备所有者身份？")
    .setMessage("仅适用于自己的测试设备。系统可能拒绝退出，残留策略也可能需要额外处理。重新激活需重新配置。独立防卸载请单独关闭。此操作不会调用抹除设备。")
    .setNegativeButton("取消",null).setPositiveButton("验证身份",(d,i)->{
      Intent auth=a.getSystemService(KeyguardManager.class).createConfirmDeviceCredentialIntent("退出留白设备管理","验证后需要再次确认");
      if(auth==null){a.toast("请先设置系统锁屏凭据");return;}
      try{a.awaitAuth=true;a.startActivityForResult(auth,VERIFY);}catch(Exception e){a.awaitAuth=false;a.toast("系统身份验证不可用");}
    }).show();
  }catch(Exception e){a.toast("无法确认设备策略，已停止退出");}
 }
 static void verified(Main a){
  long deadline=SystemClock.elapsedRealtime()+30000;
  new AlertDialog.Builder(a).setTitle("最后确认").setMessage("解除后留白将失去整机管理权限。请在 30 秒内确认。")
   .setNegativeButton("取消",null).setPositiveButton("解除管理",(d,i)->{
    try{
     if(SystemClock.elapsedRealtime()>deadline||!Managed.owner(a)||!clean(a)){a.toast("验证过期或限制尚未恢复");return;}
     Managed.manager(a).clearDeviceOwnerApp(a.getPackageName());
     if(Managed.owner(a)){a.toast("系统未解除设备管理");return;}
     clearOptions(a.p);a.draw();a.toast("已确认解除设备所有者身份");
    }catch(Exception e){a.toast("无法确认解除结果，请重新查看设备管理状态");}
   }).show();
 }
 static void clearOptions(SharedPreferences p){p.edit().remove(WIFI).remove(Managed.SOLO).remove("soloTask").remove(Managed.LOCK).remove(Managed.INSTALL).apply();}
}

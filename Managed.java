package local.focuspad;
import android.app.*;
import android.net.wifi.WifiManager;
import android.app.admin.*;
import android.content.*;
import android.os.*;
import java.util.*;

public final class Managed extends DeviceAdminReceiver {
 static final String SOLO="soloLock", PREV="previousFeatures";
 static boolean solo(SharedPreferences p){return (p.getInt(ACTIVE,0)&9)==9&&!p.getBoolean(Safety.RETRY,false);}
 static final String ACTIVE="managedLease", INSTALL="managedInstall", LOCK="managedLock";
 static DevicePolicyManager manager(Context c){return c.getSystemService(DevicePolicyManager.class);}
 static ComponentName admin(Context c){return new ComponentName(c,Managed.class);}
 static boolean owner(Context c){return manager(c).isDeviceOwnerApp(c.getPackageName());}
 static PendingIntent expiry(Context c){
  return PendingIntent.getBroadcast(c,15,new Intent(c,Restore.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static int generation;
 static void options(Main a){
  if(a.p.getBoolean("daily",false)||a.p.contains(ACTIVE)||Schedule.seconds(a.p)>0){a.toast("请先结束当前计划");return;}
  if(!owner(a)){
   new AlertDialog.Builder(a).setTitle("设备未受留白管理")
    .setMessage("全局禁止安装和锁定任务白名单需要把留白配置为设备所有者。这台设备尚未配置。普通设备管理员和 Shizuku 授权都不能替代。\n\n当前可使用系统暂停和安装界面拦截。")
    .setPositiveButton("知道了",null).show();return;
  }
  boolean[] flags={a.p.getBoolean(INSTALL,false),a.p.getBoolean(LOCK,false),Safety.supported(a)&&a.p.getBoolean(Safety.WIFI,false)};
  new AlertDialog.Builder(a).setTitle("锁机策略 · 单次与每日")
   .setMultiChoiceItems(Safety.supported(a)?new String[]{"禁止安装应用","白名单锁定（单应用优先）","关闭 Wi-Fi 并锁定开关"}:new String[]{"禁止安装应用","白名单锁定（单应用优先）"},Arrays.copyOf(flags,Safety.supported(a)?3:2),(d,i,on)->flags[i]=on)
   .setPositiveButton("保存",(d,i)->{a.p.edit().putBoolean(INSTALL,flags[0]).putBoolean(LOCK,flags[1]).putBoolean(Safety.WIFI,flags[2]).apply();a.draw();})
   .setNegativeButton("取消",null).show();
 }
 static boolean requested(Main a){
  return a.p.getBoolean(SOLO,false)||a.p.getBoolean(Safety.WIFI,false)||a.p.getBoolean(INSTALL,false)||a.p.getBoolean(LOCK,false);
 }
 static String describe(Main a){
  return (a.p.getBoolean(Safety.WIFI,false)?"将关闭 Wi-Fi 并锁定开关，结束后恢复原开关状态。移动数据不受影响。":"")+(a.p.getBoolean(INSTALL,false)?"系统禁止安装。":"")+(a.p.getBoolean(SOLO,false)?"只允许留白，到点自动解锁。":a.p.getBoolean(LOCK,false)?"锁定任务期间请用返回键回到留白。":"");
 }
 static boolean begin(Main a,int minutes){
  if(a.p.contains(ACTIVE)){a.toast("请先恢复上次设备策略");return false;}
  if(!requested(a))return true;
  if(!owner(a)||minutes<=0){a.toast("请检查设备所有者和计划时长");return false;}
  return apply(a,60L*minutes,false);
 }
 static boolean apply(Context a,long seconds,boolean test){
  return apply(a,seconds,test,false);
 }
 static boolean apply(Context a,long seconds,boolean test,boolean pomodoro){
  SharedPreferences p=Guard.prefs(a);
  if(seconds<=0||p.contains(ACTIVE)||!owner(a))return false;
  DevicePolicyManager d=manager(a);ComponentName n=admin(a);
  boolean solo=!test&&(pomodoro||p.getBoolean(SOLO,false));
  boolean lock=solo||(!test&&p.getBoolean(LOCK,false)), install=!pomodoro&&(test||p.getBoolean(INSTALL,false));
  try{
   AlarmManager alarm=a.getSystemService(AlarmManager.class);
   if(Build.VERSION.SDK_INT>=31&&!alarm.canScheduleExactAlarms()){SystemPause.note(a,"请先在系统设置中允许留白使用精确闹钟");return false;}
   if(lock&&(d.getLockTaskPackages(n).length!=0||a.getSystemService(ActivityManager.class).getLockTaskModeState()!=0)){
    SystemPause.note(a,"已有锁定任务配置，未覆盖");return false;
   }
   if(install&&a.getSystemService(UserManager.class).hasUserRestriction(UserManager.DISALLOW_INSTALL_APPS)){
    SystemPause.note(a,"已存在禁装策略，未覆盖");return false;
   }
   boolean wifi=!pomodoro&&!test&&p.getBoolean(Safety.WIFI,false);
   boolean wasOn=false;
   if(wifi){
    if(!Safety.supported(a)||Safety.restricted(a)){SystemPause.note(a,"Wi-Fi 不可管理或已受限，未覆盖");return false;}
    int state=Safety.radio(a).getWifiState();
    if(state!=WifiManager.WIFI_STATE_ENABLED&&state!=WifiManager.WIFI_STATE_DISABLED){SystemPause.note(a,"请等待 Wi-Fi 切换完成");return false;}
    wasOn=state==WifiManager.WIFI_STATE_ENABLED;
   }
   if(!p.edit().putInt(PREV,solo?d.getLockTaskFeatures(n):-1).remove(Daily.ERROR).putLong(Daily.TEST,test?SystemClock.elapsedRealtime()+60000:0).putBoolean(Safety.WAS_ON,wasOn).remove(Safety.RETRY).putInt(ACTIVE,(solo?8:0)|(lock?1:0)|(install?2:0)|(wifi?4:0)).commit())return false;
   int token=++generation;
   alarm.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,SystemClock.elapsedRealtime()+1000L*seconds,expiry(a));
   if(wifi){
    if(wasOn&&!Safety.radio(a).setWifiEnabled(false))throw new IllegalStateException();
    d.addUserRestriction(n,Safety.CHANGE);
    if(!Safety.restricted(a))throw new IllegalStateException();
    checkRadio(a.getApplicationContext(),token,0);
   }
   if(install){
    d.addUserRestriction(n,UserManager.DISALLOW_INSTALL_APPS);
    if(!a.getSystemService(UserManager.class).hasUserRestriction(UserManager.DISALLOW_INSTALL_APPS))throw new IllegalStateException();
   }
   if(lock){
    Set<String> allow=new HashSet<>();
    if(solo){
     int features=DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS|DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD;
     if(Build.VERSION.SDK_INT>=30)features|=DevicePolicyManager.LOCK_TASK_FEATURE_BLOCK_ACTIVITY_START_IN_TASK;
     d.setLockTaskFeatures(n,features);
     if(d.getLockTaskFeatures(n)!=features)throw new IllegalStateException();
    }
    if(!solo&&!p.getBoolean("sleep",false))for(String id:p.getStringSet("allow",Main.defaults()))
     if(!(Guard.isStore(id)&&p.getBoolean("store",true))&&a.getPackageManager().getLaunchIntentForPackage(id)!=null)allow.add(id);
    allow.add(a.getPackageName());d.setLockTaskPackages(n,allow.toArray(new String[0]));
    if(solo&&d.getLockTaskPackages(n).length!=1)throw new IllegalStateException();
    if(!d.isLockTaskPermitted(a.getPackageName()))throw new IllegalStateException();
    if(a instanceof Main)((Main)a).startLockTask();
    else{
     ActivityOptions opts=ActivityOptions.makeBasic().setLockTaskEnabled(true);
     a.startActivity(new Intent(a,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),opts.toBundle());
    }
    Context app=a.getApplicationContext();
    SystemPause.ui.postDelayed(()->{
     if(token==generation&&app.getSystemService(ActivityManager.class).getLockTaskModeState()!=ActivityManager.LOCK_TASK_MODE_LOCKED)
      Daily.fail(app,"系统未确认锁定任务，已停止计划并请求恢复");
    },5000);
   }
   return true;
  }catch(RuntimeException e){restore(a);SystemPause.note(a,"系统未确认策略，已请求撤销");return false;}
 }
 static void checkRadio(Context c,int token,int count){
  SystemPause.ui.postDelayed(()->{
   SharedPreferences p=Guard.prefs(c);
   if(generation!=token||(p.getInt(ACTIVE,0)&4)==0)return;
   try{
    if(Safety.restricted(c)&&Safety.radio(c).getWifiState()==WifiManager.WIFI_STATE_DISABLED)return;
    if(count<9){checkRadio(c,token,count+1);return;}
   }catch(RuntimeException ignored){}
   Daily.fail(c,"未能确认 Wi-Fi 已关闭，已停止计划并请求恢复");
  },800);
 }
 static synchronized void restore(Context c){restore(c,0);}
 static synchronized void restore(Context c,int attempt){
  SharedPreferences p=Guard.prefs(c);
  int mode=p.getInt(ACTIVE,0);if(mode==0)return;
  int token=++generation;
  DevicePolicyManager d=manager(c);ComponentName n=admin(c);
  if((mode&4)!=0)try{
   if(Safety.restricted(c))d.clearUserRestriction(n,Safety.CHANGE);
   if(!Safety.restricted(c)){
    boolean wasOn=p.getBoolean(Safety.WAS_ON,false);
    int current=Safety.radio(c).getWifiState();
    if(current==(wasOn?WifiManager.WIFI_STATE_ENABLED:WifiManager.WIFI_STATE_DISABLED))mode&=~4;
    else if(current==WifiManager.WIFI_STATE_ENABLED||current==WifiManager.WIFI_STATE_DISABLED)Safety.radio(c).setWifiEnabled(wasOn);
   }
  }catch(RuntimeException ignored){}
  if((mode&1)!=0||(mode&8)!=0){Main m=Main.current;if(m!=null)try{m.stopLockTask();}catch(RuntimeException ignored){}}
  if((mode&1)!=0)try{
   d.setLockTaskPackages(n,new String[0]);
   if(d.getLockTaskPackages(n).length==0)mode&=~1;
  }catch(RuntimeException ignored){}
  if((mode&8)!=0)try{
   int prev=p.getInt(PREV,-1);
   if(prev>=0)d.setLockTaskFeatures(n,prev);
   if(prev<0||d.getLockTaskFeatures(n)==prev)mode&=~8;
  }catch(RuntimeException ignored){}
  if((mode&2)!=0)try{
   d.clearUserRestriction(n,UserManager.DISALLOW_INSTALL_APPS);
   if(!c.getSystemService(UserManager.class).hasUserRestriction(UserManager.DISALLOW_INSTALL_APPS))mode&=~2;
  }catch(RuntimeException ignored){}
  if(mode==0){
   p.edit().remove(ACTIVE).remove(PREV).remove(Daily.TEST).remove(Safety.RETRY).remove(Safety.WAS_ON).commit();c.getSystemService(AlarmManager.class).cancel(expiry(c));
  }else{
   p.edit().putInt(ACTIVE,mode).putBoolean(Safety.RETRY,true).commit();
   Context app=c.getApplicationContext();
   if(attempt<8)SystemPause.ui.postDelayed(()->{if(token==generation)restore(app,attempt+1);},1000);
   else SystemPause.note(c,"仍有策略未恢复，请在设备管理中重试");
   try{c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,SystemClock.elapsedRealtime()+60000,expiry(c));}catch(Exception ignored){}
  }
 }
}

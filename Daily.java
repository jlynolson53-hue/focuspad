package local.focuspad;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.*;

final class Daily {
 static final String ENABLED="dailyDevice", WAKE="local.focuspad.NEXT", TEST="testUntil", ERROR="policyError";
 static PendingIntent alarm(Context c){
  return PendingIntent.getBroadcast(c,17,new Intent(c,Restore.class).setAction(WAKE),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static void cancel(Context c){
  Guard.prefs(c).edit().remove(ENABLED).apply();
  c.getSystemService(AlarmManager.class).cancel(alarm(c));
 }
 static long next(long now,int minute){
  Calendar cal=Calendar.getInstance();cal.setTimeInMillis(now);
  cal.set(Calendar.HOUR_OF_DAY,minute/60);cal.set(Calendar.MINUTE,minute%60);
  cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
  if(cal.getTimeInMillis()<=now)cal.add(Calendar.DATE,1);
  return cal.getTimeInMillis();
 }
 static boolean enabled(SharedPreferences p){return p.getBoolean("daily",false)&&p.getBoolean(ENABLED,false);}
 static void fail(Context c,String reason){
  SharedPreferences p=Guard.prefs(c);
  if(p.contains("journalStart"))new Journal(p).finish();
  cancel(c);Schedule.stop(p);Schedule.disarm(c);Managed.restore(c);c.stopService(new Intent(c,Offline.class));
  p.edit().putString(ERROR,reason).apply();SystemPause.note(c,reason);
 }
 static void sync(Context c){
  SharedPreferences p=Guard.prefs(c);
  if(!enabled(p))return;
  try{
   if(!Managed.owner(c)||!Safety.exact(c))throw new IllegalStateException();
   long remaining=Schedule.seconds(p);
   int boundary=remaining>0?p.getInt("b",420):p.getInt("a",1320);
   c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
      next(System.currentTimeMillis(),boundary),alarm(c));
   if(remaining==0){
    Managed.restore(c);c.stopService(new Intent(c,Offline.class));return;
   }
   if(!p.contains(Managed.ACTIVE)&&!Managed.apply(c,remaining,false))throw new IllegalStateException();
  }catch(RuntimeException ex){fail(c,"每日策略未能生效，计划已停止。请检查权限及恢复状态。");}
 }
 static String status(Context c){
  SharedPreferences p=Guard.prefs(c);
  if(p.getBoolean(Safety.RETRY,false))return "恢复中 · 请核对设备状态";
  int mode=p.getInt(Managed.ACTIVE,0);
  if(mode==0)return enabled(p)?"等待每日计划":p.getString(ERROR,"未施加设备限制");
  ArrayList<String> list=new ArrayList<>();
  if((mode&2)!=0)list.add(c.getSystemService(UserManager.class).hasUserRestriction(UserManager.DISALLOW_INSTALL_APPS)?"已禁止安装":"禁装未确认");
  if((mode&4)!=0)list.add("Wi-Fi "+Safety.wifiStatus(c));
  if((mode&1)!=0)list.add(c.getSystemService(ActivityManager.class).getLockTaskModeState()==ActivityManager.LOCK_TASK_MODE_LOCKED?"任务已锁定":"等待任务锁定");
  return String.join("  ·  ",list);
 }
 static void test(Main a){
  new Frost(a).setTitle("测试禁装 1 分钟？").setMessage("仅限制安装和更新。不会启动锁定任务、断网或更改已保存的策略。到点自动解除。")
   .setNegativeButton("取消",null).setPositiveButton("开始测试",(d,i)->{
    if(!Managed.owner(a)||!Safety.exact(a)||!Safety.clean(a)||a.p.contains("journalStart")){a.toast("请检查精确闹钟权限并先结束其他限制");return;}
    if(Managed.apply(a,60,true)){a.draw();Safety.panel(a);}
   }).show();
 }
 static boolean testing(SharedPreferences p){return p.getLong(TEST,0)>SystemClock.elapsedRealtime();}
 static void resume(Main a){
  SharedPreferences p=a.p;
  if(p.getBoolean(Safety.RETRY,false))Managed.restore(a);
  else if(enabled(p))sync(a);
  else if(Schedule.seconds(p)==0&&!testing(p))Managed.restore(a);
 }
}

package local.focuspad;
import android.content.*;
public final class Restore extends BroadcastReceiver {
 public void onReceive(Context c,Intent intent){
  Schedule.init(c);
  SharedPreferences p=Guard.prefs(c);
  String action=intent.getAction();
  if(Daily.enabled(p)){
   if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
    if(p.contains(Managed.ACTIVE))Daily.fail(c,"重启或更新后已停止正在执行的设备计划，请重新确认");
   }
   if(p.getBoolean(Safety.RETRY,false))Managed.restore(c);
   Daily.sync(c);
  }else if(Daily.WAKE.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action))return;
  else if(p.contains(Managed.ACTIVE)){
   if(p.contains("journalStart"))new Journal(p).finish();
   if(!p.getBoolean(Safety.RETRY,false))Schedule.stop(p);
   c.stopService(new Intent(c,Offline.class));
   Managed.restore(c);
  }
  if(!SystemPause.running&&Guard.prefs(c).contains(SystemPause.KEY)){
   PendingResult pending=goAsync();
   SystemPause.ui.postDelayed(()->SystemPause.worker.execute(()->{
    try{if(!SystemPause.running)SystemPause.recover(c);}finally{pending.finish();}
   }),1800);
  }
 }
}

package local.focuspad;
import android.accessibilityservice.*;
import android.content.*;
import android.content.pm.*;
import android.view.accessibility.*;
import android.os.*;
import android.net.*;
import java.util.*;
public class Guard extends AccessibilityService {
 static Guard live;
 static String issue="";
 Handler handler=new Handler(Looper.getMainLooper());
 Set<String> apps=new HashSet<>(),safe=new HashSet<>();
 String current="";
 boolean active,requested;
 long refresh;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("plan",0);}
 static int minute(){Calendar c=Calendar.getInstance();return c.get(11)*60+c.get(12);}
 static long left(SharedPreferences p){
  return (Schedule.seconds(p)+59)/60;
 }
 static boolean isStore(String id){
  return Arrays.asList("com.android.vending","com.hihonor.appmarket","com.huawei.appmarket","com.android.packageinstaller","com.google.android.packageinstaller","com.hihonor.appmarket.car").contains(id);
 }
 static Intent launch(){return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);}
 void scan(){
  apps.clear();
  for(ResolveInfo i:getPackageManager().queryIntentActivities(launch(),0))apps.add(i.activityInfo.packageName);
  refresh=SystemClock.elapsedRealtime();
 }
 public void onServiceConnected(){
  Schedule.init(this);SystemPause.resume(this);live=this;
  safe.addAll(Arrays.asList(getPackageName(),"android","com.android.systemui","com.android.settings","com.android.permissioncontroller","com.google.android.permissioncontroller","com.hihonor.android.launcher","com.android.dialer","com.android.phone","com.android.emergency","com.android.server.telecom"));
  ResolveInfo home=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0);
  if(home!=null)safe.add(home.activityInfo.packageName);
  scan();handler.removeCallbacks(loop);loop.run();
 }
 Runnable loop=new Runnable(){public void run(){tick();handler.postDelayed(this,1500);}};
 void tick(){
  SharedPreferences p=prefs(this);
  boolean now=left(p)>0&&!p.getBoolean("simple",false);
  if(now&&(!active||SystemClock.elapsedRealtime()-refresh>30000))scan();
  if(now&&!active&&!current.isEmpty())check(current);
  if(active!=now&&Daily.enabled(p))Daily.sync(this);
  else if(!now&&active&&p.contains(Managed.ACTIVE)&&!Daily.testing(p))Managed.restore(this);
  active=now;
  boolean need=now&&!p.contains("journalStart")&&p.getBoolean("offline",false);
  if(need&&!requested){
   requested=true;
   try{
    if(VpnService.prepare(this)!=null)issue="VPN 授权失效，未断网";
    else startForegroundService(new Intent(this,Offline.class));
   }catch(Exception e){issue="无法启动本地 VPN";}
  }
  if(!need)issue="";
  if(!need&&requested){requested=false;stopService(new Intent(this,Offline.class));}
 }
 void check(String id){
  SharedPreferences p=prefs(this);
  if(p.getBoolean("simple",false))return;boolean store=isStore(id);
  if(Plan.block(safe.contains(id),store,p.getBoolean("store",true),!p.contains("journalStart")&&p.getBoolean("sleep",false),apps.contains(id)||getPackageManager().getLaunchIntentForPackage(id)!=null,p.getStringSet("allow",Main.defaults()).contains(id)))performGlobalAction(GLOBAL_ACTION_HOME);
 }
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(e.getPackageName()==null)return;
  current=e.getPackageName().toString();
  if(left(prefs(this))>0)check(current);
 }
 public void onInterrupt(){}
 public void onDestroy(){handler.removeCallbacks(loop);live=null;stopService(new Intent(this,Offline.class));super.onDestroy();}
}

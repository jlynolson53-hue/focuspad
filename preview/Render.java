package local.focuspad;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;
import java.util.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=37,qualifiers="zh-rCN-sw768dp-w1200dp-h768dp-land-400dpi",manifest=Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Render {
 Main a;
 void check(String id, View v){
  if(v instanceof TextView){
   TextView tv=(TextView)v;
   if(tv.getLayout()!=null && tv.getLayout().getHeight()>tv.getHeight()-tv.getPaddingTop()-tv.getPaddingBottom()+1)
    System.out.println("CLIP "+id+" "+tv.getText()+" "+tv.getWidth()+" "+tv.getHeight()+" textHeight="+tv.getLayout().getHeight());
   if(tv.getLineCount()>1) System.out.println("Wrap "+id+" "+tv.getText()+" lines="+tv.getLineCount());
  }
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)check(id,((ViewGroup)v).getChildAt(i));
 }
 View find(View v,String name){
  if(v instanceof TextView&&((TextView)v).getText().toString().equals(name))return v;
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
   View match=find(((ViewGroup)v).getChildAt(i),name);if(match!=null)return match;
  }
  return null;
 }
 void tap(String name){
  View v=find(a.findViewById(android.R.id.content),name);
  if(v==null||!v.performClick())throw new AssertionError("Missing button "+name);
 }
 void save(String id) throws Exception{
  System.out.println(id+" title="+(a.title==null?"":a.title.getText())+" repeat="+a.repeat+" parent="+(a.title==null?null:a.title.getParent()));
  View view=a.findViewById(android.R.id.content);
  int width=3000,height=1920;
  if(id.startsWith("portrait")){width=1920;height=3000;}
  if(id.startsWith("split")){width=1100;height=1900;}
  int status=80,nav=48;
  view.forceLayout();view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height-status-nav,View.MeasureSpec.EXACTLY));
  view.layout(0,0,width,height-status-nav);
  Bitmap bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(bmp);
  c.drawColor(a.getWindow().getStatusBarColor());c.translate(0,status);view.draw(c);
  try(FileOutputStream out=new FileOutputStream(id+".png")){bmp.compress(Bitmap.CompressFormat.PNG,100,out);}
  try(FileOutputStream out=new FileOutputStream(id+"-small.png")){Bitmap.createScaledBitmap(bmp,width*2/5,height*2/5,true).compress(Bitmap.CompressFormat.PNG,100,out);}
  System.out.println(id+" content="+view.getWidth()+"x"+view.getHeight()+" panel="+a.body.getWidth()+"x"+a.body.getHeight()+" dpi="+a.getResources().getDisplayMetrics().density+" start="+a.body.getTop());
  check(id,view);bmp.recycle();
 }
 void sample(String id,String name,int icon){
  PackageInfo pi=new PackageInfo();
  pi.packageName=id;
  ApplicationInfo app=new ApplicationInfo();app.packageName=id;app.nonLocalizedLabel=name;app.icon=icon;app.enabled=true;
  pi.applicationInfo=app;
  ActivityInfo ai=new ActivityInfo();ai.packageName=id;ai.applicationInfo=app;ai.name=id+".Home";ai.nonLocalizedLabel=name;ai.exported=true;ai.enabled=true;
  pi.activities=new ActivityInfo[]{ai};
  org.robolectric.shadows.ShadowPackageManager mgr=Shadows.shadowOf(a.getPackageManager());
  mgr.installPackage(pi);mgr.addOrUpdateActivity(ai);
  IntentFilter filter=new IntentFilter(Intent.ACTION_MAIN);filter.addCategory(Intent.CATEGORY_LAUNCHER);
  ResolveInfo ri=new ResolveInfo();ri.activityInfo=ai;ri.isDefault=true;ri.filter=filter;mgr.addResolveInfoForIntent(Guard.launch(),ri);mgr.addResolveInfoForIntent(Guard.launch().setPackage(id),ri);
  mgr.setApplicationIcon(id,a.getDrawable(icon));
 }
 void populate(){
  sample("com.plan.kot32.tomatotime","番茄ToDo",android.R.drawable.ic_menu_recent_history);
  sample("com.eusoft.eudic","欧路词典",android.R.drawable.ic_menu_search);
  sample("com.hihonor.calculator","计算器",android.R.drawable.ic_menu_manage);
  sample("local.notes","笔记",android.R.drawable.ic_menu_edit);
 }
 @Test public void show() throws Exception{
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();a=controller.get();
  a.p.edit().clear().commit();a.journal.seed();populate();a.draw();save("desk");a.tab=1;a.draw();save("home");System.out.println("actual "+a.actual());
  tap("45"); tap("每天重复");tap("睡眠模式");save("night");
  org.junit.Assert.assertEquals("22:00",a.title.getText().toString());
  controller.recreate();a=controller.get();
  org.junit.Assert.assertTrue(a.repeat);org.junit.Assert.assertEquals(45,a.minutes);
  System.out.println("recreated: retained 45 min, daily");
  a.minutes=25;
  a.repeat=false;a.p.edit().putBoolean("sleep",false).putLong("until",System.currentTimeMillis()+1334000).commit();
  Guard.live=new Guard();a.draw();save("timer");Guard.live=null;
  a.p.edit().clear().commit();
  a.getResources().getConfiguration().screenWidthDp=768;a.getResources().getConfiguration().screenHeightDp=1149;
  a.draw();save("portrait");
  a.getResources().getConfiguration().screenWidthDp=440;a.getResources().getConfiguration().screenHeightDp=709;
  a.draw();save("split");
 }
 @Test public void timersAndSearch() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();a.p.edit().clear().commit();a.journal.seed();a.draw();populate();
  AppList picker=new AppList(a);picker.show();picker.query.setText("番茄");
  Assert.assertEquals(1,picker.visible.size());Assert.assertTrue(picker.visible.contains("com.plan.kot32.tomatotime"));
  picker.query.setText("EUDIC");Assert.assertTrue(picker.visible.contains("com.eusoft.eudic"));
  picker.dialog.dismiss();
  Assert.assertEquals(3,a.journal.data("tasks").length());
  a.journal.add("练习",37,3,false);
  a.journal.save(3,Journal.entry("速写",30,3,true));
  Assert.assertTrue(a.journal.data("tasks").getJSONObject(3).getBoolean("done"));
  a.journal.save(3,null);
  Assert.assertEquals(3,a.journal.data("tasks").length());
  a.p.edit().putInt("delay",15).commit();
  tap("开始");Assert.assertTrue(a.p.getBoolean("simple",false));
  Assert.assertTrue(Schedule.seconds(a.p)>1490);
  tap("结束专注");Assert.assertFalse(a.exitDialog.getButton(-1).isEnabled());
  a.exitDialog.dismiss();
  a.p.edit().putInt("delay",0).putLong("until",System.currentTimeMillis()+1100000).putLong("uptimeEnd",android.os.SystemClock.elapsedRealtime()+1100000).commit();
  a.askStop();a.exitDialog.getButton(-1).performClick();
  Assert.assertFalse(a.journal.data("logs").getJSONObject(0).getBoolean("complete"));
  Assert.assertEquals(0,Schedule.seconds(a.p));
  a.startTask("背单词",15);
  a.p.edit().putLong("until",System.currentTimeMillis()-1).putLong("uptimeEnd",android.os.SystemClock.elapsedRealtime()-1).commit();
  a.h.removeCallbacks(a.clock);a.clock.run();
  Assert.assertEquals(2,a.journal.data("logs").length());Assert.assertTrue(a.journal.data("logs").getJSONObject(1).getBoolean("complete"));
  Assert.assertEquals(900,a.journal.data("logs").getJSONObject(1).getInt("seconds"));
  a.tab=2;a.draw();save("stats");
  a.tab=1;a.repeat=false;a.draw();a.minutes=720;a.update();
  Assert.assertEquals("12:00:00",a.title.getText().toString());
  Assert.assertEquals("1:00:00",Schedule.durationText(3600));
  Assert.assertEquals("59:59",Schedule.durationText(3599));
 }

 @Test public void restrictions() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();
  a.p.edit().clear().commit();
  Assert.assertFalse(Managed.owner(a));
  Assert.assertFalse(Managed.requested(a));
  Assert.assertTrue(SystemPause.validBatch("local.one local.two"));
  for(String value:new String[]{"local.one;id","local.one  local.two","local.one\n","local.one -x","local.one $(id)",""})
    Assert.assertFalse(SystemPause.validBatch(value));
  a.p.edit().putBoolean(Managed.INSTALL,true).commit();
  Assert.assertFalse(Managed.begin(a,1));
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));
  org.robolectric.shadows.ShadowDevicePolicyManager shadow=Shadows.shadowOf(Managed.manager(a));
  shadow.setDeviceOwner(Managed.admin(a));
  Assert.assertTrue(Managed.owner(a));
  Assert.assertFalse(Managed.begin(a,0));
  Shadows.shadowOf(a.getSystemService(android.app.AlarmManager.class)).setCanScheduleExactAlarms(true);
  Assert.assertTrue(Managed.begin(a,1));
  Assert.assertTrue(a.p.contains(Managed.ACTIVE));
  Assert.assertTrue(a.getSystemService(android.os.UserManager.class).hasUserRestriction(android.os.UserManager.DISALLOW_INSTALL_APPS));
  Managed.restore(a);
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));
  Assert.assertFalse(a.getSystemService(android.os.UserManager.class).hasUserRestriction(android.os.UserManager.DISALLOW_INSTALL_APPS));
  Managed.manager(a).setLockTaskPackages(Managed.admin(a),new String[]{a.getPackageName(),"local.notes"});
  Assert.assertTrue(Managed.manager(a).isLockTaskPermitted("local.notes"));
  Assert.assertFalse(Managed.manager(a).isLockTaskPermitted("local.other"));
  a.p.edit().putInt(Managed.ACTIVE,1).commit();
  new Restore().onReceive(a,new Intent(Intent.ACTION_BOOT_COMPLETED));
  Assert.assertFalse(Managed.manager(a).isLockTaskPermitted("local.notes"));
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));
 }
 @Test public void radioAndEscape() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();
  a.p.edit().clear().putBoolean(Safety.WIFI,true).commit();
  Shadows.shadowOf(a.getPackageManager()).setSystemFeature("android.hardware.wifi",true);
  Shadows.shadowOf(a.getSystemService(android.app.AlarmManager.class)).setCanScheduleExactAlarms(true);
  Assert.assertTrue(Safety.supported(a));
  Assert.assertFalse(Managed.begin(a,1));
  Shadows.shadowOf(Managed.manager(a)).setDeviceOwner(Managed.admin(a));
  Assert.assertTrue(Managed.owner(a));
  for(boolean on:new boolean[]{true,false}){
   Safety.radio(a).setWifiEnabled(on);
   Assert.assertEquals(on,Safety.radio(a).isWifiEnabled());
   Assert.assertTrue(Managed.begin(a,1));
   Schedule.start(a.p,1);
   Assert.assertTrue(Safety.restricted(a));
   Assert.assertFalse(Safety.radio(a).isWifiEnabled());
   Assert.assertFalse(Safety.clean(a));
   new Restore().onReceive(a,on?new Intent():new Intent(Intent.ACTION_BOOT_COMPLETED));
   Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
   Assert.assertFalse(Safety.restricted(a));
   Assert.assertEquals(on,Safety.radio(a).isWifiEnabled());
   Assert.assertFalse(a.p.contains(Managed.ACTIVE));
   Assert.assertEquals(0,Schedule.seconds(a.p));
   Assert.assertTrue(Safety.clean(a));
  }
  Managed.manager(a).addUserRestriction(Managed.admin(a),Safety.CHANGE);
  Assert.assertFalse(Managed.begin(a,1));
  Assert.assertTrue(Safety.restricted(a));
  Assert.assertFalse(Safety.clean(a));
  Managed.manager(a).clearUserRestriction(Managed.admin(a),Safety.CHANGE);
  a.onActivityResult(Safety.VERIFY,Activity.RESULT_CANCELED,null);
  Assert.assertTrue(Managed.owner(a));
  Safety.verified(a);
  org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
  Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  // Stock Robolectric 4.18.1 does not implement clearing ownership.
  Assert.assertTrue(Managed.owner(a));
  Assert.assertEquals("系统未解除设备管理",org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
  Assert.assertTrue(a.p.getBoolean(Safety.WIFI,false));
 }
 @Implements(android.app.admin.DevicePolicyManager.class)
 public static class ReleaseMock extends org.robolectric.shadows.ShadowDevicePolicyManager {
  boolean released;
  @Implementation public void clearDeviceOwnerApp(String pkg){
   if(!super.isDeviceOwnerApp(pkg))throw new SecurityException();
   released=true;
  }
  @Implementation public boolean isDeviceOwnerApp(String pkg){return !released&&super.isDeviceOwnerApp(pkg);}
 }
 @Test @Config(shadows={ReleaseMock.class})
 public void simulatedRelease() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();
  a.p.edit().clear().putBoolean(Safety.WIFI,true).commit();
  Shadows.shadowOf(Managed.manager(a)).setDeviceOwner(Managed.admin(a));
  Assert.assertTrue(Managed.owner(a));
  Safety.verified(a);
  org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
  Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  System.out.println("模拟退出结果 "+org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
  Assert.assertFalse(Managed.owner(a));
  Assert.assertFalse(Managed.requested(a));
 }
 @Test public void recurring() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();
  a.p.edit().clear().commit();
  Shadows.shadowOf(Managed.manager(a)).setDeviceOwner(Managed.admin(a));
  Shadows.shadowOf(a.getSystemService(android.app.AlarmManager.class)).setCanScheduleExactAlarms(true);
  Calendar start=Calendar.getInstance();start.set(2026,11,25,23,59,30);
  Calendar wake=(Calendar)start.clone();wake.setTimeInMillis(Daily.next(start.getTimeInMillis(),1));
  Assert.assertEquals(26,wake.get(Calendar.DAY_OF_MONTH));
  Assert.assertEquals(0,wake.get(Calendar.HOUR_OF_DAY));Assert.assertEquals(1,wake.get(Calendar.MINUTE));
  int now=Guard.minute();
  a.p.edit().putBoolean(Managed.INSTALL,true).putInt("a",(now+1438)%1440).putInt("b",(now+3)%1440).commit();
  a.begin(0);
  Assert.assertTrue(Daily.enabled(a.p));Assert.assertEquals(2,a.p.getInt(Managed.ACTIVE,0));
  Assert.assertTrue(Daily.status(a).contains("已禁止安装"));
  a.p.edit().putInt("b",(now+1439)%1440).commit();
  new Restore().onReceive(a,new Intent(Daily.WAKE));
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));Assert.assertTrue(Daily.enabled(a.p));
  a.p.edit().putInt("b",(now+3)%1440).commit();
  new Restore().onReceive(a.getApplicationContext(),new Intent(Daily.WAKE));
  Assert.assertEquals(2,a.p.getInt(Managed.ACTIVE,0));
  new Restore().onReceive(a,new Intent(Intent.ACTION_BOOT_COMPLETED));
  Assert.assertFalse(Daily.enabled(a.p));Assert.assertFalse(a.p.contains(Managed.ACTIVE));
  Assert.assertTrue(Safety.clean(a));
  Assert.assertTrue(Managed.apply(a,60,true));Assert.assertTrue(Daily.testing(a.p));
  Daily.resume(a);Assert.assertTrue(a.p.contains(Managed.ACTIVE));
  new Restore().onReceive(a,new Intent());
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));Assert.assertTrue(Safety.clean(a));
 }
 @Test public void soloTimer() throws Exception{
  a=Robolectric.buildActivity(Main.class).setup().get();
  a.p.edit().clear().putBoolean("soloTask",true).commit();
  Shadows.shadowOf(Managed.manager(a)).setDeviceOwner(Managed.admin(a));
  Shadows.shadowOf(a.getSystemService(android.app.AlarmManager.class)).setCanScheduleExactAlarms(true);
  a.startTask("阅读",25);
  org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
  Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
  Assert.assertTrue(Managed.solo(a.p));
  Assert.assertArrayEquals(new String[]{a.getPackageName()},Managed.manager(a).getLockTaskPackages(Managed.admin(a)));
  View root=a.findViewById(android.R.id.content);
  Assert.assertNull(find(root,"结束专注"));Assert.assertNull(find(root,"待办"));
  Assert.assertNotNull(find(root,"只允许留白"));
  a.onBackPressed();Assert.assertFalse(a.isFinishing());
  a.askStop();Assert.assertNull(a.exitDialog);
  save("solo");
  new Restore().onReceive(a,new Intent());
  Assert.assertFalse(a.p.contains(Managed.ACTIVE));
  Assert.assertFalse(a.p.contains("journalStart"));
  Assert.assertEquals(0,Managed.manager(a).getLockTaskPackages(Managed.admin(a)).length);
 }
}

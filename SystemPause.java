package local.focuspad;
import java.lang.Process;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

final class SystemPause {
 static final String KEY="pausedPackage", END="pauseDeadline";
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static volatile boolean running,stop;
 static final Handler ui=new Handler(Looper.getMainLooper());
 static void note(Context c,String s){ui.post(()->Toast.makeText(c,s,Toast.LENGTH_LONG).show());}
 static boolean ready(){
  try{return Shizuku.pingBinder()&&Shizuku.checkSelfPermission()==0;}catch(Exception e){return false;}
 }
 static boolean valid(String id){return id.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");}
 static Process shell(String cmd)throws Exception{
  java.lang.reflect.Method m=Shizuku.class.getDeclaredMethod("newProcess",String[].class,String[].class,String.class);
  m.setAccessible(true);
  return (Process)m.invoke(null,new Object[]{new String[]{"sh","-c","[ \"$(am get-current-user)\" = 0 ] || exit 3; "+cmd},null,null});
 }
 static String run(String cmd)throws Exception{
  Process proc=shell(cmd);
  BufferedReader r=new BufferedReader(new InputStreamReader(proc.getInputStream()));
  String line,last="";
  while((line=r.readLine())!=null)last=line;
  if(proc.waitFor()!=0)throw new IOException("无法确认系统版本");
  return last;
 }
 static void resume(Context c){
  Context app=c.getApplicationContext();
  if(!Guard.prefs(app).contains(KEY)||running)return;
  worker.execute(()->recover(app));
  ui.postDelayed(()->{if(!running&&ready()&&Guard.prefs(app).contains(KEY))worker.execute(()->recover(app));},3000);
 }
 static boolean validBatch(String batch){
  if(batch.length()>16000)return false;
  for(String id:batch.split(" ",-1))if(!valid(id))return false;
  return true;
 }
 static String suspended(Context c,String batch)throws Exception{
  ArrayList<String> out=new ArrayList<>();
  for(String id:batch.split(" "))try{
   if(c.getPackageManager().isPackageSuspended(id))out.add(id);
  }catch(PackageManager.NameNotFoundException ignored){}
  return String.join(" ",out);
 }
 static void recover(Context app){
  SharedPreferences p=Guard.prefs(app);
  String batch=p.getString(KEY,"");
  if(!validBatch(batch))return;
  try{
   String pending=suspended(app,batch);
   if(!pending.isEmpty()&&ready())run("pm unsuspend --user 0 "+pending+" >/dev/null");
   pending=suspended(app,batch);
   if(pending.isEmpty()){
    p.edit().remove(KEY).remove(END).commit();
    note(app,"已确认应用可用");return;
   }
   p.edit().putString(KEY,pending).commit();
  }catch(Exception e){}
  note(app,"恢复未确认，请启动 Shizuku，在待办 → 系统限制里重试恢复");
 }
 static String script(String batch,long end){
  if(!validBatch(batch))throw new IllegalArgumentException();
  return "trap 'pm unsuspend --user 0 "+batch+" >/dev/null' EXIT; trap 'exit 1' HUP INT TERM; "+
   "pm suspend --user 0 "+batch+" >/dev/null || exit 2; echo ready; "+
   "while read -t 10 sig && [ \"$sig\" = keep ]; do read t rest </proc/uptime || break; [ \"${t%%.*}\" -lt "+end+" ] || break; done";
 }
 static volatile String status="";
 static synchronized void start(Main a,String batch,int minutes){
  if(running||a.p.contains(KEY)||!validBatch(batch)||minutes<1||minutes>120){a.toast("请先恢复上次暂停，或减少选择数量");return;}
  Context app=a.getApplicationContext();
  Map<String,String> allowed=choices(a);
  for(String id:batch.split(" "))if(!allowed.containsValue(id)){a.toast("应用状态已改变，请重新选择");return;}
  stop=false;running=true;status="正在核对应用";
  worker.execute(()->{
   SharedPreferences p=Guard.prefs(app);
   try{
    long end=SystemClock.elapsedRealtime()+minutes*60000L;
    if(!ready()||!suspended(app,batch).isEmpty()||!p.edit().putString(KEY,batch).putLong(END,end).commit())throw new IOException();
    Process proc=shell(script(batch,end/1000));
    try(OutputStream pipe=proc.getOutputStream()){
     BufferedReader r=new BufferedReader(new InputStreamReader(proc.getInputStream()));
     if(!"ready".equals(r.readLine()))throw new IOException();
     String applied=suspended(app,batch);
     if(!batch.equals(applied)){
      List<String> failed=new ArrayList<>(Arrays.asList(batch.split(" ")));
      failed.removeAll(Arrays.asList(applied.split(" ")));
      p.edit().putString("pauseFailure",String.join("\n",failed)).apply();
      note(app,"有应用无法暂停，正在撤销整组限制");return;
     }
     p.edit().remove("pauseFailure").apply();
     status="已暂停 "+batch.split(" ").length+" 个应用";
     note(app,status+" · "+minutes+" 分钟");
     while(!stop&&SystemClock.elapsedRealtime()<end){
      pipe.write("keep\n".getBytes("UTF-8"));pipe.flush();Thread.sleep(1000);
     }
     pipe.write("stop\n".getBytes("UTF-8"));pipe.flush();
    }finally{proc.waitFor();}
   }catch(Exception e){note(app,"暂停中断，请检查 Shizuku 授权和系统支持");}
   finally{recover(app);running=false;status="";}
  });
 }
 static void batch(Main a){
  Map<String,String> list=choices(a);
  if(list.isEmpty()){a.toast("没有可暂停的应用");return;}
  String[] names=list.keySet().toArray(new String[0]);
  boolean[] selected=new boolean[names.length];Arrays.fill(selected,false);
  AlertDialog picker=new AlertDialog.Builder(a).setTitle("勾选要暂停的应用").setNeutralButton("全选",null)
   .setMultiChoiceItems(names,selected,(d,i,on)->selected[i]=on)
   .setPositiveButton("选择时长",(d,i)->{
    ArrayList<String> ids=new ArrayList<>(),labels=new ArrayList<>();
    for(int k=0;k<names.length;k++)if(selected[k]){
     ids.add(list.get(names[k]));labels.add(names[k].split("\n")[0]);
    }
    if(ids.isEmpty()){a.toast("未选择任何应用");return;}
    int[] times={1,15,25,45,60,120};
    new AlertDialog.Builder(a).setTitle("暂停 "+ids.size()+" 个应用")
     .setItems(new String[]{"1 分钟 · 试用","15 分钟","25 分钟","45 分钟","1 小时","2 小时"},(x,j)->
      new AlertDialog.Builder(a).setTitle("系统暂停 "+times[j]+" 分钟？")
       .setMessage("独立计时。通知也会暂停，请先排除重要通信、验证和网络工具。重启后可能需要重连 Shizuku。\n\n"+String.join("、",labels))
       .setNegativeButton("取消",null).setPositiveButton("开始暂停",(y,k)->start(a,String.join(" ",ids),times[j])).show()).show();
   }).setNegativeButton("取消",null).show();
  picker.getButton(-3).setOnClickListener(v->{boolean all=true;for(boolean item:selected)all&=item;Arrays.fill(selected,!all);for(int k=0;k<selected.length;k++)picker.getListView().setItemChecked(k,!all);picker.getButton(-3).setText(all?"全选":"清空");});
 }
 static void review(Main a){
  Collection<String> names=choices(a).values();
  ArrayList<String> exempt=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(ResolveInfo r:a.getPackageManager().queryIntentActivities(Guard.launch(),0)){
   String id=r.activityInfo.packageName;
   if(!names.contains(id)&&seen.add(id))exempt.add(r.activityInfo.applicationInfo.loadLabel(a.getPackageManager()).toString());
  }
  String fail=a.p.getString("pauseFailure","");
  new AlertDialog.Builder(a).setTitle("按锁机白名单筛选")
   .setMessage("可暂停 "+names.size()+" 个应用。以下应用不参与暂停，包含白名单、系统组件、输入法及恢复工具。暂停商店不能阻止后台安装。新安装的应用不会自动加入。\n\n"+String.join("、",exempt)+(fail.isEmpty()?"":"\n\n上次未成功暂停\n"+fail))
   .setNegativeButton("取消",null).setPositiveButton("核对列表",(d,i)->batch(a)).show();
 }
 static Map<String,String> choices(Main a){
  PackageManager pm=a.getPackageManager();
  Set<String> skip=new HashSet<>(a.p.getStringSet("allow",Main.defaults()));
  Collections.addAll(skip,a.getPackageName(),"moe.shizuku.privileged.api","io.github.ccch1mneyyy.dsh_app","li.songe.gkd","com.plan.kot32.tomatotime");
  for(ResolveInfo h:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0))skip.add(h.activityInfo.packageName);
  for(android.view.inputmethod.InputMethodInfo im:((android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).getEnabledInputMethodList())skip.add(im.getPackageName());
  skip.add(((android.telecom.TelecomManager)a.getSystemService(Context.TELECOM_SERVICE)).getDefaultDialerPackage());
  Map<String,String> list=new TreeMap<>();
  for(ResolveInfo r:pm.queryIntentActivities(Guard.launch(),0)){
   ApplicationInfo info=r.activityInfo.applicationInfo; String id=info.packageName;
   boolean market=Arrays.asList("com.android.vending","com.hihonor.appmarket","com.huawei.appmarket").contains(id);
   if(!valid(id)||!skip.add(id)||(info.flags&ApplicationInfo.FLAG_SUSPENDED)!=0||(!market&&(info.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0))continue;
   list.put(info.loadLabel(pm)+"\n"+id,id);
  }
  return list;
 }
 static void pick(Main a){
  Map<String,String> list=choices(a);
  String[] names=list.keySet().toArray(new String[0]);
  if(names.length==0){a.toast("没有可暂停的应用");return;}
  new AlertDialog.Builder(a).setTitle("暂停一个应用").setItems(names,(d,i)->{
   int[] times={1,15,25,45,60,120};
   new AlertDialog.Builder(a).setTitle("暂停多久？").setItems(new String[]{"1 分钟 · 试用","15 分钟","25 分钟","45 分钟","1 小时","2 小时"},(x,j)->
    new AlertDialog.Builder(a).setTitle("暂停 "+times[j]+" 分钟？").setMessage(names[i]+"\n\n暂停期间无法打开，通知也会隐藏。计时独立于待办。重启或服务异常可能需要重新启动 Shizuku，再回这里恢复。")
     .setPositiveButton("开始暂停",(y,k)->start(a,list.get(names[i]),times[j])).setNegativeButton("取消",null).show()).show();
  }).setNegativeButton("取消",null).show();
 }
 static final String CHECK="set -- $(sha256sum /system/framework/framework.jar); [ \"$1\" = 04d44c323593de0be186b8e06b282edc273e2136266daf839c9a744ff50cdf18 ] || exit 4; ";
 static final String READ="service call package 141 s16 local.focuspad i32 0";
 static boolean protectedNow(String result)throws IOException{
  String s=result.replaceAll("\\s+"," ");
  if(s.contains("Parcel( 00000000 00000001 "))return true;
  if(s.contains("Parcel( 00000000 00000000 "))return false;
  throw new IOException("Unknown status "+s);
 }
 static void protect(Main a){
  a.toast("正在核对系统版本与防卸载状态");
  worker.execute(()->{
   try{
    boolean on=protectedNow(run(CHECK+READ));
    ui.post(()->{
     if(a.isFinishing()||a.isDestroyed())return;
     new AlertDialog.Builder(a).setTitle(on?"留白已开启防卸载":"留白未开启防卸载")
      .setMessage("仅保护留白专注，持续到手动关闭。解除需要 Shizuku。系统升级后接口可能变化，届时此开关会停用，可能需要额外处理才能卸载。")
      .setNegativeButton("取消",null).setPositiveButton(on?"解除保护":"开启保护",(d,i)->worker.execute(()->{
       try{
        boolean now=protectedNow(run(CHECK+"service call package 140 s16 local.focuspad i32 "+(on?0:1)+" i32 0 >/dev/null; "+READ));
        note(a,now?"当前已开启防卸载":"当前已关闭防卸载");
       }catch(Exception e){note(a,"未确认结果，请重新查询防卸载状态");}
      })).show();
    });
   }catch(Exception e){android.util.Log.e("FocusPause","read",e);ui.post(()->{if(!a.isDestroyed()&&!a.isFinishing())new AlertDialog.Builder(a).setTitle("无法查询防卸载").setMessage("请检查系统版本和 Shizuku。\n"+(e.getCause()==null?e:e.getCause())).setPositiveButton("关闭",null).show();});}
  });
 }
 static void open(Main a){
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("系统限制").setNegativeButton("关闭",null);
  String id=a.p.getString(KEY,"");
  long left=Math.max(0,(a.p.getLong(END,0)-SystemClock.elapsedRealtime()+999)/1000);
  if(a.p.contains(Managed.ACTIVE)){Safety.panel(a);return;}
  b.setNeutralButton("设备管理",(d,i)->Safety.panel(a));
  if(running){
   b.setMessage(status+" · 剩余约 "+(left+59)/60+" 分钟\n\n"+id.replace(" ","\n")).setPositiveButton("立即恢复",(d,i)->stop=true).show();return;
  }
  if(!ready()){

   if(Managed.owner(a)&&id.isEmpty())b.setNegativeButton("禁装自检",(d,i)->Daily.test(a));
   b.setMessage((id.isEmpty()?"":"待恢复 · "+id+"\n")+"请先启动 Shizuku，再授权留白使用系统权限。授权后重新打开这里。")
    .setPositiveButton("请求授权",(d,i)->{try{if(Shizuku.pingBinder())Shizuku.requestPermission(14);else a.toast("请先启动 Shizuku");}catch(Exception e){a.toast("请检查 Shizuku 的应用管理");}}).show();return;
  }
  if(!id.isEmpty()){b.setMessage("待恢复 · "+id).setPositiveButton("重试恢复",(d,i)->resume(a)).show();return;}
  b.setItems(Managed.owner(a)?new String[]{"定时暂停应用","批量暂停白名单外应用","留白防卸载","禁装自检 · 1 分钟"}:new String[]{"定时暂停应用","批量暂停白名单外应用","留白防卸载"},(d,i)->{if(i==0)pick(a);else if(i==1)review(a);else if(i==2)protect(a);else Daily.test(a);}).show();
 }
}

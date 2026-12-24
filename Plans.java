package local.focuspad;
import android.app.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import org.json.*;
import java.time.*;
import java.util.*;

final class Plans {
 final Desk d;final Main a;final JSONObject old;
 int kind,mode,unit,period;
 EditText amount,note,rounds,rest;TextView deadline;CheckBox hide;
 String due;
 static final String[] units={"分钟","小时","次"}, periods={"每天","每周","每月"};
 Plans(Desk d,JSONObject old){this.d=d;a=d.a;this.old=old;kind=old.optInt("kind");mode=old.optInt("mode");unit=old.optInt("unit");period=old.optInt("period");due=old.optString("due",LocalDate.now().plusDays(7).toString());}
 void options(LinearLayout box,String[] labels,int current,java.util.function.IntConsumer change){
  LinearLayout line=a.row(box);TextView[] cells=new TextView[labels.length];
  int[] chosen={current};float[] position={current};android.animation.ValueAnimator[] running={null};
  line.setBackground(new android.graphics.drawable.Drawable(){
   final android.graphics.Paint pen=new android.graphics.Paint(3);
   public void draw(android.graphics.Canvas canvas){
    int w=getBounds().width(),h=getBounds().height(),pad=a.dp(4);if(w<=0||h<=0)return;
    pen.setColor(d.night?0xff182939:0xffe9f0f7);canvas.drawRoundRect(0,0,w,h,h/2f,h/2f,pen);
    float slot=w/(float)labels.length,x=slot*(line.getLayoutDirection()==1?labels.length-1-position[0]:position[0]);
    pen.setColor(d.night?0xff345571:0xffc4def7);canvas.drawRoundRect(x+pad,pad,x+slot-pad,h-pad,h/2f,h/2f,pen);
   }
   public void setAlpha(int alpha){}public void setColorFilter(android.graphics.ColorFilter f){}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
  });
  java.util.function.IntConsumer select=k->{for(int n=0;n<cells.length;n++){
   TextView t=cells[n];t.setSelected(n==k);t.setTextColor(n==k?(d.night?0xffffffff:0xff113e68):d.gray);
  }};
  for(int i=0;i<labels.length;i++){
   int k=i;TextView t=cells[i]=d.action(line,labels[i],()->{
    if(chosen[0]==k)return;
    chosen[0]=k;if(running[0]!=null)running[0].cancel();select.accept(k);
    if(Motion.enabled()){
     android.animation.ValueAnimator anim=running[0]=android.animation.ValueAnimator.ofFloat(position[0],k);
     anim.setDuration(190);anim.setInterpolator(Motion.ease);
     anim.addUpdateListener(v->{position[0]=(Float)v.getAnimatedValue();line.invalidate();});anim.start();
    }else{position[0]=k;line.invalidate();}
    change.accept(k);
   });
   t.setBackground(null);t.setPadding(0,0,0,0);t.setMinWidth(0);t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);
   t.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  }
  select.accept(current);line.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){}
   public void onViewDetachedFromWindow(View v){if(running[0]!=null)running[0].cancel();position[0]=chosen[0];}
  });
  line.setPadding(0,a.dp(3),0,a.dp(3));
 }
 static void transition(LinearLayout box){
  if(!box.isLaidOut()||!box.isAttachedToWindow())return;
  android.transition.TransitionManager.endTransitions(box);
  if(!Motion.enabled())return;
  android.transition.TransitionSet set=new android.transition.TransitionSet();
  set.addTransition(new android.transition.ChangeBounds()).addTransition(new android.transition.Fade());
  set.setDuration(185);set.setInterpolator(Motion.ease);
  android.transition.TransitionManager.beginDelayedTransition(box,set);
 }
 EditText field(LinearLayout box,String label,String key,String def){d.text(box,label,14,d.gray);EditText e=new EditText(a);e.setSingleLine();if(!key.equals("note"))e.setInputType(2);e.setText(old.optString(key,def));e.setSelectAllOnFocus(true);box.addView(e,-1,a.dp(48));return e;}
 void build(LinearLayout box,EditText name,View duration,View shortcuts){
  LinearLayout extra=d.col();Runnable render=()->{extra.setVisibility(kind==0?8:0);name.setHint(new String[]{"待办名称","目标名称","习惯名称"}[kind]);};
  box.addView(extra,-1,-2);
  LinearLayout freq=d.col();extra.addView(freq,-1,-2);options(freq,periods,period,k->period=k);
  deadline=d.action(extra,"截止日期  "+due,()->{LocalDate date=LocalDate.parse(due);DatePickerDialog picker=new DatePickerDialog(a,(v,y,m,day)->{due=LocalDate.of(y,m+1,day).toString();deadline.setText("截止日期  "+due);},date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());picker.show();});

  amount=field(extra,"计划完成量","amount","1");options(extra,units,unit,k->unit=k);
  Runnable visibility=()->{freq.setVisibility(kind==2?0:8);deadline.setVisibility(kind==1?0:8);};visibility.run();render.run();
  options(box,new String[]{"普通番茄钟","定目标","养习惯"},kind,k->{transition(box);kind=k;render.run();visibility.run();});box.removeView(extra);box.addView(extra,-1,-2);
  Runnable timer=()->{duration.setVisibility(mode==0?0:8);shortcuts.setVisibility(mode==0?0:8);};
  options(box,new String[]{"倒计时","正计时","不计时"},mode,k->{transition(box);mode=k;timer.run();});timer.run();
 }
 void advanced(LinearLayout box){LinearLayout panel=d.col();panel.setVisibility(8);
  TextView toggle=d.action(box,"展开高级设置",()->{});
  toggle.setOnClickListener(v->{boolean open=panel.getVisibility()!=0;
   transition(box);panel.setVisibility(open?View.VISIBLE:View.GONE);toggle.setText(open?"收起高级设置":"展开高级设置");
   toggle.setSelected(open);
  });box.addView(panel,-1,-2);
  note=field(panel,"任务备注","note","");rounds=field(panel,"每组轮数（1–30）","rounds","1");rest=field(panel,"轮间休息（0–120 分钟）","rest","5");
  hide=new CheckBox(a);hide.setText("完成后次日归档（习惯按周期重置）");hide.setChecked(old.optBoolean("hide"));panel.addView(hide);
 }
 int number(EditText e){try{return Integer.parseInt(e.getText().toString());}catch(Exception ex){return -1;}}
 JSONObject save(String title,int min,boolean done){
  int n=number(amount),r=number(rounds),b=number(rest);
  if(kind!=0&&(n<1||n>100000)){Frost.error(amount,"完成量应为 1 至 100000");return null;}
  if(kind!=0&&mode==2&&unit!=2){Frost.notice(amount,"不计时请将完成量单位选为次");return null;}
  if(r<1||r>30||b<0||b>120){Frost.notice(amount,"检查高级设置：轮数 1–30，休息 0–120 分钟");return null;}
  try{JSONObject o=new JSONObject(old.toString());o.put("id",old.optString("id",UUID.randomUUID().toString())).put("name",title).put("min",min).put("kind",kind).put("mode",mode).put("unit",unit).put("period",period).put("due",due).put("amount",Math.max(1,n)).put("note",note.getText().toString().trim()).put("rounds",r).put("rest",b).put("hide",hide.isChecked());
   o.put("cycle",cycle(o,LocalDate.now()));if(done!=old.optBoolean("done"))mark(o,done);return o;
  }catch(JSONException ex){return null;}
 }
 static String cycle(JSONObject o,LocalDate date){if(o.optInt("kind")!=2)return "all";int p=o.optInt("period");return (p==2?date.withDayOfMonth(1):p==1?date.with(DayOfWeek.MONDAY):date).toString();}
 static void mark(JSONObject o,boolean done){try{o.put("done",done).put("finished",done?LocalDate.now().toString():"");}catch(JSONException ignore){}}
 static void normalize(JSONObject o){String now=cycle(o,LocalDate.now());if(!now.equals(o.optString("cycle","all")))try{o.put("cycle",now).put("seconds",0).put("hits",0).put("round",0).put("resume",0);mark(o,false);}catch(JSONException ignore){}}
 static boolean hidden(JSONObject o){return o.optBoolean("done")&&o.optBoolean("hide")&&o.optInt("kind")!=2&&!o.optString("finished").isEmpty()&&o.optString("finished").compareTo(LocalDate.now().toString())<0;}
 static String caption(JSONObject o){int m=o.optInt("mode"),k=o.optInt("kind"),u=o.optInt("unit");String s=m==0?o.optInt("min")+" 分钟":m==1?"正计时":"打卡";
  if(k!=0)s+=" · "+(k==1?o.optString("due").substring(5)+" 截止":periods[o.optInt("period")])+" "+(u==2?""+o.optInt("hits"):u==1?String.format(Locale.ROOT,"%.2f",o.optLong("seconds")/3600.0):""+o.optLong("seconds")/60)+"/"+o.optInt("amount")+units[u];
  if(o.optInt("rounds",1)>1)s+=" · "+o.optInt("round")+"/"+o.optInt("rounds")+" 轮";return s;
 }
 static void credit(Journal j,String id,int seconds,boolean complete,long end){if(id.isEmpty())return;JSONArray tasks=j.data("tasks");
  for(int i=0;i<tasks.length();i++){JSONObject o=tasks.optJSONObject(i);if(!id.equals(o.optString("id")))continue;normalize(o);
   if(!cycle(o,LocalDate.now()).equals(cycle(o,Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault()).toLocalDate())))return;
   try{long sec=o.optLong("seconds")+seconds;int hits=o.optInt("hits")+(complete?1:0);o.put("seconds",sec).put("hits",hits);
    int rounds=o.optInt("rounds",1),round=(o.optInt("round")+(complete?1:0))%rounds;
    if(complete)o.put("round",round).put("resume",round==0?0:end+60000L*o.optInt("rest"));
    int u=o.optInt("unit");if(o.optInt("kind")==0?(complete&&round==0&&(rounds>1||o.optBoolean("hide")||o.optInt("mode")==2)):(u==2?hits>=o.optInt("amount"):sec>=o.optInt("amount")*(u==1?3600L:60L)))mark(o,true);
    j.save(i,o);
   }catch(JSONException ignored){}return;}
 }
 static void launch(Desk d,JSONObject o){
  Main a=d.a;String id=o.optString("id"),name=o.optString("name");long now=System.currentTimeMillis();
  long resume=o.optLong("resume");if(resume>now){a.toast("休息中，还剩 "+((resume-now+999)/1000)+" 秒");return;}
  int mode=o.optInt("mode");if(mode==0)for(String active:a.p.getAll().keySet())if(active.startsWith("watch_")){a.toast("请先结束正计时");return;}if(mode==0){a.startTask(name,o.optInt("min"),id);return;}
  if(Schedule.seconds(a.p)>0||a.p.getBoolean("daily",false)){a.toast("请先结束已有计划");return;}
  if(mode==1&&(a.p.getBoolean("soloTask",false)||a.p.getBoolean("strict",false))){a.toast("正计时不支持锁机，请先选择只计时");return;}
  for(String active:a.p.getAll().keySet())if(active.startsWith("watch_")&&!active.equals("watch_"+id)){a.toast("请先结束正在进行的正计时");return;}
  String key="watch_"+id;long start=a.p.getLong(key,now);if(mode==1)a.p.edit().putLong(key,start).apply();
  TextView t=new TextView(a);t.setGravity(17);t.setTextSize(23);t.setTextColor(d.ink);t.setPadding(0,a.dp(18),0,a.dp(18));t.setText("记录一次完成？");
  AlertDialog dlg=new Frost(a).setTitle(name).setView(t).setNegativeButton(mode==1?"继续计时":"取消",null).setNeutralButton(mode==1?"放弃本次":"",(v,i)->a.p.edit().remove(key).apply()).setPositiveButton("完成",(v,i)->{
   long end=System.currentTimeMillis();int sec=mode==1?(int)Math.min(86400,Math.max(1,(end-start)/1000)):0;
   JSONArray rows=d.j.data("logs");try{rows.put(new JSONObject().put("name",name).put("end",end).put("day",Journal.day(end)).put("complete",true).put("seconds",sec).put("id",id));}catch(JSONException ex){return;}
   a.p.edit().remove(key).putString("logs",rows.toString()).apply();credit(d.j,id,sec,true,end);d.show();
  }).show();
  if(mode==1){Runnable tick=new Runnable(){public void run(){if(!dlg.isShowing())return;long elapsed=Math.max(0,(System.currentTimeMillis()-start)/1000);t.setText(String.format(Locale.ROOT,"%02d:%02d:%02d",elapsed/3600,elapsed/60%60,elapsed%60));t.postDelayed(this,500);}};tick.run();dlg.setOnDismissListener(v->t.removeCallbacks(tick));}else dlg.getButton(-3).setVisibility(8);
 }
}

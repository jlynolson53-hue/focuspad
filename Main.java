package local.focuspad;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.net.VpnService;
import java.util.*;
public class Main extends Activity {
 static Main current;
 SharedPreferences p;
 Journal journal;
 Desk desk;
 int tab=0;
 void startTask(String name,int n,String taskId){
  if(p.contains(Managed.ACTIVE)){toast("请先结束设备策略或完成恢复");return;}
  if(p.getBoolean("daily",false)||Schedule.seconds(p)>0){toast("请先结束已有计划");tab=1;draw();return;}
  if(p.getBoolean("soloTask",false)){
   new Frost(this).setTitle("锁定留白 "+n+" 分钟？")
    .setMessage(name+"\n\n只能停留在倒计时页，不能提前结束。时间到后自动解锁。请先确认不需要使用其他应用。")
    .setNegativeButton("取消",null).setPositiveButton("开始锁定",(d,i)->{
     if(Schedule.seconds(p)>0||p.getBoolean("daily",false)||p.contains(Managed.ACTIVE))return;
     if(!Managed.owner(this)||!Safety.exact(this)){toast("请先检查设备管理及闹钟权限");return;}
     if(!Managed.apply(this,n*60L,false,true))return;
     journal.start(name,n,true,taskId);Schedule.arm(this,p);tab=1;draw();
    }).show();return;
  }
  boolean locked=p.getBoolean("strict",false);
  if(locked&&Guard.live==null){toast("请开启无障碍服务，或关闭待办专注限制");return;}
  if(locked&&actual().isEmpty()){toast("请先在锁机页选择可用应用");tab=1;draw();return;}
  journal.start(name,n,locked,taskId);
  Schedule.arm(this,p);
  if(Guard.live!=null)Guard.live.tick();
  tab=1;draw();
 }
 LinearLayout body;
 TextView title,detail;
 Handler h=new Handler(Looper.getMainLooper());
 boolean darkPanel;
 int link,subtle,accent,subtleFill;
 Glass.Surface backdrop;
 void bounce(View view){
  view.setOnTouchListener(new View.OnTouchListener(){
   androidx.dynamicanimation.animation.SpringAnimation spring;
   public boolean onTouch(View v,MotionEvent e){
    int action=e.getActionMasked();
    if(!Motion.enabled()){if(spring!=null)spring.cancel();v.setScaleX(1);v.setScaleY(1);return false;}
    if(action!=0&&action!=1&&action!=3)return false;
    if(spring==null){
     spring=new androidx.dynamicanimation.animation.SpringAnimation(v,androidx.dynamicanimation.animation.DynamicAnimation.SCALE_X,1f);
     spring.addUpdateListener((animation,value,velocity)->v.setScaleY(value));
    }
    spring.getSpring().setDampingRatio(action==0?1f:.78f).setStiffness(action==0?950f:540f);
    spring.animateToFinalPosition(action==0?.967f:1f);return false;
   }
  });
 }
 int green=0xff15594f,ink=0xff183c37,pale=0xffe2f0e8;
 static Set<String> defaults(){return new HashSet<>(Arrays.asList("com.plan.kot32.tomatotime","com.android.calculator2","com.hihonor.calculator","com.eusoft.eudic"));}
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;}
 TextView label(LinearLayout l,String s,int size,int color){
  TextView v=new TextView(this);Song.apply(v);v.setText(s);v.setTextSize(size);v.setTextColor(darkPanel&&(color==ink||color==green)?0xfff0f6fb:darkPanel&&color==muted?0xffcddce6:color);v.setPadding(dp(8),dp(6),dp(8),dp(6));l.addView(v);return v;
 }
 TextView button(LinearLayout l,String s,boolean dark,Runnable r){
  TextView v=label(l,s,16,dark?Color.WHITE:green);v.setGravity(17);v.setMinHeight(dp(50));v.setBackground(bg(dark?green:subtleFill));v.setOnClickListener(x->r.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(3),dp(4),dp(3),dp(4));l.updateViewLayout(v,lp);bounce(v);return v;
 }
 void toggle(LinearLayout l,String key,String name,boolean def){
  Switch sw=new Switch(this);Song.apply(sw);sw.setText(name);GradientDrawable track=Frost.shape(sw,18,-1,-1),thumb=Frost.shape(sw,14,-1,-1);track.setSize(dp(50),dp(30));thumb.setSize(dp(26),dp(26));sw.setTrackDrawable(track);sw.setThumbDrawable(thumb);sw.setSwitchMinWidth(dp(52));sw.setTextColor(link);sw.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{darkPanel?0x9964d5c1:0x8812635d,darkPanel?0x60ffffff:0x40102122}));sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{darkPanel?0xffa1e9da:green,0xfff1f5f5}));sw.setTextSize(16);sw.setMinHeight(dp(48));sw.setChecked(p.getBoolean(key,def));l.addView(sw);
  sw.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean(key,on).apply();if(Managed.SOLO.equals(key))draw();else update();});
 }
 String time(int n){return String.format(Locale.ROOT,"%02d:%02d",n/60,n%60);}
 int minutes=25;
 void divider(LinearLayout l){
  gap(l,10); View v=new View(this);v.setBackgroundColor(darkPanel?0x33ffffff:0x22153430);l.addView(v,-1,dp(1));gap(l,10);
 }
 void section(String text){
  TextView t=label(body,text,14,muted);t.setPadding(dp(4),0,0,dp(8));t.setTypeface(Song.font(this,true));
 }
 final int[] presets={1,25,45,90,-1};
 final TextView[] picks=new TextView[presets.length];
 void selectMinutes(int value){
  if(value==minutes)return;
  minutes=value;p.edit().putInt("lastDuration",value).apply();
  refreshPicks();update();
 }
 void refreshPicks(){
  boolean custom=minutes!=1&&minutes!=25&&minutes!=45&&minutes!=90;
  for(int i=0;i<presets.length;i++){
   int n=presets[i];TextView v=picks[i];boolean on=n<0?custom:n==minutes;
   if(n<0)v.setText(custom?minutes+" ✎":"自定义");
   if(v.getBackground() instanceof GradientDrawable && v.isSelected()==on)continue;
   v.setSelected(on);v.setTypeface(on?Song.font(this,true):Song.font(this,false));
   v.setTextColor(darkPanel?0xfff0f6fb:on?green:ink);
   GradientDrawable b=bg(on?darkPanel?0x55ade9de:0xcaffffff:subtleFill);
   b.setCornerRadius(dp(13));b.setStroke(dp(1),on?accent:0x00ffffff);v.setBackground(b);
  }
 }
 void durations(){
  LinearLayout r=row(body);
  for(int i=0;i<presets.length;i++){
   int n=presets[i];TextView v=picks[i]=label(r,n<0?"自定义":""+n,14,ink);
   v.setPadding(0,0,0,0);v.setGravity(17);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
   lp.setMargins(dp(3),0,dp(3),0);v.setLayoutParams(lp);
   bounce(v);v.setOnClickListener(x->{if(n<0)chooseDuration();else selectMinutes(n);});
  }
  refreshPicks();
 }
 boolean repeat;
 final int muted=0xff566b68;
 LinearLayout row(LinearLayout par){
  LinearLayout r=new LinearLayout(this);r.setGravity(16);par.addView(r,-1,-2);return r;
 }
 void flex(View v,int height){v.setLayoutParams(new LinearLayout.LayoutParams(0,height,1));}
 void gap(LinearLayout l,int n){l.addView(new View(this),-1,dp(n));}
 void segment(LinearLayout l,String[] names,int which,java.util.function.IntConsumer action){
  LinearLayout r=row(l);r.setBackground(bg(darkPanel?0x35091322:0x14124342));r.setPadding(dp(3),dp(3),dp(3),dp(3));
  for(int i=0;i<names.length;i++){
   int j=i; TextView v=label(r,names[i],15,i==which?Color.WHITE:ink);
   if(i==which){v.setBackground(bg(darkPanel?0x56ffffff:0xeaffffff));v.setTextColor(link);v.setTypeface(Song.font(this,true));v.setElevation(dp(1));}bounce(v);v.setGravity(17);flex(v,dp(44));v.setOnClickListener(x->action.accept(j));
  }
 }
 class Lake extends Drawable{
  Paint pen=new Paint(3);
  boolean night=Appearance.dark(Main.this)||!p.contains("journalStart")&&p.getBoolean("sleep",false);
  boolean wide=getResources().getConfiguration().screenWidthDp>=780;
  boolean compact=!wide&&getResources().getConfiguration().screenHeightDp<950;
  public void draw(Canvas c){
   float w=getBounds().width(),full=getBounds().height();
   float h=wide?full:Math.min(full,dp(compact?328:556));
   c.save();c.clipRect(0,0,w,full);
   pen.setShader(new LinearGradient(0,0,0,h,night?new int[]{0xff132d41,0xff2f536c,0xff8196a1,0xff243c4b}:new int[]{0xffd7e9e6,0xfff8edcf,0xffffd097,0xff608f8c},new float[]{0,.44f,.66f,1},Shader.TileMode.CLAMP));
   c.drawRect(0,0,w,full,pen);pen.setShader(null);
   if(night){
    Random stars=new Random(22);
    for(int i=0;i<88;i++){
     float x=stars.nextFloat(),y=stars.nextFloat()*.55f;
     if(x>.18f&&x<.82f&&y<.44f)continue;
     pen.setColor(0x96fffde6);c.drawCircle(w*x,h*y,stars.nextFloat()*2.6f+.8f,pen);
    }
   }
   float sunX=w*(wide?.323f:.66f),sunY=h*(night?.46f:.52f),rad=Math.min(w,h)*(night?.052f:.084f);
   pen.setShader(new RadialGradient(sunX,sunY,rad*2.4f,night?0x55f8f2da:0x89fffce6,0x00fff7cf,Shader.TileMode.CLAMP));
   c.drawCircle(sunX,sunY,rad*2.4f,pen);pen.setShader(null);
   pen.setColor(0xfffff9dd);c.drawCircle(sunX,sunY,rad,pen);
   for(int i=0;i<4;i++){
    pen.setColor(night?new int[]{0xff49667a,0xff304f66,0xff1b394e,0xff132f43}[i]:new int[]{0xffa5bdb0,0xff749e94,0xff427d76,0xff205d57}[i]);
    Path v=new Path();v.moveTo(0,h);
    for(int x=0;x<=501;x++){
     double a=x/500.0;double original=a;if(wide)a*=2.02;
     double y=.55+i*.064+.08*Math.sin(a*5+i*2-.9)+.017*Math.sin(a*17+i)+.006*Math.sin(a*58+i)+.002*Math.cos(a*178);
     v.lineTo((float)(original*w),(float)(h*y));
    }
    v.lineTo(w,h);v.close();
    int tint=pen.getColor();
    pen.setShader(new LinearGradient(0,h*(.44f+i*.064f),0,h*.77f,tint,night?0xff456276:0xffa0c1b8,Shader.TileMode.CLAMP));
    c.drawPath(v,pen);pen.setShader(null);
   }
   pen.setShader(new LinearGradient(0,h*.75f,0,h,night?0xff456276:0xff92b9af,night?0xff102938:0xff2b6967,Shader.TileMode.CLAMP));c.drawRect(0,h*.75f,w,full,pen);pen.setShader(null);
   Random rnd=new Random(1);pen.setStrokeWidth(dp(1));
   for(int i=0;i<95;i++){float x=rnd.nextFloat()*w,y=h*(.75f+rnd.nextFloat()*.24f);pen.setColor(0x45fff4d8);c.drawLine(x,y,x+w*.065f*rnd.nextFloat(),y,pen);}
   for(int i=0;i<80;i++){
     float f=rnd.nextFloat(),sx=sunX+(rnd.nextFloat()-.5f)*rad*(.8f+f),sy=h*(.75f+.24f*f);
     pen.setColor(night?0x28e6effa:0x3dfff9cc);c.drawLine(sx,sy,sx+rad*rnd.nextFloat()*.48f,sy,pen);
   }
   pen.setColor(night?0x00ffffff:ink);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(2));
   for(int i=0;i<3;i++){float x=w*(wide?.49f:1f)*(.24f+i*.05f),y=h*(.45f+.022f*(i%2));Path v=new Path();v.moveTo(x-13,y-5);v.quadTo(x-4,y-6,x,y);v.quadTo(x+4,y-7,x+13,y-8);c.drawPath(v,pen);}
   pen.setStyle(Paint.Style.FILL);c.restore();
  }
  public void setAlpha(int a){}public void setColorFilter(ColorFilter c){}public int getOpacity(){return PixelFormat.OPAQUE;}
 }
 Set<String> actual(){
  Set<String> out=new TreeSet<>();
  for(String s:p.getStringSet("allow",defaults()))if(!(Guard.isStore(s)&&p.getBoolean("store",true))&&getPackageManager().getLaunchIntentForPackage(s)!=null)out.add(s);
  return out;
 }
 public void onBackPressed(){
  if(!Managed.solo(p))super.onBackPressed();
 }
 ScrollView focusScroll;
 LinearLayout focusRoot;
 Lake focusSky;
 SkyBlend skyBlend;
 class SkyBlend extends Drawable {
  final Lake day=new Lake(),nightScene=new Lake();
  float mix;
  android.animation.ValueAnimator anim;
  SkyBlend(boolean dark){day.night=false;nightScene.night=true;mix=dark?1:0;}
  void change(boolean dark){
   if(anim!=null)anim.cancel();
   float target=dark?1f:0f;
   if(!Motion.enabled()||mix==target){mix=target;invalidateSelf();return;}
   anim=android.animation.ValueAnimator.ofFloat(mix,target);
   anim.setDuration(Math.max(80,Math.round(240*Math.abs(target-mix))));
   anim.addUpdateListener(v->{mix=(float)v.getAnimatedValue();invalidateSelf();});anim.start();
  }
  public void draw(Canvas c){
   Rect b=getBounds();day.setBounds(b);nightScene.setBounds(b);
   if(mix<1)day.draw(c);
   if(mix>=1)nightScene.draw(c);
   else if(mix>0){int save=c.saveLayerAlpha(b.left,b.top,b.right,b.bottom,Math.round(255*mix));nightScene.draw(c);c.restoreToCount(save);}
  }
  public void setAlpha(int a){} public void setColorFilter(ColorFilter f){} public int getOpacity(){return PixelFormat.OPAQUE;}
 }
 boolean focusSolo;
 void draw(){
  boolean solo=Managed.solo(p);
  if(solo)tab=1;
  boolean wide=getResources().getConfiguration().screenWidthDp>=780;
  boolean compact=!wide&&getResources().getConfiguration().screenHeightDp<950;
  meter=null;progressLabel=null;networkInfo=null;
  wasRunning=Schedule.seconds(p)>0;hadService=Guard.live!=null;
  if(tab!=1){desk.show();return;}
  boolean active=p.getBoolean("daily",false)||wasRunning;
  boolean sleep=!p.contains("journalStart")&&p.getBoolean("sleep",false);
  boolean dim=Appearance.dark(this)||sleep;
  getWindow().setStatusBarColor(dim?0xff132d41:0xffd7e9e6);
  getWindow().getDecorView().setSystemUiVisibility(dim?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
  getWindow().setNavigationBarColor(dim?0xff102938:green);
  darkPanel=dim;
  accent=dim?0xff92d8cb:green;
  link=dim?0xffedf6fa:ink;
  subtleFill=dim?0x1cffffff:0x62ffffff;
  int foreground=dim?0xfff6f3e3:ink;
  boolean keep=focusScroll!=null&&focusScroll.getParent()!=null&&focusSolo==solo;
  if(!keep){
   focusSolo=solo;focusScroll=new ScrollView(this);focusScroll.setFillViewport(true);
   focusRoot=new LinearLayout(this);focusRoot.setOrientation(wide?0:1);
   focusScroll.setPadding(0,0,0,dp(solo?0:82));focusScroll.setClipToPadding(false);
   focusScroll.addView(focusRoot);focusSky=null;
   if(solo)setContentView(focusScroll);else desk.attach(focusScroll);
  }
  LinearLayout root=focusRoot;
  if(keep)root.removeAllViews();
  if(focusSky==null||focusSky.night!=dim){
   if(focusSky==null){skyBlend=new SkyBlend(dim);root.setBackground(skyBlend);}
   else skyBlend.change(dim);
   focusSky=new Lake();backdrop=new Glass.Surface(root,focusSky,dim);
   focusScroll.setBackgroundColor(dim?0xff102938:0xff2b6967);
  }
  LinearLayout scene=new LinearLayout(this);scene.setOrientation(1);scene.setGravity(1);
  root.addView(scene,new LinearLayout.LayoutParams(wide?0:-1,wide?-1:dp(compact?252:422),wide?1:0));
  gap(scene,wide?72:compact?8:34);
  title=label(scene,"",wide?84:compact?38:48,foreground);title.setTypeface(Song.font(this,false));title.setGravity(17);title.setIncludeFontPadding(false);
  detail=label(scene,"",15,foreground);detail.setGravity(17);
  dial=wasRunning?new Motion.Dial(this,foreground):null;
  scene.addView(dial==null?new View(this):dial,new LinearLayout.LayoutParams(-1,0,1));
  TextView go=button(scene,active?(p.getBoolean("daily",false)?"关闭每日计划":"结束专注"):needsGuard()?"开启无障碍服务":repeat?"启用每日计划":"开始专注",true,()->{
   if(active)askStop();
   else if(needsGuard())startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
   else confirm(repeat?0:minutes);
  });
  if(solo)scene.removeView(go);
  go.setTextColor(dim?Color.WHITE:ink);go.setBackground(new Glass(backdrop,go,true));go.setTypeface(Song.font(this,true));
  go.setLayoutParams(new LinearLayout.LayoutParams(dp(256),dp(54)));if(!solo)Appearance.chip(go,27,dim?0x99173347:0x99ffffff);gap(scene,wide?20:compact?10:20);
  body=new LinearLayout(this);body.setOrientation(1);body.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout.LayoutParams panel=new LinearLayout.LayoutParams(wide?0:-1,wide?-1:-2,wide?1.03f:0);
  int margin=dp(wide?18:12);panel.setMargins(wide?0:margin,wide?margin:0,margin,margin);
  root.addView(body,panel);body.setBackground(new Glass(backdrop,body,false));
  int pad=dp(wide?36:16);body.setPadding(pad,dp(12),pad,dp(12));
  int delay=p.getInt("delay",0);
  if(active) {
   TextView heading=label(body,p.contains("journalStart")?p.getString("taskName","待办"):wasRunning?(sleep?"睡眠模式":"专注中"):"等待开始",24,ink);
   heading.setTypeface(Song.font(this,true));heading.setMaxLines(2);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
  }else{
   LinearLayout tabs=row(body);
   for(int index=0;index<2;index++){
    boolean each=index==1,selected=each==repeat;
    LinearLayout tab=new LinearLayout(this);tab.setOrientation(1);tab.setGravity(17);
    TextView name=label(tab,each?"每天重复":"单次计时",20,selected?ink:muted);
    if(selected)name.setTypeface(Song.font(this,true));
    name.setGravity(17);
    View line=new View(this);line.setBackgroundColor(selected?accent:Color.TRANSPARENT);tab.addView(line,dp(32),dp(3));
    tabs.addView(tab,dp(112),dp(56));tabs.addView(new View(this),dp(20),1);
    name.setOnClickListener(v->{if(repeat==each)return;repeat=each;p.edit().putBoolean("lastRepeat",repeat).apply();draw();});
    bounce(name);
   }
   gap(body,20);
   if(!repeat){
    section("专注时长（分钟）");durations();
   }else{
    boolean next=p.getInt("a",1320)>p.getInt("b",420);
    section("时间段");
    LinearLayout r=row(body);
    for(String k:new String[]{"a","b"}){
     int n=p.getInt(k,k.equals("a")?1320:420);
     if(k.equals("b"))r.addView(new View(this),dp(10),1);
     flex(button(r,(k.equals("a")?"开始  ":next?"次日结束  ":"结束  ")+time(n),false,()->Frost.time(this,k,n)),dp(50));
    }
   }
   gap(body,24);segment(body,new String[]{"学习模式","睡眠模式"},sleep?1:0,i->{if((i==1)==sleep)return;p.edit().putBoolean("sleep",i==1).apply();draw();});
  }
  gap(body,12);
  if(active&&wasRunning)progress();
  if(solo){
   label(body,"只允许留白",21,ink).setTypeface(Song.font(this,true));
   label(body,"计时结束后自动解锁",16,muted);
   networkInfo=label(body,"",15,green);
   update();return;
  }
  if(!active&&Managed.owner(this))toggle(body,Managed.SOLO,"单应用锁机 · 只允许留白",false);
  if(!active&&p.getBoolean(Managed.SOLO,false))label(body,"锁定后不能切换应用或提前结束。",14,muted);
  else if(p.getBoolean("simple",false))label(body,"仅计时，不限制应用和网络。",15,muted);
  else if(!sleep)apps(active);
  else label(body,"限制普通应用，保留桌面、设置和紧急功能。",15,muted);
  divider(body);
  if(!active){
   if(!p.getBoolean(Managed.SOLO,false)){
   LinearLayout wait=row(body);wait.setMinimumHeight(dp(48));
   TextView prompt=label(wait,"提前结束",16,ink);prompt.setPadding(0,0,0,0);flex(prompt,-2);
   TextView value=label(wait,delay>0?"等待 "+delay+" 秒   ›":"仅确认   ›",15,green);value.setTextColor(accent);
   wait.setOnClickListener(v->cooldown());}
   toggle(body,"store","拦截应用商店和安装界面",true);
   toggle(body,"offline","断网（本地 VPN）",false);
   button(body,"设备管理  ›",false,()->Safety.panel(this));
   if(Managed.requested(this)||p.contains(Managed.ACTIVE)||p.contains(Daily.ERROR))
    label(body,p.contains(Managed.ACTIVE)||p.contains(Daily.ERROR)?Daily.status(this):Managed.describe(this),14,muted);
  }else {
   if(!p.getBoolean("simple",false))networkInfo=label(body,"",16,green);

   if(delay>0)label(body,"提前结束前需等待 "+delay+" 秒",14,muted);
   if(!hadService&&!p.getBoolean(Managed.SOLO,false)&&!p.getBoolean("simple",false))button(body,"重新连接无障碍服务",false,()->startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS")));
   if(wasRunning&&!p.contains("journalStart")&&p.getBoolean("offline",false))button(body,"关闭断网，保留计时",false,()->{
     p.edit().putBoolean("offline",false).apply();
     stopService(new Intent(this,Offline.class));if(Guard.live!=null)Guard.live.tick();draw();
   });
  }
  if(!p.contains("journalStart")&&p.getBoolean("offline",false))label(body,"将替换当前 VPN，结束后需手动重连。",14,muted);
  update();
 }
 void chooseDuration(){
  EditText input=new EditText(this);
  input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  input.setSingleLine();input.setText(""+minutes);input.selectAll();input.setGravity(17);
  input.setTextSize(30);input.setTextColor(green);
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);
  form.setPadding(dp(24),dp(10),dp(24),0);form.addView(input,-1,dp(68));
  label(form,"输入 1 至 720 分钟",14,muted).setTextColor(Appearance.dark(this)?0xffbbcbda:muted);
  AlertDialog dialog=new Frost(this).setTitle("自定义专注时长").setView(form)
   .setNegativeButton("取消",null).setPositiveButton("确定",null).show();
  dialog.getButton(-1).setOnClickListener(v->{
   int n=0;
   try{n=Integer.parseInt(input.getText().toString());}catch(Exception ignored){}
   if(n<1||n>720){Frost.error(input,"请输入 1 至 720 之间的整数");return;}
   dialog.dismiss();selectMinutes(n);
  });
  input.requestFocus();
 }
 void cooldown(){
  int delay=p.getInt("delay",0);
  new Frost(this).setTitle("提前结束前等待多久？")
   .setSingleChoiceItems(new String[]{"仅确认，不等待","15 秒","60 秒"},delay==60?2:delay==15?1:0,
    (d,i)->{p.edit().putInt("delay",new int[]{0,15,60}[i]).apply();d.dismiss();draw();})
   .setNegativeButton("取消",null).show();
 }
 AlertDialog exitDialog;
 void askStop(){
  if(Managed.solo(p))return;
  boolean timed=Schedule.seconds(p)>0;
  int delay=timed&&(Guard.live!=null||p.getBoolean("simple",false))?p.getInt("delay",0):0;
  long deadline=SystemClock.elapsedRealtime()+delay*1000L;
  boolean daily=p.getBoolean("daily",false);
  AlertDialog dialog=new Frost(this)
   .setTitle(daily?"关闭每日计划？":"提前结束专注？")
   .setMessage((daily?"之后将不再每天自动开始。":"结束后将解除本次限制。")+
     (delay>0?"\n等待结束后再确认，也可以继续专注。":""))
   .setNegativeButton(daily?"保留计划":"继续专注",null)
   .setPositiveButton("确认结束",null).show();
  exitDialog=dialog;
  Button positive=dialog.getButton(-1);
  positive.setOnClickListener(v->{
   if(SystemClock.elapsedRealtime()<deadline&&Schedule.seconds(p)>0&&Guard.live!=null)return;
   dialog.dismiss();if(p.contains("journalStart")){journal.finish();tab=0;}Daily.cancel(this);Managed.restore(this);Schedule.stop(p);Schedule.disarm(this);stopService(new Intent(this,Offline.class));
   if(Guard.live!=null)Guard.live.tick();draw();
  });
  Runnable tick=new Runnable(){public void run(){
   if(!dialog.isShowing())return;
   long remain=(Guard.live==null&&!p.getBoolean("simple",false))||Schedule.seconds(p)==0?0:(deadline-SystemClock.elapsedRealtime()+999)/1000;
   positive.setEnabled(remain<=0);
   positive.setText(remain>0?"等待 "+remain+" 秒":daily?"确认关闭":"确认结束");
   if(remain>0)h.postDelayed(this,200);
  }};
  dialog.setOnDismissListener(d->{h.removeCallbacks(tick);if(exitDialog==dialog)exitDialog=null;});
  tick.run();
 }
 void launch(String id){
  if(Managed.solo(p))return;
  try{
   Intent intent=getPackageManager().getLaunchIntentForPackage(id);
   if(intent==null)throw new ActivityNotFoundException();
   startActivity(intent);
  }catch(RuntimeException ex){toast("暂时无法打开该应用");}
 }
 void apps(boolean active){
  Set<String> ids=actual();
  LinearLayout r=row(body);
  flex(label(r,(active?"快速打开":"允许的应用")+"  ("+ids.size()+")",16,ink),-2);
  if(!active){TextView change=button(r, "修改   ›",false,this::pick);change.setTextColor(accent);change.setBackground(null);change.setLayoutParams(new LinearLayout.LayoutParams(-2,dp(44)));}
  if(ids.isEmpty()){label(body,"没有选中可用应用，专注时将限制所有普通应用。",14,muted);return;}
  HorizontalScrollView scroll=new HorizontalScrollView(this);
  LinearLayout line=new LinearLayout(this);line.setGravity(16);scroll.addView(line);
  body.addView(scroll,-1,-2);
  for(String id:ids)try{
   Drawable icon=getPackageManager().getApplicationIcon(id);
   String name=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(id,0)).toString();
   TextView tile=label(line,name,14,ink);tile.setContentDescription(name);
   int size=dp(active?46:30);
   icon.setBounds(0,0,size,size);tile.setGravity(17);
   tile.setMaxLines(1);tile.setEllipsize(android.text.TextUtils.TruncateAt.END);
   tile.setCompoundDrawablePadding(dp(6));
   tile.setCompoundDrawables(active?null:icon,active?icon:null,null,null);
   tile.setPadding(dp(10),dp(6),dp(10),dp(6));tile.setBackground(active?bg(subtleFill):null);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(active?dp(104):-2,active?dp(94):dp(48));
   lp.setMargins(dp(3),dp(4),dp(5),dp(4));tile.setLayoutParams(lp);tile.setMaxWidth(dp(160));
   bounce(tile);tile.setOnClickListener(v->{if(active)launch(id);else pick();});
  }catch(Exception ignored){}
 }
 Motion.Dial dial;
 ProgressBar meter;
 TextView progressLabel,networkInfo;
 boolean wasRunning,hadService;
 void progress(){
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setBackground(bg(subtleFill));
  card.setPadding(dp(14),dp(14),dp(14),dp(18));body.addView(card,-1,-2);
  progressLabel=label(card,"",16,green);
  meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  meter.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));meter.setMax(1000);
  card.addView(meter,-1,dp(20));gap(body,10);
 }
 void pick(){new AppList(this).show();}
 void toast(String s){runOnUiThread(()->Frost.notice(getWindow().getDecorView(),s));}
 boolean needsGuard(){return Guard.live==null&&(!Managed.requested(this)||p.getBoolean("offline",false));}
 void confirm(int duration){
  if(needsGuard()){toast("请先开启留白专注无障碍服务");return;}
  int a=p.getInt("a",1320),b=p.getInt("b",420);
  if(duration==0&&a==b){toast("开始和结束时间需要不同");return;}
  if(p.contains(Managed.ACTIVE)){toast("请先结束当前设备策略");return;}
  boolean net=p.getBoolean("offline",false);
  int delay=p.getInt("delay",0);
  new Frost(this).setTitle(duration==0?"每天 "+time(a)+" 至 "+(b<a?"次日 ":"")+time(b):"专注 "+duration+" 分钟")
  .setMessage(p.getBoolean(Managed.SOLO,false)?"不能提前结束。请确认这段时间无需使用其他应用。"+Managed.describe(this)+(net?"将启用本地 VPN。":""):(Guard.live==null&&!p.getBoolean(Managed.LOCK,false)?"只启用所选设备策略，普通应用不受限制":p.getBoolean("sleep",false)?"限制全部普通应用":actual().isEmpty()?"未选中应用，将限制全部普通应用":"仅放行 "+actual().size()+" 个选中的普通应用")+"。"+Managed.describe(this)+(p.getBoolean(Managed.LOCK,false)||Guard.live==null?"":"普通应用由无障碍服务拦截。")+(p.getBoolean(Managed.INSTALL,false)?"":"后台安装可能绕过。")+""+(net?"本地 VPN 会替换现有 VPN，网络将中断，原 VPN 需手动重连。":"")+(delay>0?"提前结束前需等待 "+delay+" 秒。":"可回到留白提前结束。"))
  .setNegativeButton("取消",null).setPositiveButton("开启",(d,i)->{
   Intent v=net?VpnService.prepare(this):null;
   if(v!=null)startActivityForResult(v,100+duration);else begin(duration);
  }).show();
 }
 boolean awaitAuth;
 protected void onActivityResult(int r,int code,Intent data){
  super.onActivityResult(r,code,data);
  if(r==Safety.VERIFY){boolean ok=awaitAuth&&code==RESULT_OK;awaitAuth=false;if(ok)Safety.verified(this);else toast("未解除管理");return;}
  if(r>=100&&code==RESULT_OK)begin(r-100);else toast("未启用计划");
 }
 void begin(int duration){
  if(needsGuard()){toast("服务已停止，请重新开启");return;}
  Guard.issue="";
  if(p.contains(Managed.ACTIVE))return;
  if(duration==0&&Managed.requested(this)){
   if(!Managed.owner(this)||!Safety.exact(this)){toast("请检查设备所有者和精确闹钟权限");return;}
   p.edit().putBoolean(Daily.ENABLED,true).remove(Daily.ERROR).apply();
   Schedule.start(p,0);Daily.sync(this);
  }else{
   Daily.cancel(this);
   if(!Managed.begin(this,duration))return;
   Schedule.start(p,duration);
   Schedule.arm(this,p);
  }
  if(Guard.live!=null)Guard.live.tick();draw();
 }
 void update(){
  if(tab!=1){desk.refresh();return;}
  if(dial!=null)dial.invalidate();
  boolean daily=p.getBoolean("daily",false);
  long seconds=Schedule.seconds(p);
  long left=(seconds+59)/60;
  String text=seconds>0?Schedule.durationText(seconds):daily||repeat?time(p.getInt("a",1320)):Schedule.durationText(minutes*60L);
  if(!text.contentEquals(title.getText())){
   boolean wide=getResources().getConfiguration().screenWidthDp>=780;
   int width=getResources().getConfiguration().screenWidthDp;
   int limit=wide?Math.min(84,(int)(width*.102f)):getResources().getConfiguration().screenHeightDp<950?38:48;
   title.setTextSize(text.length()>5?limit*.76f:limit);
   if(title.length()>0&&seconds==0&&Motion.enabled())Motion.enter(title,0,dp(5),0);
   title.setText(text);
  }
  if(meter!=null){
   long total=Math.max(1,Schedule.duration(p))*60L;
   long elapsed=Math.max(0,total-seconds);
   meter.setProgress((int)(1000*elapsed/total),meter.isLaidOut()&&Motion.enabled());
   progressLabel.setText("已过 "+elapsed/60+" 分钟    ·    共 "+total/60+" 分钟");
  }
  if(networkInfo!=null){
   String net=p.contains("journalStart")?"保持联网":Offline.running?"本地 VPN 已开启":!p.getBoolean("offline",false)?"保持联网":!wasRunning?"计划离线":!hadService?"服务未连接":Guard.issue.isEmpty()?"等待 VPN 连接":Guard.issue;
   if((p.getInt(Managed.ACTIVE,0)&4)!=0&&!p.getBoolean("offline",false))net="其他网络不受限";
   if(Managed.solo(p)){networkInfo.setText(Daily.status(this));}
   else networkInfo.setText((p.contains(Managed.ACTIVE)||Daily.enabled(p)?Daily.status(this)+"\n":"")+(hadService&&p.getBoolean("store",true)?"拦截安装界面    ·    ":"")+net);
  }
  if((daily||repeat)&&left==0){
   detail.setText("每天 "+time(p.getInt("a",1320))+" 至 "+(p.getInt("a",1320)>p.getInt("b",420)?"次日 ":"")+time(p.getInt("b",420))+(needsGuard()?"   ·   服务未开启":""));
   return;
  }
  String end=time((Guard.minute()+minutes)%1440);
  if(seconds>0){
   Calendar finish=Calendar.getInstance();finish.add(Calendar.SECOND,(int)seconds);
   end=time(finish.get(Calendar.HOUR_OF_DAY)*60+finish.get(Calendar.MINUTE));
  }
  detail.setText(!Managed.solo(p)&&needsGuard()&&!p.getBoolean("simple",false)?"尚未启用应用限制":seconds>0&&!Guard.issue.isEmpty()?Guard.issue:"预计 "+end+" 结束");
 }
 Runnable clock=new Runnable(){public void run(){
  if(p.contains(Daily.TEST)&&p.getLong(Daily.TEST,0)>0&&!Daily.testing(p)&&!p.getBoolean(Safety.RETRY,false)){Managed.restore(Main.this);draw();}
  boolean running=Schedule.seconds(p)>0;
  if(wasRunning!=running&&Daily.enabled(p))Daily.sync(Main.this);
  if(p.getLong("until",0)>0&&!running){
    if(exitDialog!=null)exitDialog.dismiss();
    if(p.contains("journalStart")){journal.finish();tab=0;toast("本次专注已完成");}
    Managed.restore(Main.this);Schedule.stop(p);Schedule.disarm(Main.this);draw();
   }
  if(Managed.solo(p)&&tab!=1||wasRunning!=running||hadService!=(Guard.live!=null)){
   if(exitDialog!=null&&wasRunning!=running)exitDialog.dismiss();
   draw();
  }
  update();h.postDelayed(this,1000);
 }};
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(p.contains(Managed.ACTIVE)){tab=1;draw();}}
 protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("tab",tab);out.putInt("minutes",minutes);out.putBoolean("repeat",repeat);}
 protected void onCreate(Bundle b){setTheme(Appearance.dark(this)?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);super.onCreate(b);getWindow().setBackgroundDrawable(new ColorDrawable(Appearance.dark(this)?0xff101822:0xffe4eff6));current=this;Schedule.init(this);p=Guard.prefs(this);journal=new Journal(p);journal.seed();desk=new Desk(this);tab=Schedule.seconds(p)>0?1:0;minutes=p.getInt("lastDuration",25);repeat=p.getBoolean("lastRepeat",p.getBoolean("daily",false));if(b!=null){tab=b.getInt("tab",tab);minutes=b.getInt("minutes",25);repeat=b.getBoolean("repeat");}getWindow().setStatusBarColor(Appearance.dark(this)?0xff101822:0xffd7e9e6);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);}
 protected void onResume(){super.onResume();Daily.resume(this);if(Managed.requested(this)&&!Managed.owner(this)&&!p.contains(Managed.ACTIVE))Safety.clearOptions(p);SystemPause.resume(this);draw();clock.run();}
 protected void onDestroy(){if(current==this)current=null;if(exitDialog!=null)exitDialog.dismiss();super.onDestroy();}
 protected void onPause(){h.removeCallbacks(clock);super.onPause();}
}

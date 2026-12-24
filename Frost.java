package local.focuspad;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.os.Build;


final class Frost extends AlertDialog.Builder {
 static final int BLUE=0xff155eb0, INK=0xff172e44;
 Frost(Context c){super(c,Appearance.dark(c)?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);}
 static boolean night(View v){return Appearance.dark(v.getContext());}
 static int dp(View v,int x){return Math.round(x*v.getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(View v,int r,int a,int b){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
  g.setCornerRadius(dp(v,r));g.setStroke(dp(v,1),night(v)?0x35ffffff:0xbfffffff);return g;
 }
 static void surface(Window w){
  View v=w.getDecorView();
  w.setDimAmount(night(v)?.32f:.21f);
  FrameLayout glass=null;ViewGroup panel=null;
  if(android.os.Build.MANUFACTURER.equalsIgnoreCase("HONOR")){
   ViewGroup p=w.findViewById(android.R.id.content);
   if(p instanceof FrameLayout&&p.getChildCount()==1){
    try{
     com.hihonor.uikit.transparency.api.HnVisualEffectLayout host=new com.hihonor.uikit.transparency.api.HnVisualEffectLayout(Appearance.forGlass(v.getContext()));
     com.hihonor.uikit.transparency.api.HnGlassEffect effect=new com.hihonor.uikit.transparency.api.HnGlassEffect();
     effect.setFollowSystemSettings(false);
     effect.setMaterialType(com.hihonor.uikit.transparency.api.HnMaterialType.LIQUID_GLASS);
     effect.setWidgetSize(com.hihonor.uikit.transparency.api.HnWidgetSize.BIG);
     effect.setSceneType(com.hihonor.uikit.transparency.api.HnSceneType.IMMERSIVE);
     effect.setAdaptToBackground(true);effect.setInteractive(true);
     host.setVisualEffect(effect);host.setRadius(dp(v,30));glass=host;panel=p;
    }catch(RuntimeException|LinkageError ex){android.util.Log.w("FocusPad","Dialog glass unavailable",ex);}
   }
  }
  if(glass!=null){
   View body=panel.getChildAt(0);ViewGroup.LayoutParams lp=body.getLayoutParams();
   panel.removeView(body);glass.addView(body,new FrameLayout.LayoutParams(-1,-2));panel.addView(glass,lp);
   w.setBackgroundDrawable(new ColorDrawable(0));
   body.setBackground(null);
   return;
  }
  w.setBackgroundDrawable(shape(v,30,night(v)?0xff233449:0xfff9fcff,night(v)?0xff101923:0xffe4eef8));
 }
 static StateListDrawable mark(View v,boolean radio){
  StateListDrawable s=new StateListDrawable();
  for(boolean on:new boolean[]{true,false}){
   GradientDrawable g=shape(v,radio?12:7,on?BLUE:night(v)?0xff243345:0x70ffffff,on?0xff2091cf:night(v)?0xff182637:0x90ffffff);
   g.setSize(dp(v,22),dp(v,22));g.setStroke(dp(v,2),on?BLUE:0xff748ea6);
   Drawable icon=g;
   if(on){GradientDrawable dot=shape(v,9,-1,-1);icon=new LayerDrawable(new Drawable[]{g,new InsetDrawable(dot,dp(v,6))});}
   s.addState(on?new int[]{android.R.attr.state_checked}:new int[]{},icon);
  }return s;
 }
 static void check(CheckBox b){Song.apply(b);b.setButtonTintList(null);b.setButtonDrawable(mark(b,false));b.setMinHeight(dp(b,48));}
 static void field(EditText e){
  StateListDrawable s=new StateListDrawable();GradientDrawable g=shape(e,16,night(e)?0xff263e56:0xfaffffff,night(e)?0xff213246:0xf5ffffff);g.setStroke(dp(e,2),BLUE);
  s.addState(new int[]{android.R.attr.state_focused},g);s.addState(new int[]{},shape(e,16,night(e)?0xff101b29:0xcfffffff,night(e)?0xff172536:0x95ffffff));
  e.setBackgroundTintList(null);e.setBackground(s);e.setPadding(dp(e,14),0,dp(e,14),0);e.setMinHeight(dp(e,48));e.setTextColor(night(e)?0xffeff6ff:INK);e.setHintTextColor(night(e)?0xffb1c7d9:0xff50677c);
 }
 static void decorate(View v){
  if(v instanceof EditText)field((EditText)v);
  else if(v instanceof CheckBox)check((CheckBox)v);
  else if(v instanceof ListView){
   ListView l=(ListView)v;l.setDivider(null);l.setBackgroundColor(0);l.setSelector(shape(l,14,0x302063ab,0x152063ab));
   l.addOnLayoutChangeListener((x,a,b,c,d,e,f,g,h)->{for(int i=0;i<l.getChildCount();i++)row(l,l.getChildAt(i));});
   l.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){public void onChildViewAdded(View p,View child){row(l,child);}public void onChildViewRemoved(View p,View child){}});
   for(int i=0;i<l.getChildCount();i++)row(l,l.getChildAt(i));
  }else if(v instanceof ViewGroup){ViewGroup p=(ViewGroup)v;for(int i=0;i<p.getChildCount();i++)decorate(p.getChildAt(i));}
  else if(v.getId()==android.R.id.message && v instanceof TextView){TextView t=(TextView)v;t.setTextColor(night(t)?0xffeff6ff:INK);t.setLineSpacing(dp(t,3),1);}
 }
 static void row(ListView l,View v){Song.apply(v);if(v instanceof TextView){TextView t=(TextView)v;if(t.getTag()==Frost.class)return;t.setTextColor(night(t)?0xffeff6ff:INK);t.setTextSize(16);t.setMinHeight(dp(t,52));if(t instanceof CheckedTextView){CheckedTextView c=(CheckedTextView)t;if(l.getChoiceMode()!=0){c.setCheckMarkTintList(null);c.setCheckMarkDrawable(mark(c,l.getChoiceMode()==1));c.setTag(Frost.class);}}}}
 @Override public AlertDialog show(){
  AlertDialog dialog=create();Window w=dialog.getWindow();w.setWindowAnimations(0);dialog.show();
  View v=w.getDecorView();surface(w);
  int width=v.getResources().getDisplayMetrics().widthPixels;
  if(Build.VERSION.SDK_INT>=30)width=w.getWindowManager().getCurrentWindowMetrics().getBounds().width();
  w.setLayout(Math.min(dp(v,484),width-dp(v,28)),-2);w.setElevation(dp(v,14));
  decorate(v);Song.apply(v);
  for(int id:new int[]{-1,-2,-3}){
   Button b=dialog.getButton(id);if(b==null||b.getVisibility()!=0)continue;
   boolean primary=id==-1;boolean danger=b.getText().toString().matches(".*(删除|解除|卸载).*" );
   int color=danger?0xffb52740:BLUE;
   b.setBackgroundTintList(null);b.setStateListAnimator(null);b.setElevation(0);b.setAllCaps(false);
   b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3379baff),primary?shape(b,24,primary?color:night(b)?0x1bffffff:0x00ffffff,primary?(danger?0xffa02036:0xff1375bb):night(b)?0x11ffffff:0x00ffffff):new android.graphics.drawable.ColorDrawable(0),null));
   b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0x88ffffff,primary?-1:night(b)?(danger?0xffff98a7:0xffa3d6ff):color}));
   b.setPadding(dp(b,14),0,dp(b,14),0);b.setMinHeight(dp(b,48));
   if(b.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)((ViewGroup.MarginLayoutParams)b.getLayoutParams()).setMarginStart(dp(b,5));
  }
  Button save=dialog.getButton(-1);
  if(save!=null && save.getParent() instanceof ViewGroup){
   ViewGroup actions=(ViewGroup)save.getParent();actions.setPadding(dp(v,16),dp(v,8),dp(v,16),dp(v,16));
  }
  if(Motion.enabled()){v.setAlpha(.9f);v.setScaleX(.981f);v.setScaleY(.981f);v.animate().alpha(1).scaleX(1).scaleY(1).setInterpolator(Motion.ease).setDuration(185).start();}return dialog;
 }
 static void error(EditText e,String msg){e.requestFocus();e.selectAll();e.announceForAccessibility(msg);notice(e,msg);}
 static void notice(View anchor,String msg){
  View root=anchor.getRootView();if(!(root instanceof ViewGroup)||!root.isAttachedToWindow()){Toast.makeText(anchor.getContext(),msg,Toast.LENGTH_LONG).show();return;}
  ViewGroup host=(ViewGroup)root;TextView old=host.findViewWithTag("focus-notice");if(old!=null)host.removeView(old);
  TextView t=new TextView(anchor.getContext());Song.apply(t);t.setTag("focus-notice");t.setText(msg);t.setTextColor(-1);t.setTextSize(15);t.setPadding(dp(t,18),dp(t,12),dp(t,18),dp(t,12));t.setBackground(shape(t,23,0xf025435e,0xf0193146));t.setElevation(dp(t,30));t.setAccessibilityLiveRegion(1);
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);lp.setMargins(dp(t,16),dp(t,40),dp(t,16),0);host.addView(t,lp);Motion.enter(t,0,-dp(t,6),0);t.postDelayed(()->host.removeView(t),3500);
 }
 static void time(Main a,String key,int n){
  LinearLayout box=new LinearLayout(a);box.setGravity(17);box.setPadding(a.dp(24),a.dp(16),a.dp(24),a.dp(8));
  EditText[] inputs={new EditText(a),new EditText(a)};
  for(int i=0;i<2;i++){
   EditText e=inputs[i];e.setInputType(2);e.setSingleLine();e.setSelectAllOnFocus(true);e.setGravity(17);e.setTextSize(25);e.setContentDescription(i==0?"小时":"分钟");e.setText(String.format(java.util.Locale.ROOT,"%02d",i==0?n/60:n%60));e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2)});
   box.addView(e,new LinearLayout.LayoutParams(0,a.dp(64),1));if(i==0){TextView colon=new TextView(a);colon.setTextColor(Appearance.dark(a)?-1:INK);colon.setText(" : ");colon.setTextSize(24);box.addView(colon);}
  }
  AlertDialog d=new Frost(a).setTitle(key.equals("a")?"开始时间 · 24 小时制":"结束时间 · 24 小时制").setView(box).setNegativeButton("取消",null).setPositiveButton("保存",null).show();
  d.getButton(-1).setOnClickListener(v->{int total=0;for(int i=0;i<2;i++){int x=-1;try{x=Integer.parseInt(inputs[i].getText().toString());}catch(NumberFormatException ignored){}if(x<0||x>(i==0?23:59)){error(inputs[i],i==0?"小时应为 00 至 23":"分钟应为 00 至 59");return;}total=total*60+x;}a.p.edit().putInt(key,total).apply();d.dismiss();a.draw();});
 }
}

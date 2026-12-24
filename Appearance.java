package local.focuspad;
import android.content.*;
import android.content.res.Configuration;
import android.view.*;
import android.widget.*;
import com.hihonor.uikit.transparency.api.HnGlassEffect;
import com.hihonor.uikit.transparency.api.HnSceneType;
import com.hihonor.uikit.transparency.api.HnVisualEffectLayout;
import com.hihonor.uikit.transparency.api.HnWidgetSize;
final class Appearance {
 static boolean dark(Context c){
  int mode=Guard.prefs(c).getInt("appearance",0);
  return mode==2 || (mode==0 && (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
 }
 static void choose(Main a){
  new Frost(a).setTitle("外观").setSingleChoiceItems(new String[]{"跟随系统","浅色","深色"},a.p.getInt("appearance",0),(d,i)->{
   d.dismiss();a.p.edit().putInt("appearance",i).apply();a.recreate();
  }).setNegativeButton("取消",null).show();
 }
 static Context forGlass(Context c){
  boolean dark=dark(c);
  int mode=c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK;
  if((mode==Configuration.UI_MODE_NIGHT_YES)==dark)return c;
  Configuration cfg=new Configuration(c.getResources().getConfiguration());
  cfg.uiMode=(cfg.uiMode&~Configuration.UI_MODE_NIGHT_MASK)|(dark?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO);
  return c.createConfigurationContext(cfg);
 }
 static HnVisualEffectLayout material(Context c,int radius){
  try{
   HnVisualEffectLayout host=new HnVisualEffectLayout(forGlass(c));
   HnGlassEffect glass=new HnGlassEffect();
   glass.setFollowSystemSettings(true);glass.setAdaptToBackground(true);
   glass.setWidgetSize(HnWidgetSize.SMALL);glass.setSceneType(HnSceneType.GENERAL);
   host.setVisualEffect(glass);host.setRadius(radius);return host;
  }catch(RuntimeException|LinkageError e){android.util.Log.d("FocusPad","Glass fallback",e);return null;}
 }
 static View wrap(Main a,View nav){
  HnVisualEffectLayout host=material(a,a.dp(31));if(host==null)return nav;
  host.addView(nav,-1,-1);((Motion.Rail)nav.getBackground()).nativeGlass=true;return host;
 }
 static void chip(TextView v,int radius,int tint){
  if(!(v.getParent() instanceof LinearLayout))return;
  LinearLayout parent=(LinearLayout)v.getParent();int index=parent.indexOfChild(v);
  FrameLayout host=material(v.getContext(),Frost.dp(v,radius));if(host==null)return;
  ViewGroup.LayoutParams lp=v.getLayoutParams();parent.removeView(v);
  v.setBackground(null);
  host.addView(v,-1,lp.height==-2?-2:-1);parent.addView(host,index,lp);
 }
}

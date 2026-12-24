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
 static View wrap(Main a,View nav){
  try{
   HnVisualEffectLayout host=new HnVisualEffectLayout(a);
   HnGlassEffect glass=new HnGlassEffect();
   glass.setFollowSystemSettings(true);
   glass.setAdaptToBackground(true);
   glass.setWidgetSize(HnWidgetSize.SMALL);
   glass.setSceneType(HnSceneType.GENERAL);
   host.setVisualEffect(glass);
   host.setRadius(a.dp(31));
   host.addView(nav,-1,-1);((Motion.Rail)nav.getBackground()).nativeGlass=true;return host;
  }catch(RuntimeException|LinkageError e){android.util.Log.d("FocusPad","Glass fallback: "+e.getClass().getSimpleName());return nav;}
 }
}

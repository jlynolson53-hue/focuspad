package local.focuspad;
import android.animation.*;
import androidx.dynamicanimation.animation.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.*;

final class Motion {
 static final android.view.animation.Interpolator ease=new PathInterpolator(.2f,.74f,.22f,1f);
 static boolean enabled(){return ValueAnimator.areAnimatorsEnabled();}
 static void enter(View view,float x,float y,int delay){
  if(!enabled())return;
  view.setTranslationX(x);view.setTranslationY(y);view.setAlpha(.68f);
  view.post(()->{
   if(!view.isAttachedToWindow()||!view.isShown()){view.setTranslationX(0);view.setTranslationY(0);view.setAlpha(1);return;}
   view.animate().translationX(0).translationY(0).alpha(1).setStartDelay(delay).setDuration(295).setInterpolator(ease).start();
  });
 }
 static class Rail extends Drawable{
  final Paint paint=new Paint(3);
  float pos;
  final int pad;boolean nativeGlass;final boolean night;
  Rail(Main a,int from,int to,View host){
   night=Appearance.dark(a);pad=a.dp(6);pos=to;
  }
  SpringAnimation slide;
  void move(int target){
   if(!enabled()){if(slide!=null)slide.cancel();pos=target;invalidateSelf();return;}
   if(slide==null){
    slide=new SpringAnimation(new FloatValueHolder(pos));
    slide.setMinimumVisibleChange(.001f);
    slide.setSpring(new SpringForce(target).setDampingRatio(.86f).setStiffness(420f));
    slide.addUpdateListener((anim,value,velocity)->{pos=value;invalidateSelf();});
   }
   slide.animateToFinalPosition(target);
  }
  public void draw(Canvas c){
   float w=getBounds().width(),h=getBounds().height(),r=h*.5f;
   if(!nativeGlass){paint.setColor(night?0xf01c2939:0xdfffffff);c.drawRoundRect(0,0,w,h,r,r,paint);}
   float slot=(w-2*pad)/3,x=pad+Math.max(0,Math.min(2,pos))*slot;
   float stretch=(float)Math.abs(Math.sin(pos*Math.PI))*pad;
   paint.setColor(night?0xe1365069:0xd2c9e6fc);c.drawRoundRect(x-stretch,pad*.7f,x+slot+stretch,h-pad*.7f,r,r,paint);
   if(!nativeGlass){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,pad/7f));paint.setColor(night?0x38ffffff:0xeaffffff);c.drawRoundRect(1,1,w-1,h-1,r,r,paint);paint.setStyle(Paint.Style.FILL);}
  }
  public void setAlpha(int a){} public void setColorFilter(ColorFilter f){} public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
 static final class Dial extends View{
  final Main a;
  final Paint pen=new Paint(3);
  final int color;
  Dial(Main a,int color){super(a);this.a=a;this.color=color;pen.setTypeface(Song.font(a,false));setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight();if(h<a.dp(45))return;
   float r=Math.min(w*.34f,h*.42f),cx=w*.5f,cy=h*.49f;
   float duration=Schedule.duration(a.p)*60f;
   long left=Schedule.seconds(a.p);
   float fraction=Math.max(0,Math.min(1,1-left/duration));
   if(Motion.enabled()&&!a.p.getBoolean("daily",false)&&Schedule.boot>=0&&a.p.getInt("boot",-1)==Schedule.boot&&a.p.contains("uptimeEnd")){
    fraction=Math.max(0,Math.min(1,1-(a.p.getLong("uptimeEnd",0)-android.os.SystemClock.elapsedRealtime())/(duration*1000f)));
    if(left>0&&isShown())postInvalidateDelayed(100);
   }
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);
   pen.setColor(color);pen.setStrokeWidth(a.dp(3));pen.setAlpha(55);
   c.drawArc(cx-r,cy-r,cx+r,cy+r,140,260,false,pen);
   pen.setAlpha(235);c.drawArc(cx-r,cy-r,cx+r,cy+r,140,260*fraction,false,pen);
   pen.setStyle(Paint.Style.FILL);
   double angle=Math.toRadians(140+260*fraction);
   c.drawCircle(cx+r*(float)Math.cos(angle),cy+r*(float)Math.sin(angle),a.dp(5),pen);
   pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(Math.min(a.dp(24),r*.45f));
   float size=pen.getTextSize();pen.setColor(a.darkPanel?0xc2193445:0xccf6faf4);c.drawRoundRect(cx-1.65f*size,cy-.87f*size,cx+1.65f*size,cy+.87f*size,size,size,pen);pen.setColor(color);
   c.drawText((int)(fraction*100)+"%",cx,cy+pen.getTextSize()*.34f,pen);
  }
 }
}

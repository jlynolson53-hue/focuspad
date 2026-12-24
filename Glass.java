package local.focuspad;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;

/** A small software backdrop sampler. Never samples other windows or screen contents. */
final class Glass extends Drawable {
    static final class Surface {
        final View host;
        final Drawable scene;
        final boolean dark;
        Bitmap blurred;
        int w,h;
        Surface(View parent, Drawable source,boolean dark) {
            host=parent;scene=source;this.dark=dark;
        }
        void prepare(){
            int width=host.getWidth(),height=host.getHeight();
            if(w==width&&h==height&&blurred!=null)return;
            w=width;h=height;
            float scale=0.42f/host.getResources().getDisplayMetrics().density;
            int bw=Math.max(2,Math.round(width*scale)),bh=Math.max(2,Math.round(height*scale));
            Bitmap b=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);
            Canvas g=new Canvas(b);g.scale(bw/(float)w,bh/(float)h);
            scene.setBounds(0,0,w,h);scene.draw(g);
            int[] pixels=new int[bw*bh],scratch=new int[bw*bh];
            b.getPixels(pixels,0,bw,0,0,bw,bh);
            for(int pass=0;pass<3;pass++){
                smooth(pixels,scratch,bw,bh,4);
                smooth(scratch,pixels,bh,bw,4);
            }
            b.setPixels(pixels,0,bw,0,0,bw,bh);
            blurred=b;
        }
        static void smooth(int[] in,int[] out,int w,int h,int radius) {
            int count=radius*2+1;
            for(int y=0;y<h;y++){
                int r=0,g=0,b=0;
                for(int i=-radius;i<w+radius;i++){
                    int color=in[y*w+Math.max(0,Math.min(w-1,i))];
                    r+=Color.red(color);g+=Color.green(color);b+=Color.blue(color);
                    if(i>=radius){
                        out[(i-radius)*h+y]=Color.rgb(r/count,g/count,b/count);
                        color=in[y*w+Math.max(0,i-2*radius)];
                        r-=Color.red(color);g-=Color.green(color);b-=Color.blue(color);
                    }
                }
            }
        }
    }
    final Surface s;
    final View owner;
    final boolean button;
    final float density;
    final Paint paint=new Paint(3);
    final RectF rect=new RectF();
    Bitmap cached,source;
    int lastX,lastY,lastW,lastH;
    Glass(Surface s,View v,boolean button){
        this.s=s;owner=v;this.button=button;density=v.getResources().getDisplayMetrics().density;
    }
    void refract(int x,int y,int w,int h,float radius) {
        if(source==s.blurred&&lastX==x&&lastY==y&&lastW==w&&lastH==h)return;
        source=s.blurred;lastX=x;lastY=y;lastW=w;lastH=h;
        int bw=source.getWidth(),bh=source.getHeight();
        int[] src=new int[bw*bh];source.getPixels(src,0,bw,0,0,bw,bh);
        int cols=Math.max(2,(int)(w/density*.68f)),rows=Math.max(2,(int)(h/density*.68f));
        int[] result=new int[cols*rows];
        float depth=(button?9:14)*density;
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++){
            float px=(i+.5f)*w/cols,py=(j+.5f)*h/rows;
            float dx=px-w*.5f,dy=py-h*.5f;
            float qx=Math.abs(dx)-w*.5f+radius,qy=Math.abs(dy)-h*.5f+radius;
            float ax=Math.max(qx,0),ay=Math.max(qy,0);
            float distance=(float)Math.sqrt(ax*ax+ay*ay);
            float t=Math.max(0,Math.min(1,(distance-radius+depth)/depth));
            float k=t*t*depth*1.45f/Math.max(1,distance);
            float u=x+px-Math.copySign(ax*k,dx),v=y+py-Math.copySign(ay*k,dy);
            int sx=Math.max(0,Math.min(bw-1,(int)(u*bw/s.w)));
            int sy=Math.max(0,Math.min(bh-1,(int)(v*bh/s.h)));
            result[j*cols+i]=src[sy*bw+sx];
        }
        cached=Bitmap.createBitmap(result,cols,rows,Bitmap.Config.ARGB_8888);
    }
    public void draw(Canvas c){
        int w=getBounds().width(),h=getBounds().height();
        if(w==0||h==0||s.host.getWidth()==0||s.host.getHeight()==0)return;
        int x=0,y=0;
        for(View child=owner;child!=s.host;){
            x+=child.getLeft();y+=child.getTop();
            ViewParent p=child.getParent();if(!(p instanceof View))return;child=(View)p;
        }
        s.prepare();
        float radius=Math.min(Math.min(w,h)/2f,(button?32:34)*density);
        refract(x,y,w,h,radius);
        rect.set(0,0,w,h);
        BitmapShader shader=new BitmapShader(cached,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        Matrix m=new Matrix();m.setScale(w/(float)cached.getWidth(),h/(float)cached.getHeight());shader.setLocalMatrix(m);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setShader(shader);
        c.drawRoundRect(rect,radius,radius,paint);
        int top=button?s.dark?0xd2265262:0xc5ffffff:s.dark?0x7c15273e:0x9fffffff;
        int bottom=button?s.dark?0xc0153546:0x9af0fff8:s.dark?0xb012263a:0xc2e6f4ef;
        paint.setShader(new LinearGradient(0,0,0,h,top,bottom,Shader.TileMode.CLAMP));
        c.drawRoundRect(rect,radius,radius,paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.3f*density);
        rect.inset(.72f*density,.72f*density);
        paint.setShader(new LinearGradient(0,0,w*.5f,h,new int[]{0xeeffffff,0x55ffffff,0x1cffffff,0xaaffffff},null,Shader.TileMode.CLAMP));
        c.drawRoundRect(rect,radius,radius,paint);
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);
    }
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int a){}
    public void setColorFilter(ColorFilter f){}
}

package local.focuspad;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.widget.TextView;
final class Song {
 static Typeface regular,bold;
 static Typeface font(Context c,boolean strong){
  if(regular==null){
   android.content.res.Resources r=c.getResources();int id=r.getIdentifier("song","font",c.getPackageName());
   try{regular=r.getFont(id);}catch(RuntimeException ex){regular=Typeface.SERIF;}
   bold=Typeface.create(regular,Typeface.BOLD);
  }
  return strong?bold:regular;
 }
 static void apply(View v){
  if(v instanceof TextView){TextView t=(TextView)v;Typeface f=t.getTypeface();t.setTypeface(font(t.getContext(),f!=null&&f.isBold()));}
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)apply(g.getChildAt(i));}
 }
}

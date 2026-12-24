package local.focuspad;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class Desk {
    final Main a;
    final Journal j;
    final boolean night; final int ink,gray,blue;
    static final int[][] scenes={{0xff294b65,0xff87afc2,0xfff2d6a3},{0xff5a5074,0xffbc8d99,0xfff5cfb1},{0xff215f61,0xff74ad9f,0xfff3edbe},{0xff35406c,0xff696a9e,0xfffbe2ca}};
    Desk(Main m){a=m;j=m.journal;night=Appearance.dark(m);ink=night?0xffeff6ff:0xff192831;gray=night?0xffb5c7dc:0xff566879;blue=night?0xffa4daff:0xff2364a3;}
    int d(int n){return a.dp(n);}
    TextView text(LinearLayout l,String name,int size,int color){
        TextView t=a.label(l,name,size,color);t.setTextColor(color);return t;
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
    static class Cover extends Drawable {
        final int index;
        Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        Cover(int palette){index=palette%4;}
        public void draw(Canvas c){
            float w=getBounds().width(),h=getBounds().height();
            if(w<1||h<1)return;
            c.save();
            Path clip=new Path();clip.addRoundRect(new RectF(0,0,w,h),h*.14f,h*.14f,Path.Direction.CW);c.clipPath(clip);
            int[] pal=scenes[index];
            pen.setShader(new LinearGradient(0,0,w,h*.2f,pal[0],pal[1],Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,pen);pen.setShader(null);
            pen.setColor(pal[2]);
            if(index==0||index==3)c.drawCircle(w*.62f,h*.34f,h*.108f,pen);
            if(index==1){
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(h*.012f);
                for(int i=0;i<3;i++){float x=w*(.52f+.06f*i),y=h*(i==1?.23f:.32f);
                Path bird=new Path();bird.moveTo(x-h*.068f,y);bird.quadTo(x-h*.03f,y,x,y+h*.036f);bird.quadTo(x+h*.02f,y,x+h*.068f,y);c.drawPath(bird,pen);}
                pen.setStyle(Paint.Style.FILL);
            }
            if(index==2){
                pen.setAlpha(90);
                for(int k=0;k<3;k++)c.drawRoundRect(w*(.59f+.035f*k),h*(.26f+.05f*k),w*(.75f+.02f*k),h*(.28f+.05f*k),4,4,pen);
                pen.setAlpha(255);
            }
            for(int k=0;k<3;k++){
                Path p=new Path();p.moveTo(0,h);
                for(int n=0;n<=320;n++){
                    double u=n/320d;
                    double v=.56+.14*k+.09*Math.sin(10*u+index*1.6+k*2.7)+.035*Math.sin(u*19+index+k)+.009*Math.sin(u*96);
                    p.lineTo((float)u*w,(float)v*h);
                }
                p.lineTo(w,h);p.close();
                pen.setColor(pal[0]);pen.setAlpha(70+k*40);c.drawPath(p,pen);
            }
            pen.setAlpha(255);pen.setShader(new LinearGradient(0,0,w,0,new int[]{0x50142731,0x05142731,0x51142731},new float[]{0,.63f,1},Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,pen);pen.setShader(null);c.restore();
        }
        public void setAlpha(int alpha){} public void setColorFilter(ColorFilter f){} public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    int previous=-1;
    TextView pauseState;
    void refresh(){
        if(pauseState==null||a.tab!=0)return;
        boolean show=a.p.contains(SystemPause.KEY)||SystemPause.running;
        pauseState.setVisibility(show?View.VISIBLE:View.GONE);
        if(show){
            long secs=Math.max(0,(a.p.getLong(SystemPause.END,0)-android.os.SystemClock.elapsedRealtime()+999)/1000);
            pauseState.setText(SystemPause.running?SystemPause.status+"   ·   "+Schedule.durationText(secs)+"    ›":"有待恢复的应用    ›");
        }
    }
    View nav(){
        LinearLayout nav=new LinearLayout(a);nav.setGravity(17);
        nav.setPadding(d(6),d(4),d(6),d(4));
        GradientDrawable bg=a.bg(0xf6ffffff);bg.setCornerRadius(d(32));bg.setStroke(2,0xaaffffff);nav.setBackground(new Motion.Rail(a,previous,a.tab,nav));
        nav.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View view,Outline outline){outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),d(32));}});
        nav.setElevation(d(5));
        String[] names={"待办","锁机","统计"};
        for(int i=0;i<3;i++){
            int pos=i;boolean selected=a.tab==i;
            LinearLayout item=col();item.setGravity(17);nav.addView(item);a.flex(item,d(54));
            int col=selected?blue:gray;
            View icon=new View(a){
                protected void onDraw(Canvas c){
                    super.onDraw(c);c.scale(getWidth()/24f,getHeight()/24f);
                    Paint p=new Paint(3);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(col);
                    if(pos==0){for(int k=0;k<3;k++){c.drawLine(8,5+7*k,20,5+7*k,p);c.drawPoint(3,5+7*k,p);}}
                    else if(pos==1){c.drawRoundRect(4,10,20,21,3,3,p);c.drawArc(7,2,17,16,180,180,false,p);c.drawLine(12,14,12,16,p);}
                    else {p.setStrokeWidth(3);c.drawLine(5,11,5,20,p);c.drawLine(12,4,12,20,p);c.drawLine(19,8,19,20,p);}
                }
            };
            item.addView(icon,d(21),d(21));
            TextView t=text(item,names[i],12,col);t.setPadding(0,d(1),0,0);t.setGravity(17);
            if(selected){t.setTypeface(Typeface.DEFAULT_BOLD);}
            item.setOnClickListener(v->{if(pos!=a.tab){a.tab=pos;a.draw();}});a.bounce(item);item.setContentDescription(names[i]);
        }
        return Appearance.wrap(a,nav);
    }
    void attach(View content){
        FrameLayout root=new FrameLayout(a);
        root.addView(content,-1,-1);
        int w=Math.min(a.getResources().getConfiguration().screenWidthDp-40,392);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(w),d(62),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=d(12);root.addView(nav(),lp);a.setContentView(root);
        if(previous>=0&&previous!=a.tab)Motion.enter(content,d(previous<a.tab?18:-18),0,0);
        previous=a.tab;
    }
    TextView action(LinearLayout row,String s,Runnable r){
        TextView v=text(row,s,15,blue);v.setGravity(17);v.setMinHeight(d(46));v.setMinWidth(d(54));
        v.setBackground(a.bg(night?0xbd29394b:0xc8ffffff));v.setPadding(d(15),0,d(15),0);v.setOnClickListener(x->r.run());a.bounce(v);
        v.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));return v;
    }
    void show(){
        a.getWindow().setStatusBarColor(night?0xff101822:0xffe4eff6);a.getWindow().setNavigationBarColor(night?0xff0b1018:0xfff8f9fa);
        a.getWindow().getDecorView().setSystemUiVisibility(night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        a.darkPanel=night;a.link=ink;
        LinearLayout page=col();
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xff101822,0xff151e2b,0xff0b1018}:new int[]{0xffe4eff6,0xfff4f7f9,0xfff8fafb}));
        int width=a.getResources().getConfiguration().screenWidthDp;
        int margin=d(Math.max(width>=780?40:15,(width-1050)/2));
        LinearLayout header=a.row(page);header.setPadding(margin,d(15),margin,d(10));
        TextView title=text(header,a.tab==0?"待办":"专注统计",26,ink);title.setTypeface(Typeface.DEFAULT_BOLD);a.flex(title,-2);
        if(a.tab==2)action(header,"外观",()->Appearance.choose(a));
        boolean pending=a.p.getBoolean("daily",false)||Schedule.seconds(a.p)>0;
        if(a.tab==0){
            action(header,width<470?"系统":"系统限制",()->SystemPause.open(a));header.addView(new View(a),d(8),1);
            if(pending)action(header,"查看计时",()->{a.tab=1;a.draw();});
            else action(header,a.p.getBoolean("soloTask",false)?"单应用":a.p.getBoolean("strict",false)?"专注限制已开":"专注限制",this::strict);
            header.addView(new View(a),d(10),1);
            TextView plus=action(header,"＋",()->editor(-1));plus.setTextSize(24);plus.setContentDescription("添加待办");
        }
        ScrollView sc=new ScrollView(a);page.addView(sc,-1,-1);
        LinearLayout list=col();a.body=list;list.setPadding(margin,d(8),margin,d(100));sc.addView(list);
        if(a.tab==0){
            JSONArray logs=j.data("logs");int seconds=0,finished=0;
            String today=Journal.day(System.currentTimeMillis());
            for(int i=0;i<logs.length();i++){
                JSONObject row=logs.optJSONObject(i);
                if(row!=null&&today.equals(row.optString("day"))){
                    seconds+=row.optInt("seconds");if(row.optBoolean("complete"))finished++;
                }
            }
            LinearLayout summary=a.row(list);
            summary.setPadding(d(2),0,d(2),d(16));
            TextView day=text(summary,new java.text.SimpleDateFormat("M月d日  EEEE",Locale.CHINA).format(new Date()),14,gray);
            day.setPadding(0,0,0,0);a.flex(day,-2);
            TextView totals=text(summary,"今日专注  "+seconds/60+" 分钟   ·   "+finished+" 次",14,blue);
            totals.setPadding(0,d(5),0,d(5));totals.setOnClickListener(v->{a.tab=2;a.draw();});
            pauseState=action(list,"",()->SystemPause.open(a));
            LinearLayout.LayoutParams state=new LinearLayout.LayoutParams(-1,d(50));state.bottomMargin=d(14);
            pauseState.setLayoutParams(state);refresh();
            JSONArray tasks=j.data("tasks");
            boolean wide=width>=900;
            LinearLayout r=null;
            for(int i=0;i<tasks.length();i++){
                if(!wide||i%2==0){r=a.row(list);r.setGravity(Gravity.TOP);}
                View tile=tile(i,tasks.optJSONObject(i));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,d(wide?148:110),1);
                lp.setMargins(d(wide&&i%2==1?9:0),0,d(wide&&i%2==0?9:0),d(15));
                r.addView(tile,lp);if(previous!=0&&i<8)Motion.enter(tile,0,d(12),i*19);
                if(wide&&i==tasks.length()-1&&i%2==0){
                    View empty=new View(a);LinearLayout.LayoutParams blank=new LinearLayout.LayoutParams(0,1,1);blank.leftMargin=d(9);r.addView(empty,blank);
                }
            }
            if(tasks.length()==0)action(list,"添加第一条待办",()->editor(-1));
        }else stats(list);
        attach(page);
    }
    View tile(int i,JSONObject task){
        LinearLayout card=new LinearLayout(a);card.setGravity(16);card.setPadding(d(10),0,d(14),0);card.setBackground(new Cover(task.optInt("color")));
        LinearLayout left=col();left.setGravity(Gravity.CENTER_VERTICAL);card.addView(left);a.flex(left,-1);
        String name=task.optString("name");int min=task.optInt("min");boolean done=task.optBoolean("done");
        TextView t=text(left,name,20,Color.WHITE);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);t.setShadowLayer(3,0,1,0x66112031);
        if(done)t.setPaintFlags(t.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
        String today=Journal.day(System.currentTimeMillis());int count=0;
        JSONArray logs=j.data("logs");
        for(int k=0;k<logs.length();k++){JSONObject log=logs.optJSONObject(k);if(today.equals(log.optString("day"))&&name.equals(log.optString("name"))&&log.optBoolean("complete"))count++;}
        TextView caption=text(left,min+" 分钟"+(count>0?"     今日 "+count+" 次":""),14,0xfff1f5f9);caption.setMaxLines(1);
        left.setOnClickListener(v->editor(i));card.setOnLongClickListener(v->{editor(i);return true;});
        left.setOnLongClickListener(v->{editor(i);return true;});
        TextView start=action(card,done?"恢复":"开始",()->{
            if(done){j.save(i,Journal.entry(name,min,task.optInt("color"),false));show();return;}
            a.startTask(name,min);
        });
        start.setTextColor(Color.WHITE);start.setMinWidth(d(82));GradientDrawable chip=a.bg(0x40132235);chip.setStroke(d(1),0x75ffffff);chip.setCornerRadius(d(24));start.setBackground(chip);
        return card;
    }
    void strict(){
        if(Managed.owner(a)){
            new Frost(a).setTitle("待办番茄钟")
             .setItems(new String[]{"只计时","单应用锁定 · 只允许留白","按白名单限制 · 无障碍"},(d,i)->{
               if(i==2){legacy();return;}
               a.p.edit().putBoolean("soloTask",i==1).putBoolean("strict",false).apply();show();
             }).setNegativeButton("取消",null).show();return;
        }
        legacy();
    }
    void legacy(){
        boolean enabled=a.p.getBoolean("strict",false);
        new Frost(a).setTitle("待办专注限制")
          .setMessage("开启后，待办计时期间只放行锁机页选择的普通应用。系统设置仍可使用。断网仅在锁机页主动开启。")
          .setNeutralButton("调整名单",(d,i)->{a.tab=1;a.draw();})
          .setNegativeButton("取消",null)
          .setPositiveButton(enabled?"关闭限制":"开启限制",(d,i)->{
            if(!enabled&&Guard.live==null){
              a.toast("请开启留白专注无障碍服务，再打开专注限制");
              a.startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));return;
            }
            a.p.edit().putBoolean("soloTask",false).putBoolean("strict",!enabled).apply();show();
          }).show();
    }
    void editor(int index){
        JSONArray data=j.data("tasks");
        JSONObject old=index==-1?Journal.entry("",25,data.length()%4,false):data.optJSONObject(index);
        LinearLayout content=col();content.setPadding(d(24),d(8),d(24),0);
        EditText name=new EditText(a);name.setHint("待办名称");name.setSingleLine(true);name.setText(old.optString("name"));
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(48)});content.addView(name,-1,d(58));
        LinearLayout r=a.row(content);text(r,"时长",16,ink).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        EditText minutes=new EditText(a);minutes.setSingleLine(true);minutes.setInputType(InputType.TYPE_CLASS_NUMBER);minutes.setGravity(17);
        minutes.setText(""+old.optInt("min"));minutes.setSelectAllOnFocus(true);r.addView(minutes);a.flex(minutes,d(56));
        text(r,"分钟",16,ink).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        CheckBox done=new CheckBox(a);done.setText("已完成");done.setChecked(old.optBoolean("done"));if(index>=0)content.addView(done);
        AlertDialog.Builder builder=new Frost(a).setTitle(index<0?"添加待办":"编辑待办").setView(content).setNegativeButton("取消",null).setPositiveButton("保存",null);
        if(index>=0)builder.setNeutralButton("删除",(v,i)->new Frost(a).setTitle("删除这条待办？").setMessage("已记录的专注时长将保留。").setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->{j.save(index,null);show();}).show());
        AlertDialog popup=builder.show();
        minutes.setContentDescription("专注时长，分钟");
        ((LinearLayout.LayoutParams)minutes.getLayoutParams()).setMargins(d(12),d(12),d(12),d(8));
        popup.getButton(-1).setOnClickListener(v->{
            String title=name.getText().toString().trim();int mins=0;
            try{mins=Integer.parseInt(minutes.getText().toString());}catch(Exception ignored){}
            if(title.isEmpty()){Frost.error(name,"请输入待办名称");return;}
            if(mins<1||mins>720){Frost.error(minutes,"限 1 至 720 分钟");return;}
            if(index<0)j.add(title,mins,old.optInt("color"),false);
            else j.save(index,Journal.entry(title,mins,old.optInt("color"),done.isChecked()));
            popup.dismiss();show();
        });
    }
    void stats(LinearLayout list){
        JSONArray logs=j.data("logs");int[] totals=new int[7];String[] keys=new String[7];
        Calendar date=Calendar.getInstance();int count=0,max=60;
        for(int i=6;i>=0;i--){keys[i]=Journal.day(date.getTimeInMillis());date.add(Calendar.DATE,-1);}
        for(int i=0;i<logs.length();i++){
            JSONObject item=logs.optJSONObject(i);String day=item.optString("day");
            for(int k=0;k<7;k++)if(keys[k].equals(day)){
                totals[k]+=item.optInt("seconds");max=Math.max(max,totals[k]);if(k==6&&item.optBoolean("complete"))count++;
            }
        }
        text(list,"今天  "+(totals[6]/60)+" 分钟    完成 "+count+" 次",21,ink);
        LinearLayout chart=a.row(list);chart.setGravity(Gravity.BOTTOM);chart.setBackground(a.bg(night?0xff1c2a39:Color.WHITE));
        for(int i=0;i<7;i++){
            LinearLayout col=col();col.setGravity(17);chart.addView(col);a.flex(col,-2);
            text(col,""+totals[i]/60,12,ink).setGravity(17);
            View bar=new View(a);bar.setBackground(a.bg(i==6?blue:night?0xff507694:0xffadcadc));col.addView(bar,d(16),d(3+100*totals[i]/max));
            TextView day=text(col,i==6?"今天":keys[i].substring(5).replace("-","/"),12,gray);day.setPadding(0,d(8),0,d(12));day.setGravity(17);
        }
        a.gap(list,18);text(list,"最近记录",18,ink);
        if(logs.length()==0)text(list,"完成一次待办计时后，记录会出现在这里。",14,gray);
        for(int i=logs.length()-1;i>=Math.max(0,logs.length()-30);i--){
            JSONObject log=logs.optJSONObject(i);LinearLayout line=a.row(list);
            TextView t=text(line,log.optString("name"),16,ink);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);a.flex(t,-2);
            text(line,log.optString("day").substring(5)+"   "+log.optInt("seconds")/60+"分"+log.optInt("seconds")%60+"秒"+(log.optBoolean("complete")?"  完成":"  中断"),13,gray).setLayoutParams(new LinearLayout.LayoutParams(-2,d(46)));
        }
    }
}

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
    FrameLayout shell;LinearLayout strip;Motion.Rail rail;
    int[] offsets=new int[3];
    ScrollView scrollOf(View v){if(v instanceof ScrollView)return (ScrollView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(g.getChildAt(i) instanceof ScrollView)return (ScrollView)g.getChildAt(i);}return null;}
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
        strip=nav;rail=new Motion.Rail(a,previous,a.tab,nav);nav.setBackground(rail);
        nav.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View view,Outline outline){outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),d(32));}});
        nav.setElevation(d(2));
        String[] names={"待办","锁机","统计"};
        for(int i=0;i<3;i++){
            int pos=i;boolean selected=a.tab==i;
            LinearLayout item=col();item.setGravity(17);nav.addView(item);a.flex(item,d(54));
            int col=selected?blue:gray;
            View icon=new View(a){
                protected void onDraw(Canvas c){
                    super.onDraw(c);c.scale(getWidth()/24f,getHeight()/24f);
                    Paint p=new Paint(3);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(pos==a.tab?blue:gray);
                    if(pos==0){for(int k=0;k<3;k++){c.drawLine(8,5+7*k,20,5+7*k,p);c.drawPoint(3,5+7*k,p);}}
                    else if(pos==1){c.drawRoundRect(4,10,20,21,3,3,p);c.drawArc(7,2,17,16,180,180,false,p);c.drawLine(12,14,12,16,p);}
                    else {p.setStrokeWidth(3);c.drawLine(5,11,5,20,p);c.drawLine(12,4,12,20,p);c.drawLine(19,8,19,20,p);}
                }
            };
            item.addView(icon,d(21),d(21));
            TextView t=text(item,names[i],12,col);t.setPadding(0,d(1),0,0);t.setGravity(17);
            if(selected){t.setTypeface(Song.font(a,true));}
            item.setOnClickListener(v->{if(pos!=a.tab){a.tab=pos;a.draw();}});a.bounce(item);item.setContentDescription(names[i]);
        }
        return Appearance.wrap(a,nav);
    }
    void attach(View content){
        if(shell==null||shell.getParent()==null){
            shell=new FrameLayout(a);shell.addView(content,-1,-1);
            int w=Math.min(a.getResources().getConfiguration().screenWidthDp-40,392);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(w),d(62),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin=d(12);shell.addView(nav(),lp);a.setContentView(shell);
        }else{
            ScrollView old=scrollOf(shell.getChildAt(0));if(old!=null&&previous>=0)offsets[previous]=old.getScrollY();
            shell.removeViewAt(0);shell.addView(content,0,new FrameLayout.LayoutParams(-1,-1));
            if(previous!=a.tab){rail.move(a.tab);}
        }
        for(int k=0;k<3;k++){
            LinearLayout item=(LinearLayout)strip.getChildAt(k);boolean on=k==a.tab;
            item.setSelected(on);item.getChildAt(0).invalidate();TextView label=(TextView)item.getChildAt(1);
            label.setTypeface(on?Song.font(a,true):Song.font(a,false));label.setTextColor(on?blue:gray);
        }
        ScrollView sc=scrollOf(content);int target=offsets[a.tab];if(sc!=null&&target>0)sc.post(()->sc.scrollTo(0,target));
        previous=a.tab;
    }
    TextView action(LinearLayout row,String s,Runnable r){
        TextView v=text(row,s,15,blue);v.setGravity(17);v.setMinHeight(d(48));v.setMinWidth(d(54));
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
        TextView title=text(header,a.tab==0?"待办":"专注统计",26,ink);title.setTypeface(Song.font(a,true));a.flex(title,-2);
        if(a.tab==2)action(header,"外观",()->Appearance.choose(a));
        boolean pending=a.p.getBoolean("daily",false)||Schedule.seconds(a.p)>0;
        if(a.tab==0){
            action(header,width<470?"系统":"系统限制",()->SystemPause.open(a));header.addView(new View(a),d(8),1);
            if(pending)action(header,"查看计时",()->{a.tab=1;a.draw();});
            else action(header,a.p.getBoolean("soloTask",false)?"单应用":a.p.getBoolean("strict",false)?"专注限制已开":"专注限制",this::strict);
            header.addView(new View(a),d(10),1);
            TextView plus=action(header,"＋",()->editor(-1));plus.setTextSize(24);plus.setContentDescription("添加待办");
        }
        for(int k=header.getChildCount()-1;k>0;k--){View child=header.getChildAt(k);if(child instanceof TextView){TextView b=(TextView)child;boolean plus="＋".contentEquals(b.getText());if(plus){b.setPadding(0,0,0,0);b.setMinWidth(0);b.setLayoutParams(new LinearLayout.LayoutParams(d(48),d(48)));}Appearance.chip(b,24,night?0x80223245:0x70ffffff);}}
        ScrollView sc=new ScrollView(a);page.addView(sc,-1,-1);
        LinearLayout list=col();a.body=list;list.setPadding(margin,d(8),margin,d(100));sc.addView(list);
        if(a.tab==0){
            HashMap<String,Integer> completedToday=new HashMap<>();
            JSONArray logs=j.data("logs");int seconds=0,finished=0;
            String today=Journal.day(System.currentTimeMillis());
            for(int i=0;i<logs.length();i++){
                JSONObject row=logs.optJSONObject(i);
                if(row!=null&&today.equals(row.optString("day"))){
                    seconds+=row.optInt("seconds");if(row.optBoolean("complete")){finished++;String key=row.optString("name");completedToday.put(key,completedToday.getOrDefault(key,0)+1);}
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
            boolean wide=width>=760 && a.getResources().getConfiguration().fontScale<=1.3f;
            ArrayList<Integer> order=new ArrayList<>();ArrayList<Integer> archive=new ArrayList<>();
            for(int k=0;k<tasks.length();k++){JSONObject o=tasks.optJSONObject(k);Plans.normalize(o);if(Plans.hidden(o))archive.add(k);}
            for(boolean completed:new boolean[]{false,true})for(int k=0;k<tasks.length();k++)if(!Plans.hidden(tasks.optJSONObject(k))&&tasks.optJSONObject(k).optBoolean("done")==completed)order.add(k);
            LinearLayout r=null;
            for(int i=0;i<order.size();i++){
                if(!wide||i%2==0){r=a.row(list);r.setGravity(Gravity.TOP);}
                int source=order.get(i);View tile=tile(source,tasks.optJSONObject(source),completedToday);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,d((wide?136:116)+Math.max(0,(int)((a.getResources().getConfiguration().fontScale-1)*76))),1);
                lp.setMargins(d(wide&&i%2==1?9:0),0,d(wide&&i%2==0?9:0),d(15));
                r.addView(tile,lp);if(previous<0&&i<6)Motion.enter(tile,0,d(7),i*16);
                if(wide&&i==order.size()-1&&i%2==0){
                    View empty=new View(a);LinearLayout.LayoutParams blank=new LinearLayout.LayoutParams(0,1,1);blank.leftMargin=d(9);r.addView(empty,blank);
                }
            }
            if(!archive.isEmpty())action(list,"已归档 · "+archive.size(),()->{String[] labels=new String[archive.size()];for(int k=0;k<labels.length;k++)labels[k]=tasks.optJSONObject(archive.get(k)).optString("name");new Frost(a).setTitle("已归档").setItems(labels,(v,k)->editor(archive.get(k))).show();});
            if(order.isEmpty())action(list,"添加第一条待办",()->editor(-1));
        }else stats(list);
        attach(page);
    }
    View tile(int i,JSONObject task,Map<String,Integer> completedToday){
        LinearLayout card=new LinearLayout(a);card.setGravity(16);card.setPadding(d(10),0,d(14),0);card.setBackground(new Cover(task.optInt("color")));
        LinearLayout left=col();left.setGravity(Gravity.CENTER_VERTICAL);card.addView(left);a.flex(left,-1);
        String name=task.optString("name");int min=task.optInt("min");boolean done=task.optBoolean("done");
        TextView t=text(left,name,20,Color.WHITE);t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);t.setShadowLayer(3,0,1,0x66112031);
        if(done)t.setPaintFlags(t.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
        int count=completedToday.getOrDefault(name,0);
        TextView caption=text(left,Plans.caption(task)+(count>0?"     今日 "+count+" 次":""),14,0xfff1f5f9);caption.setMaxLines(2);caption.setEllipsize(TextUtils.TruncateAt.END);
        if(task.optInt("kind")!=0){
            int unit=task.optInt("unit");float actual=unit==2?task.optInt("hits"):task.optLong("seconds")/(unit==1?3600f:60f);
            float ratio=Math.max(0f,Math.min(1f,actual/Math.max(1,task.optInt("amount"))));
            FrameLayout track=new FrameLayout(a);track.setBackground(a.bg(0x40ffffff));track.setContentDescription("进度 "+Math.round(ratio*100)+"%");
            View fill=new View(a);fill.setBackground(a.bg(0xedffffff));fill.setPivotX(0);fill.setScaleX(ratio);track.addView(fill,-1,-1);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,d(4));params.setMargins(d(8),d(4),d(16),0);left.addView(track,params);
            if(previous<0&&Motion.enabled()){fill.setScaleX(0);fill.animate().scaleX(ratio).setDuration(330).setInterpolator(Motion.ease).start();}
        }
        left.setContentDescription(name+"，"+min+" 分钟，"+(done?"已完成，":"")+"点按编辑");left.setOnClickListener(v->editor(i));card.setOnLongClickListener(v->{editor(i);return true;});
        left.setOnLongClickListener(v->{editor(i);return true;});
        TextView start=action(card,done?"恢复":task.optInt("mode")==2?"打卡":a.p.contains("watch_"+task.optString("id"))?"计时中":"开始",()->{
            if(done){Plans.mark(task,false);j.save(i,task);show();return;}
            Plans.launch(this,task);
        });
        start.setContentDescription((done?"恢复待办":"开始专注")+name+"，"+min+" 分钟");start.setTextColor(Color.WHITE);start.setMinWidth(d(82));GradientDrawable chip=a.bg(0x82132235);chip.setStroke(d(1),0x75ffffff);chip.setCornerRadius(d(24));start.setBackground(chip);
        Appearance.chip(start,24,0x83122438);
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
        if(index>=0&&a.p.contains("watch_"+old.optString("id"))){Plans.launch(this,old);return;}
        Plans.normalize(old);Plans plan=new Plans(this,old);
        LinearLayout content=col();content.setPadding(d(24),d(12),d(24),d(8));
        EditText name=new EditText(a);name.setHint("待办名称");name.setSingleLine(true);name.setText(old.optString("name"));
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(48)});content.addView(name,-1,d(58));
        LinearLayout r=a.row(content);text(r,"时长",16,ink).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        EditText minutes=new EditText(a);minutes.setSingleLine(true);minutes.setInputType(InputType.TYPE_CLASS_NUMBER);minutes.setGravity(17);
        minutes.setText(""+old.optInt("min"));minutes.setSelectAllOnFocus(true);r.addView(minutes);a.flex(minutes,d(56));
        text(r,"分钟",16,ink).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        LinearLayout shortcuts=a.row(content);shortcuts.setPadding(0,d(6),0,d(6));
        TextView[] choices=new TextView[4];int[] lengths={15,25,35,45};
        for(int k=0;k<4;k++){
            final int m=lengths[k];TextView choice=action(shortcuts,""+m,()->{minutes.setText(""+m);minutes.setSelection(minutes.length());});
            choices[k]=choice;choice.setPadding(0,0,0,0);choice.setMinWidth(0);choice.setContentDescription(m+" 分钟");
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,d(48),1);params.setMargins(d(3),0,d(3),0);choice.setLayoutParams(params);
        }
        for(TextView choice:choices)choice.setOnTouchListener((v,event)->{
            int action=event.getActionMasked();if(action==MotionEvent.ACTION_CANCEL)return true;
            float x=v.getLeft()+event.getX();
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_MOVE){
                for(TextView target:choices)if(x>=target.getLeft()&&x<target.getRight()&&!target.isSelected()){
                    target.performClick();target.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);break;
                }
            }
            return true;
        });
        Runnable update=()->{for(int k=0;k<4;k++){
            boolean active=minutes.getText().toString().equals(""+lengths[k]);TextView c=choices[k];c.setSelected(active);
            c.setTextColor(active?(night?0xffd9eeff:0xff104584):blue);c.setBackground(a.bg(active?(night?0xff34577a:0xffcde5ff):night?0xff223142:0xffe8eef4));
        }};
        minutes.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int i,int n,int j){}public void onTextChanged(CharSequence s,int i,int n,int j){}public void afterTextChanged(Editable e){update.run();}});update.run();
        content.removeView(r);content.removeView(shortcuts);plan.build(content,name,r,shortcuts);content.addView(r);content.addView(shortcuts);plan.advanced(content);
        CheckBox done=new CheckBox(a);done.setText("已完成");done.setChecked(old.optBoolean("done"));if(index>=0)content.addView(done);
        ScrollView form=new ScrollView(a);form.addView(content);
        AlertDialog.Builder builder=new Frost(a).setTitle(index<0?"添加待办":"编辑待办").setView(form).setNegativeButton("取消",null).setPositiveButton("保存",null);
        if(index>=0)builder.setNeutralButton("删除",null);
        AlertDialog popup=builder.show();
        if(index>=0)popup.getButton(-3).setOnClickListener(v->new Frost(a).setTitle("删除「"+old.optString("name")+"」？").setMessage("已记录的专注时长将保留。").setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->{j.save(index,null);popup.dismiss();show();}).show());
        minutes.setContentDescription("专注时长，分钟");
        ((LinearLayout.LayoutParams)minutes.getLayoutParams()).setMargins(d(12),d(12),d(12),d(8));
        popup.getButton(-1).setOnClickListener(v->{
            String title=name.getText().toString().trim();int mins=0;
            try{mins=Integer.parseInt(minutes.getText().toString());}catch(Exception ignored){}
            if(title.isEmpty()){Frost.error(name,"请输入待办名称");return;}
            if(plan.mode!=0)mins=old.optInt("min",25);
            if(mins<1||mins>720){Frost.error(minutes,"限 1 至 720 分钟");return;}
            JSONObject saved=plan.save(title,mins,done.isChecked());if(saved==null)return;
            j.save(index<0?data.length():index,saved);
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
            final String dateKey=keys[i];final int duration=totals[i];
            col.setContentDescription(dateKey+"，专注"+duration/60+"分钟，查看详情");
            col.setOnClickListener(v->{StringBuilder details=new StringBuilder();
                for(int j=logs.length()-1;j>=0;j--){JSONObject entry=logs.optJSONObject(j);if(entry!=null&&dateKey.equals(entry.optString("day")))details.append(entry.optString("name")).append(" · ").append(entry.optInt("seconds")/60).append(" 分 ").append(entry.optInt("seconds")%60).append(" 秒").append(entry.optBoolean("complete")?" 完成":" 中断").append("\n");}
                new Frost(a).setTitle(dateKey+" · "+duration/60+" 分钟").setMessage(details.length()==0?"当天没有专注记录":details.toString()).setPositiveButton("关闭",null).show();});
            if(Motion.enabled()){bar.setPivotY(d(3+100*totals[i]/max));bar.setScaleY(.15f);bar.animate().scaleY(1).setDuration(340).setStartDelay(i*25).setInterpolator(Motion.ease).start();}
            TextView day=text(col,i==6?"今天":keys[i].substring(5).replace("-","/"),12,gray);day.setPadding(0,d(8),0,d(12));day.setGravity(17);
        }
        a.gap(list,18);text(list,"最近记录",18,ink);
        if(logs.length()==0)text(list,"完成一次待办计时后，记录会出现在这里。",14,gray);
        for(int i=logs.length()-1;i>=Math.max(0,logs.length()-30);i--){
            JSONObject log=logs.optJSONObject(i);LinearLayout line=a.row(list);
            TextView t=text(line,log.optString("name"),16,ink);t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);a.flex(t,-2);
            text(line,log.optString("day").substring(5)+"   "+log.optInt("seconds")/60+"分"+log.optInt("seconds")%60+"秒"+(log.optBoolean("complete")?"  完成":"  中断"),13,gray).setLayoutParams(new LinearLayout.LayoutParams(-2,d(48)));
        }
    }
}

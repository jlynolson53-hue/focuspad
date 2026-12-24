package local.focuspad;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class AppList {
    final Main a;
    final SortedMap<String,String> names = new TreeMap<>();
    final Set<String> selection;
    final Set<String> visible = new LinkedHashSet<>();
    final Set<String> hidden = new HashSet<>();
    final Map<String,Drawable> icons = new HashMap<>();
    LinearLayout list;
    EditText query;
    TextView count;
    AlertDialog dialog;
    AppList(Main main) {
        a=main;
        selection=new HashSet<>(a.p.getStringSet("allow",Main.defaults()));
        PackageManager pm=a.getPackageManager();
        Set<String> known=new HashSet<>();
        for(ResolveInfo info:pm.queryIntentActivities(Guard.launch(),0)){
            String id=info.activityInfo.packageName;
            if(id.equals(a.getPackageName())||!known.add(id))continue;
            String name=info.loadLabel(pm).toString();
            names.put(names.containsKey(name)?name+" · "+id:name,id);
            if(Guard.isStore(id)&&a.p.getBoolean("store",true))hidden.add(id);
        }
        selection.retainAll(names.values());
    }
    void updateCount(){
        count.setText("已选 "+selection.size()+" 个应用"+(Collections.disjoint(hidden,selection)?"":" · 商店拦截优先"));
    }
    void filter(String keyword){
        list.removeAllViews();
        visible.clear();
        String key=keyword.trim().toLowerCase(Locale.ROOT);
        for(Map.Entry<String,String> item:names.entrySet()){
            String name=item.getKey(),id=item.getValue();
            if(!(name+" "+id).toLowerCase(Locale.ROOT).contains(key))continue;
            visible.add(id);
            CheckBox cb=new CheckBox(a);Frost.check(cb);
            cb.setText(name+(hidden.contains(id)?"  ·  商店拦截优先":""));
            cb.setTextColor(Appearance.dark(a)?0xffd8eaff:a.ink);cb.setTextSize(16);
            cb.setPadding(a.dp(10),0,a.dp(8),0);cb.setMinHeight(a.dp(58));
            cb.setChecked(selection.contains(id));
            cb.setOnCheckedChangeListener((v,on)->{
                if(on)selection.add(id);else selection.remove(id);
                updateCount();
            });
            try {
                if(!icons.containsKey(id))icons.put(id,a.getPackageManager().getApplicationIcon(id));
                Drawable ic=icons.get(id);
                ic.setBounds(0,0,a.dp(34),a.dp(34));
                cb.setCompoundDrawables(ic,null,null,null);cb.setCompoundDrawablePadding(a.dp(12));
            }catch(Exception ignored){}
            list.addView(cb,-1,-2);
        }
        if(visible.isEmpty())a.label(list,"找不到匹配的应用",15,a.muted).setTextColor(Appearance.dark(a)?0xffd8eaff:a.muted);
    }
    void show(){
        LinearLayout l=new LinearLayout(a);l.setOrientation(1);
        l.setPadding(a.dp(20),a.dp(12),a.dp(20),0);
        query=new EditText(a);query.setHint("搜索应用名称或包名");query.setSingleLine(true);
        query.setTextSize(16);l.addView(query,-1,a.dp(54));
        count=a.label(l,"",14,a.green);count.setTextColor(Appearance.dark(a)?0xffd8eaff:a.green);updateCount();
        ScrollView scroll=new ScrollView(a);
        list=new LinearLayout(a);list.setOrientation(1);scroll.addView(list);
        int height=Math.max(150,Math.min(400,a.getResources().getConfiguration().screenHeightDp-300));
        l.addView(scroll,new LinearLayout.LayoutParams(-1,a.dp(height),1));
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int m){}
            public void afterTextChanged(Editable editable){}
            public void onTextChanged(CharSequence s,int i,int n,int m){filter(s.toString());scroll.scrollTo(0,0);}
        });
        filter("");
        dialog=new Frost(a).setTitle("允许使用的应用").setView(l)
            .setPositiveButton("保存",(d,i)->{
                a.p.edit().putStringSet("allow",new HashSet<>(selection)).apply();
                a.draw();
            }).setNegativeButton("取消",null).show();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
    }
}

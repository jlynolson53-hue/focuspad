package local.focuspad;

import android.content.SharedPreferences;
import android.os.SystemClock;
import org.json.*;
import java.util.*;

final class Journal {
    final SharedPreferences p;
    Journal(SharedPreferences prefs){p=prefs;}
    JSONArray data(String key){
        try{return new JSONArray(p.getString(key,"[]"));}catch(Exception e){return new JSONArray();}
    }
    void seed(){
        if(p.contains("tasks"))return;
        add("阅读",25,0,false);
        add("写作业",45,1,false);
        add("背单词",15,2,false);
    }
    void add(String name,int minutes,int color,boolean done){
        JSONArray tasks=data("tasks");
        tasks.put(entry(name,minutes,color,done));
        p.edit().putString("tasks",tasks.toString()).apply();
    }
    static JSONObject entry(String name,int minutes,int color,boolean done){
        try{return new JSONObject().put("name",name).put("min",minutes).put("color",color).put("done",done);}
        catch(JSONException e){throw new IllegalArgumentException(e);}
    }
    void save(int i,JSONObject value){
        JSONArray tasks=data("tasks");
        try{if(value==null)tasks.remove(i);else tasks.put(i,value);}catch(JSONException e){return;}
        p.edit().putString("tasks",tasks.toString()).apply();
    }
    static String day(long ms){
        return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date(ms));
    }
    void start(String name,int minutes,boolean limited,String id){
        p.edit().putString("journalId",id).putString("taskName",name).putBoolean("simple",!limited)
          .putLong("journalStart",System.currentTimeMillis()).apply();
        Schedule.start(p,minutes);
    }
    void finish(){
        if(!p.contains("journalStart"))return;
        long left=Schedule.seconds(p);
        int seconds=(int)Math.max(0,Schedule.duration(p)*60L-left);
        long end=left==0?p.getLong("until",System.currentTimeMillis()):System.currentTimeMillis();
        JSONArray rows=data("logs");
        try{
            if(seconds>0)rows.put(new JSONObject().put("end",end).put("day",day(end)).put("seconds",seconds)
                .put("name",p.getString("taskName","专注")).put("complete",left==0));
        }catch(JSONException ignored){}
        Plans.credit(this,p.getString("journalId",""),seconds,left==0,end);
        p.edit().remove("journalId").putString("logs",rows.toString()).remove("journalStart").remove("taskName").remove("simple").apply();
    }
}

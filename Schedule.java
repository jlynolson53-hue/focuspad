package local.focuspad;

import android.content.Context;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.Calendar;

/** One-shot sessions use the monotonic clock until reboot. Daily plans follow local time. */
final class Schedule {
    static int boot = -1;
    static final String END_ACTION="local.focuspad.END";
    static PendingIntent endIntent(Context c){
        return PendingIntent.getBroadcast(c,16,new Intent(c,Restore.class).setAction(END_ACTION),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void arm(Context c,SharedPreferences p){
        if(p.getBoolean("daily",false))return;
        long until=p.getLong("until",0);
        if(until<=0)return;
        try{
            AlarmManager am=c.getSystemService(AlarmManager.class);
            if(am!=null)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,until,endIntent(c));
        }catch(RuntimeException ignored){}
    }
    static void disarm(Context c){
        try{c.getSystemService(AlarmManager.class).cancel(endIntent(c));}catch(RuntimeException ignored){}
    }
    static void init(Context context) {
        try {
            boot = Settings.Global.getInt(context.getContentResolver(), "boot_count", -1);
        } catch (RuntimeException e) { boot = -1; }
    }
    static long seconds(SharedPreferences p) {
        if (p.getBoolean("daily", false)) {
            Calendar c = Calendar.getInstance();
            int now = c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
            int start = p.getInt("a",1320), end = p.getInt("b",420);
            if (!Plan.contains(now,start,end)) return 0;
            return Plan.remaining(now,end)*60L-c.get(Calendar.SECOND);
        }
        long remaining = p.getLong("until",0)-System.currentTimeMillis();
        if (boot>=0 && boot==p.getInt("boot",-1) && p.contains("uptimeEnd"))
            remaining = p.getLong("uptimeEnd",0)-SystemClock.elapsedRealtime();
        return Math.max(0, (remaining+999)/1000);
    }
    static int duration(SharedPreferences p) {
        return p.getBoolean("daily",false)
              ? Plan.remaining(p.getInt("a",1320),p.getInt("b",420))
              : p.getInt("duration",25);
    }
    static void start(SharedPreferences p,int minutes) {
        if (minutes<0 || minutes>720) throw new IllegalArgumentException();
        SharedPreferences.Editor ed = p.edit().putBoolean("daily",minutes==0);
        if (minutes==0) ed.remove("until").remove("uptimeEnd").remove("boot");
        else ed.putLong("until",System.currentTimeMillis()+minutes*60000L)
              .putLong("uptimeEnd",SystemClock.elapsedRealtime()+minutes*60000L)
              .putInt("boot",boot).putInt("duration",minutes);
        ed.apply();
    }
    static void stop(SharedPreferences p) {
        p.edit().remove("until").remove("uptimeEnd").remove("boot").putBoolean("daily",false).apply();
    }
    static String durationText(long seconds) {
        return seconds>=3600
            ? String.format(java.util.Locale.ROOT,"%d:%02d:%02d", seconds/3600,(seconds/60)%60,seconds%60)
            : String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
    }
}

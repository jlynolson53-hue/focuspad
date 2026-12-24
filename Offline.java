package local.focuspad;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
public class Offline extends VpnService {
 static boolean running;
 ParcelFileDescriptor fd;
 Handler h=new Handler(Looper.getMainLooper());
 Runnable expiry=new Runnable(){public void run(){
  if(Guard.live==null||Guard.left(Guard.prefs(Offline.this))==0||!Guard.prefs(Offline.this).getBoolean("offline",false))stopSelf();
  else h.postDelayed(this,1000);
 }};
 public int onStartCommand(Intent i,int flags,int start){
  try{
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("vpn","离线专注",2));
   startForeground(1,new Notification.Builder(this,"vpn").setSmallIcon(android.R.drawable.ic_lock_idle_lock)
    .setContentTitle("留白专注 · 本地断网中").setContentText("点此查看时间或提前结束")
    .setContentIntent(PendingIntent.getActivity(this,1,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
   if(fd==null)fd=new Builder().setSession("留白专注").addAddress("10.88.0.1",32).addAddress("fd88::1",128)
     .addRoute("0.0.0.0",0).addRoute("::",0).establish();
   if(fd==null)throw new Exception();
   running=true;Guard.issue="";expiry.run();
  }catch(Exception ex){Guard.issue="断网失败，请检查 VPN 授权";stopSelf();}
  return START_NOT_STICKY;
 }
 public void onRevoke(){Guard.issue="VPN 被关闭，网络限制已解除";super.onRevoke();}
 public void onDestroy(){running=false;h.removeCallbacks(expiry);try{if(fd!=null)fd.close();}catch(Exception ignored){}super.onDestroy();}
}

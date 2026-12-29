package ir.zyvora.vaghttamomeh;

import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class UsageMonitorService extends Service {
    Handler h=new Handler(); UsageStatsManager usage; String foreground=""; long last=0, eventCursor=0, dailyUsed=0, appUsed=0; boolean overlay=false; View overlayView;
    static final String PREF="vaght_prefs";
    Runnable tick=new Runnable(){public void run(){check();h.postDelayed(this,5000);}};
    @Override public void onCreate(){super.onCreate();usage=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);startForeground(7,notification());last=System.currentTimeMillis();eventCursor=last-60000;dailyUsed=getSharedPreferences(PREF,0).getLong("used_daily",0);h.post(tick);}
    Notification notification(){String channel="vaght_monitor";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"پایش زمان استفاده",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}return new Notification.Builder(this,channel).setContentTitle("وقت تمومه فعال است").setContentText("زمان استفاده گوشی در حال پایش است").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build();}
    void check(){
        long now=System.currentTimeMillis();resetIfNewDay(now);
        android.content.SharedPreferences p=getSharedPreferences(PREF,0);
        if(now<p.getLong("break_until",0)){hideOverlay();last=now;return;}
        String pkg=topPackage(now);
        if(!pkg.isEmpty()&&!pkg.equals(getPackageName())){long delta=Math.min(10000,Math.max(0,now-last));dailyUsed+=delta;appUsed+=delta;getSharedPreferences(PREF,0).edit().putLong("used_daily",dailyUsed).putLong("used:"+pkg, getSharedPreferences(PREF,0).getLong("used:"+pkg,0)+delta).apply();}
        last=now;
        long daily=p.getLong("daily",10800000);
        if(daily>0&&dailyUsed>=daily&&!p.getBoolean("warn_daily",false)){p.edit().putBoolean("warn_daily",true).apply();show("وقت تمومههههه!","سهمیه روزانه‌ات تمام شد. می‌توانی همچنان از گوشی استفاده کنی.");}
        long lim=p.getLong("limit:"+pkg,0), used=p.getLong("used:"+pkg,0);
        if(lim>0&&used>=lim&&!p.getBoolean("warn:"+pkg,false)){p.edit().putBoolean("warn:"+pkg,true).apply();show("وقت تمومه!","زمان مجاز این برنامه تمام شد.");}
    }
    android.content.SharedPreferences p(){return getSharedPreferences(PREF,0);}
    void resetIfNewDay(long now){String day=new java.text.SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(now));if(!day.equals(p().getString("day",""))){p().edit().putString("day",day).putLong("used_daily",0).putBoolean("warn_daily",false).remove("break_until").apply();dailyUsed=0;for(Map.Entry<String,?> e:p().getAll().entrySet())if(e.getKey().startsWith("used:")||e.getKey().startsWith("warn:"))p().edit().remove(e.getKey()).apply();}}
    String topPackage(long now){if(usage==null)return foreground;try{UsageEvents ev=usage.queryEvents(eventCursor,now);UsageEvents.Event e=new UsageEvents.Event();while(ev.hasNextEvent()){ev.getNextEvent(e);if(e.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED)foreground=e.getPackageName();else if((e.getEventType()==UsageEvents.Event.MOVE_TO_BACKGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_PAUSED)&&e.getPackageName().equals(foreground))foreground="";}eventCursor=now;return foreground;}catch(Exception ex){return foreground;}}
    void show(String title,String message){if(!Settings.canDrawOverlays(this)||overlay)return;try{WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(42,38,42,38);box.setGravity(Gravity.CENTER);box.setBackgroundColor(0xff171d32);TextView t=new TextView(this);t.setText(title);t.setTextColor(Color.WHITE);t.setTextSize(27);t.setGravity(Gravity.CENTER);TextView m=new TextView(this);m.setText(message);m.setTextColor(0xffc4cce0);m.setTextSize(15);m.setGravity(Gravity.CENTER);m.setPadding(0,22,0,22);Button b=new Button(this);b.setText("باشه، فهمیدم");b.setOnClickListener(v->hideOverlay());box.addView(t);box.addView(m);box.addView(b);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-2,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.CENTER;wm.addView(box,lp);overlayView=box;overlay=true;}catch(Exception ignored){}}
    void hideOverlay(){if(!overlay)return;try{if(overlayView!=null)((WindowManager)getSystemService(WINDOW_SERVICE)).removeViewImmediate(overlayView);}catch(Exception ignored){}overlayView=null;overlay=false;}
    @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
    @Override public void onDestroy(){h.removeCallbacks(tick);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}

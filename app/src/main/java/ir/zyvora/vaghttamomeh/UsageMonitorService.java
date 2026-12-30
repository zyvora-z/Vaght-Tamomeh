package ir.zyvora.vaghttamomeh;

import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class UsageMonitorService extends Service {
 Handler h=new Handler();UsageStatsManager usage;String foreground="";long last=0,eventCursor=0,dailyUsed=0;boolean overlay=false;View overlayView;TextView countdown;
 static final String PREF="vaght_prefs";
 Runnable tick=new Runnable(){@Override public void run(){check();h.postDelayed(this,1000);}};
 @Override public void onCreate(){super.onCreate();usage=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);startForeground(7,notification());last=System.currentTimeMillis();eventCursor=last-60000;dailyUsed=p().getLong("used_daily",0);h.post(tick);}
 Notification notification(){String channel="vaght_monitor";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"پایش زمان استفاده",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}return new Notification.Builder(this,channel).setContentTitle("وقت تمومه فعال است").setContentText("پایش سهمیه روزانه").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build();}
 android.content.SharedPreferences p(){return getSharedPreferences(PREF,0);}
 void check(){long now=System.currentTimeMillis();resetIfNewDay(now);long until=p().getLong("break_until",0);if(until>now){hideOverlay();return;}if(until!=0)p().edit().remove("break_until").apply();
 String pkg=topPackage(now);if(!pkg.isEmpty()&&!pkg.equals(getPackageName())){long delta=Math.min(5000,Math.max(0,now-last));dailyUsed+=delta;p().edit().putLong("used_daily",dailyUsed).putLong("used:"+pkg,p().getLong("used:"+pkg,0)+delta).apply();}last=now;
 long daily=p().getLong("daily",10800000);if(daily>0&&dailyUsed>=daily){if(!p().getBoolean("limit_reached",false))p().edit().putBoolean("limit_reached",true).apply();showFullScreen();}
 }
 void resetIfNewDay(long now){String day=new java.text.SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(now));if(!day.equals(p().getString("day",""))){p().edit().putString("day",day).putLong("used_daily",0).putBoolean("limit_reached",false).remove("break_until").apply();dailyUsed=0;hideOverlay();for(String k:new ArrayList<>(p().getAll().keySet()))if(k.startsWith("used:")||k.startsWith("warn:"))p().edit().remove(k).apply();}}
 String topPackage(long now){if(usage==null)return foreground;try{UsageEvents ev=usage.queryEvents(eventCursor,now);UsageEvents.Event e=new UsageEvents.Event();while(ev.hasNextEvent()){ev.getNextEvent(e);if(e.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED)foreground=e.getPackageName();else if((e.getEventType()==UsageEvents.Event.MOVE_TO_BACKGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_PAUSED)&&e.getPackageName().equals(foreground))foreground="";}eventCursor=now;return foreground;}catch(Exception ex){return foreground;}}
 GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(48);d.setStroke(3,0xffe33d55);return d;}
 void showFullScreen(){if(!Settings.canDrawOverlays(this)||overlay)return;try{WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);boolean dark=p().getBoolean("dark",false);int bg=dark?0xff100b16:0xfff2f7ff,fg=dark?Color.WHITE:0xff172b4d,accent=dark?0xffe33d55:0xff2878e8;LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);box.setPadding(48,64,48,64);box.setBackgroundColor(bg);
 TextView brand=new TextView(this);brand.setText("ZYVORA  •  WELLBEING");brand.setTextColor(accent);brand.setTextSize(13);brand.setGravity(Gravity.CENTER);TextView title=new TextView(this);title.setText("وقت تمومه!");title.setTextColor(fg);title.setTextSize(34);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);TextView message=new TextView(this);message.setText("سهمیه امروز تمام شده است. این صفحه تا ریست روزانه فعال می‌ماند.");message.setTextColor(fg);message.setTextSize(16);message.setGravity(Gravity.CENTER);message.setPadding(0,30,0,45);
 Button rest=new Button(this);rest.setText("استراحت ۱۰ دقیقه‌ای");rest.setTextColor(Color.WHITE);rest.setBackground(shape(accent));rest.setOnClickListener(v->{p().edit().putLong("break_until",System.currentTimeMillis()+600000).apply();hideOverlay();});countdown=new TextView(this);countdown.setText("ریست سهمیه: ساعت ۰۰:۰۰");countdown.setTextColor(accent);countdown.setTextSize(14);countdown.setGravity(Gravity.CENTER);
 box.addView(brand);box.addView(title);box.addView(message);box.addView(rest,new LinearLayout.LayoutParams(-1,dp(58)));box.addView(countdown);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.CENTER;wm.addView(box,lp);overlayView=box;overlay=true;}catch(Exception ignored){}}
 int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 void hideOverlay(){if(!overlay)return;try{((WindowManager)getSystemService(WINDOW_SERVICE)).removeViewImmediate(overlayView);}catch(Exception ignored){}overlayView=null;overlay=false;}
 @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
 @Override public void onDestroy(){h.removeCallbacks(tick);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
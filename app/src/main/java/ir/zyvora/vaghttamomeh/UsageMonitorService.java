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
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import java.util.*;
import java.security.MessageDigest;

public class UsageMonitorService extends Service {
 Handler h=new Handler();UsageStatsManager usage;String foreground="";long last=0,eventCursor=0,dailyUsed=0;boolean overlay=false;View overlayView;TextView countdown,remaining;String blockedPkg="";
 static final String PREF="vaght_prefs";
 Runnable tick=new Runnable(){public void run(){check();h.postDelayed(this,1000);}};
 @Override public void onCreate(){super.onCreate();usage=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);startForeground(7,notification());last=System.currentTimeMillis();eventCursor=last-60000;dailyUsed=p().getLong("used_daily",0);h.post(tick);}
 Notification notification(){String channel="vaght_monitor";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"پایش زمان استفاده",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}return new Notification.Builder(this,channel).setContentTitle("وقت تمومه فعال است").setContentText("پایش سهمیه روزانه").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build();}
 android.content.SharedPreferences p(){return getSharedPreferences(PREF,0);}
 void check(){long now=System.currentTimeMillis();resetIfNewDay(now);if(!p().getBoolean("master_enabled",true)){hideOverlay();last=now;return;}long until=p().getLong("break_until",0);if(until>now){hideOverlay();last=now;return;}if(until!=0)p().edit().remove("break_until").apply();
 String pkg=topPackage(now);if(!pkg.isEmpty()&&!pkg.equals(getPackageName())){long delta=Math.min(5000,Math.max(0,now-last));dailyUsed+=delta;long appUsed=p().getLong("used:"+pkg,0)+delta;p().edit().putLong("used_daily",dailyUsed).putLong("used:"+pkg,appUsed).apply();}last=now;
 long daily=p().getLong("daily",10800000);boolean dailyBlocked=daily>0&&dailyUsed>=daily;long appLimit=pkg.isEmpty()?0:p().getLong("limit:"+pkg,0);boolean appEnabled=!pkg.isEmpty()&&p().getBoolean("app_enabled:"+pkg,true);boolean appBlocked=appEnabled&&appLimit>0&&p().getLong("used:"+pkg,0)>=appLimit;
 if((dailyBlocked||appBlocked)&&!pkg.equals(getPackageName())){blockedPkg=appBlocked?pkg:"";showFullScreen(dailyBlocked,appLimit);}else hideOverlay();
 }
 void resetIfNewDay(long now){String day=new java.text.SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(now));if(!day.equals(p().getString("day",""))){p().edit().putString("day",day).putLong("used_daily",0).putBoolean("limit_reached",false).remove("break_until").apply();dailyUsed=0;hideOverlay();for(String k:new ArrayList<>(p().getAll().keySet()))if(k.startsWith("used:")||k.startsWith("warn:"))p().edit().remove(k).apply();}}
 String topPackage(long now){if(usage==null)return foreground;try{UsageEvents ev=usage.queryEvents(eventCursor,now);UsageEvents.Event e=new UsageEvents.Event();while(ev.hasNextEvent()){ev.getNextEvent(e);if(e.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED)foreground=e.getPackageName();else if((e.getEventType()==UsageEvents.Event.MOVE_TO_BACKGROUND||e.getEventType()==UsageEvents.Event.ACTIVITY_PAUSED)&&e.getPackageName().equals(foreground))foreground="";}eventCursor=now;return foreground;}catch(Exception ex){return foreground;}}
 GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(22));d.setStroke(dp(2),0xffe33d55);return d;}
 void showFullScreen(boolean dailyBlocked,long appLimit){if(!Settings.canDrawOverlays(this))return;if(overlay){updateOverlay(dailyBlocked,appLimit);return;}try{boolean dark=p().getBoolean("dark",false);int bg=dark?0xff100b16:0xfff2f7ff,fg=dark?Color.WHITE:0xff172b4d,accent=dark?0xffe33d55:0xff2878e8;LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);box.setPadding(dp(32),dp(48),dp(32),dp(48));box.setBackgroundColor(bg);
 TextView brand=new TextView(this);brand.setText("ZYVORA  •  WELLBEING");brand.setTextColor(accent);brand.setTextSize(13);brand.setGravity(Gravity.CENTER);TextView title=new TextView(this);title.setText("وقت تمومه!");title.setTextColor(fg);title.setTextSize(34);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);TextView message=new TextView(this);message.setText(dailyBlocked?"سهمیه روزانه تمام شده است.":"زمان مجاز این برنامه تمام شده است.");message.setTextColor(fg);message.setTextSize(16);message.setGravity(Gravity.CENTER);message.setPadding(0,dp(24),0,dp(24));
 remaining=new TextView(this);remaining.setTextColor(accent);remaining.setTextSize(15);remaining.setGravity(Gravity.CENTER);countdown=new TextView(this);countdown.setTextColor(accent);countdown.setTextSize(14);countdown.setGravity(Gravity.CENTER);
 Button rest=new Button(this);rest.setText("استراحت ۱۰ دقیقه‌ای");rest.setTextColor(Color.WHITE);rest.setBackground(shape(accent));rest.setOnClickListener(v->askPassword());box.addView(brand);box.addView(title);box.addView(message);box.addView(remaining);box.addView(rest,new LinearLayout.LayoutParams(-1,dp(58)));box.addView(countdown);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.CENTER;((WindowManager)getSystemService(WINDOW_SERVICE)).addView(box,lp);overlayView=box;overlay=true;updateOverlay(dailyBlocked,appLimit);}catch(Exception ignored){}}
 void updateOverlay(boolean dailyBlocked,long appLimit){if(remaining!=null)remaining.setText(dailyBlocked?"باقی‌مانده سهمیه امروز: ۰۰:۰۰":"محدودیت برنامه فعال است");if(countdown!=null){long now=System.currentTimeMillis();Calendar c=Calendar.getInstance();c.add(Calendar.DAY_OF_YEAR,1);c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);long reset=c.getTimeInMillis()-now;long s=Math.max(0,reset/1000);long breakLeft=Math.max(0,p().getLong("break_until",0)-now);countdown.setText(String.format(Locale.US,"ریست روزانه: %02d:%02d:%02d",s/3600,(s/60)%60,s%60));}}
 void askPassword(){String salt=p().getString("break_salt",""),expected=p().getString("break_hash","");if(salt.isEmpty()||expected.isEmpty()){Toast.makeText(this,"ابتدا در تنظیمات برنامه رمز استراحت تعیین کن.",Toast.LENGTH_LONG).show();return;}EditText input=new EditText(this);input.setInputType(2|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);input.setHint("رمز ۴ تا ۶ رقمی");AlertDialog dialog=new AlertDialog.Builder(getApplicationContext()).setTitle("تأیید رمز استراحت").setView(input).setNegativeButton("لغو",null).setPositiveButton("تأیید",(d,w)->{if(hash(salt,input.getText().toString()).equals(expected)){p().edit().putLong("break_until",System.currentTimeMillis()+600000).apply();hideOverlay();}else Toast.makeText(this,"رمز اشتباه است.",Toast.LENGTH_SHORT).show();}).create();try{dialog.getWindow();dialog.getWindow();}catch(Exception ignored){}dialog.getWindow();dialog.getWindow();dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setType(Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_SYSTEM_ALERT);}
 static String hash(String salt,String value){try{byte[] b=MessageDigest.getInstance("SHA-256").digest((salt+":"+value).getBytes("UTF-8"));StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.US,"%02x",x));return s.toString();}catch(Exception e){return "";}}
 int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 void hideOverlay(){if(!overlay)return;try{((WindowManager)getSystemService(WINDOW_SERVICE)).removeViewImmediate(overlayView);}catch(Exception ignored){}overlayView=null;overlay=false;countdown=null;remaining=null;}
 @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
 @Override public void onDestroy(){h.removeCallbacks(tick);hideOverlay();super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
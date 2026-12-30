package ir.zyvora.vaghttamomeh;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 static final String PREF="vaght_prefs";
 android.content.SharedPreferences p;
 LinearLayout root, body, nav;
 TextView timer, title;
 boolean dark;
 int bg,panel,accent,fg,muted;
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 void palette(){dark=p.getBoolean("dark",false);bg=dark?0xff100b16:0xfff2f7ff;panel=dark?0xff211522:Color.WHITE;accent=dark?0xffe33d55:0xff2878e8;fg=dark?Color.WHITE:0xff172b4d;muted=dark?0xffc4a9c5:0xff7185a5;}
 GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 TextView text(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
 @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences(PREF,0);if(!p.contains("daily"))p.edit().putLong("daily",10800000).apply();if(!p.contains("limit:com.instagram.android"))p.edit().putLong("limit:com.instagram.android",3600000).apply();startService(new Intent(this,UsageMonitorService.class));showHome();if(!p.getBoolean("setup_seen",false)){p.edit().putBoolean("setup_seen",true).apply();new Handler().postDelayed(this::permissions,450);}}
 void shell(String page){palette();root=col();root.setBackgroundColor(bg);root.setPadding(dp(20),dp(22),dp(20),dp(14));setContentView(root);root.addView(text("ZYVORA  /  WELLBEING",11,muted));title=text(page,29,fg);LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-1,-2);a.topMargin=dp(12);root.addView(title,a);body=col();LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(-1,0,1);b.topMargin=dp(18);root.addView(body,b);nav=row();nav.setBackground(shape(panel,18));pad(nav,8);root.addView(nav,new LinearLayout.LayoutParams(-1,dp(58)));navButton("خانه",()->showHome());navButton("برنامه‌ها",()->showApps());navButton("تنظیمات",()->showSettings());}
 void navButton(String s,Runnable r){TextView t=text(s,13,accent);t.setGravity(Gravity.CENTER);nav.addView(t,new LinearLayout.LayoutParams(0,-1,1));t.setOnClickListener(v->r.run());}
 void card(String heading,String detail,Runnable click){LinearLayout c=col();c.setBackground(shape(panel,20));pad(c,17);TextView h=text(heading,16,fg);c.addView(h);TextView d=text(detail,12,muted);LinearLayout.LayoutParams x=new LinearLayout.LayoutParams(-1,-2);x.topMargin=dp(7);c.addView(d,x);if(click!=null)c.setOnClickListener(v->click.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);body.addView(c,lp);}
 void showHome(){shell("وقت تمومه");long daily=p.getLong("daily",10800000);card("سهمیه روزانه",fmt(daily)+" ساعت مجاز",()->editLimit("daily","سهمیه روزانه",180));long until=p.getLong("break_until",0);long left=Math.max(0,until-System.currentTimeMillis());card("استراحت موقت",left>0?("زمان باقی‌مانده: "+fmt(left)):"استراحت ۱۰ دقیقه‌ای",()->startBreak());card("وضعیت امروز",p.getBoolean("limit_reached",false)?"سهمیه تمام شده؛ صفحه محدودیت فعال است.":"پایش زمان استفاده فعال است.",null);card("مجوزهای دسترسی","وضعیت دسترسی و راه‌اندازی اولیه",()->permissions());}
 void showApps(){shell("برنامه‌ها");ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);body.addView(sc);Intent q=new Intent(Intent.ACTION_MAIN,null);q.addCategory(Intent.CATEGORY_LAUNCHER);List<android.content.pm.ResolveInfo> apps=getPackageManager().queryIntentActivities(q,0);Collections.sort(apps,(a,b)->String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))));for(android.content.pm.ResolveInfo a:apps){String pkg=a.activityInfo.packageName;if(pkg.equals(getPackageName()))continue;String name=String.valueOf(a.loadLabel(getPackageManager()));long lim=p.getLong("limit:"+pkg,0);LinearLayout c=col();c.setBackground(shape(panel,16));pad(c,14);TextView h=text(name,15,fg);c.addView(h);c.addView(text(lim==0?"بدون محدودیت":"محدودیت: "+fmt(lim),12,muted));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);list.addView(c,lp);c.setOnClickListener(v->editLimit(pkg,"محدودیت "+name,60));}}
 void showSettings(){shell("تنظیمات");card("ظاهر برنامه",dark?"حالت فعلی: تیره — قرمز، مشکی و بنفش":"حالت فعلی: روشن — آبی و سفید",()->{p.edit().putBoolean("dark",!dark).apply();showSettings();});card("مجوزها","دسترسی آمار استفاده و نمایش روی برنامه‌ها",()->permissions());card("ریست روزانه","سهمیه هر روز ساعت ۰۰:۰۰ بازنشانی می‌شود.",null);}
 String fmt(long ms){long s=ms/1000;return String.format(Locale.US,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60);}
 void editLimit(String key,String label,long def){EditText e=new EditText(this);e.setSingleLine();e.setInputType(2);e.setHint("دقیقه");String pref=key.equals("daily")?"daily":"limit:"+key;e.setText(String.valueOf(p.getLong(pref,def*60000)/60000));new AlertDialog.Builder(this).setTitle(label).setView(e).setNegativeButton("لغو",null).setPositiveButton("ذخیره",(d,w)->{try{long n=Long.parseLong(e.getText().toString());p.edit().putLong(pref,Math.max(0,n)*60000).apply();if(key.equals("daily"))p.edit().putBoolean("limit_reached",false).apply();showApps();}catch(Exception ignored){}}).show();}
 void startBreak(){long until=System.currentTimeMillis()+600000;p.edit().putLong("break_until",until).apply();new AlertDialog.Builder(this).setTitle("استراحت ۱۰ دقیقه‌ای").setMessage("محدودیت‌ها برای ۱۰ دقیقه متوقف می‌شوند. پس از پایان، صفحه محدودیت دوباره فعال می‌شود.").setPositiveButton("شروع",null).show();startService(new Intent(this,UsageMonitorService.class));showHome();}
 void permissions(){String[] items={"دسترسی آمار استفاده برنامه‌ها","اجازه نمایش روی برنامه‌های دیگر"};new AlertDialog.Builder(this).setTitle("راه‌اندازی و مجوزها").setMessage("برای عملکرد صحیح، هر دو مجوز را فعال کن و به برنامه برگرد.").setItems(items,(d,w)->{if(w==0)startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));else if(Build.VERSION.SDK_INT>=23)startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}).setPositiveButton("بعداً",null).show();}
 @Override protected void onResume(){super.onResume();if(p!=null&&root!=null){if(title!=null&&title.getText().toString().equals("وقت تمومه"))showHome();}}
}
package ir.zyvora.vaghttamomeh;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.app.usage.UsageStatsManager;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String PREF="vaght_prefs";
    android.content.SharedPreferences p;
    LinearLayout root, list;
    TextView total, status;
    int bg=Color.rgb(12,16,30), panel=Color.rgb(24,31,51), accent=Color.rgb(125,105,255);
    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
    @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences(PREF,0); if(!p.contains("daily"))p.edit().putLong("daily",10800000).apply(); if(!p.contains("limit:"+getPackageName()))p.edit().putLong("limit:com.instagram.android",3600000).apply(); build(); startService(new Intent(this,UsageMonitorService.class));}
    void build(){
        root=column();root.setBackgroundColor(bg);ScrollView sc=new ScrollView(this);sc.addView(root);setContentView(sc);pad(root,20);
        TextView brand=txt("ZYVORA  /  WELLBEING",11,0xff929bb7);root.addView(brand);
        TextView title=txt("وقت تمومه",32,Color.WHITE);title.setPadding(0,dp(8),0,dp(2));root.addView(title);
        TextView sub=txt("مدیریت هوشمند زمان استفاده از گوشی",13,0xff9da8c4);root.addView(sub);
        LinearLayout hero=column();hero.setBackground(shape(panel,24));pad(hero,20);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(22);root.addView(hero,hp);
        hero.addView(txt("زمان مجاز امروز",13,0xffaeb8d2));
        total=txt("۳:۰۰:۰۰",38,Color.WHITE);total.setPadding(0,dp(8),0,dp(4));hero.addView(total);
        status=txt("سهمیه از اولین بازکردن قفل شروع می‌شود",12,0xff9da8c4);hero.addView(status);
        Button daily=button("تنظیم سهمیه روزانه");hero.addView(daily);daily.setOnClickListener(v->editLimit("daily","سهمیه روزانه",10800000));
        LinearLayout actions=row();actions.setPadding(0,dp(14),0,0);hero.addView(actions);
        Button breakBtn=button("⏱  استراحت ۱۰ دقیقه‌ای");actions.addView(breakBtn,new LinearLayout.LayoutParams(0,dp(52),1));breakBtn.setOnClickListener(v->startBreak());
        Button reset=button("مجوزها");LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(100),dp(52));rp.leftMargin=dp(8);actions.addView(reset,rp);reset.setOnClickListener(v->permissions());
        TextView heading=txt("محدودیت برنامه‌ها",19,Color.WHITE);heading.setPadding(0,dp(26),0,dp(12));root.addView(heading);
        TextView note=txt("برای هر برنامه سهمیه جدا تعیین کن. با پایان زمان فقط هشدار می‌بینی.",12,0xff9da8c4);root.addView(note);
        list=column();root.addView(list);loadApps();
        TextView foot=txt("ریست خودکار هر شب ساعت ۰۰:۰۰  •  استفاده پس از هشدار آزاد است",11,0xff8994b0);foot.setPadding(0,dp(22),0,dp(30));root.addView(foot);
    }
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(12);b.setAllCaps(false);b.setBackground(shape(accent,15));return b;}
    void loadApps(){
        list.removeAllViews();Intent q=new Intent(Intent.ACTION_MAIN,null);q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<android.content.pm.ResolveInfo> apps=getPackageManager().queryIntentActivities(q,0);
        Collections.sort(apps,(a,b)->String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))));
        for(android.content.pm.ResolveInfo a:apps){String pkg=a.activityInfo.packageName;if(pkg.equals(getPackageName()))continue;String name=String.valueOf(a.loadLabel(getPackageManager()));
            LinearLayout item=row();item.setBackground(shape(panel,16));pad(item,12);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(62));lp.topMargin=dp(8);list.addView(item,lp);
            ImageView icon=new ImageView(this);try{icon.setImageDrawable(a.loadIcon(getPackageManager()));}catch(Exception ignored){}item.addView(icon,new LinearLayout.LayoutParams(dp(34),dp(34)));
            LinearLayout texts=column();LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.leftMargin=dp(12);item.addView(texts,tp);texts.addView(txt(name,14,Color.WHITE));long limit=p.getLong("limit:"+pkg,0);texts.addView(txt(limit==0?"بدون محدودیت":fmt(limit)+" در روز",10,0xffaab4cf));
            TextView edit=txt(limit==0?"＋":"ویرایش",12,0xffb7aaff);item.addView(edit);item.setOnClickListener(v->editLimit(pkg,"سهمیه "+name,3600000));
        }
    }
    String fmt(long ms){long s=ms/1000;return String.format(Locale.US,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60);}
    void editLimit(String key,String label,long def){EditText e=new EditText(this);e.setSingleLine();e.setInputType(2);e.setHint("دقیقه");e.setText(String.valueOf(p.getLong(key.equals("daily")?"daily":"limit:"+key,def)/60000));new AlertDialog.Builder(this).setTitle(label).setMessage("مدت مجاز را به دقیقه وارد کن. عدد صفر یعنی بدون محدودیت.").setView(e).setNegativeButton("انصراف",null).setPositiveButton("ذخیره",(d,w)->{try{long n=Long.parseLong(e.getText().toString());p.edit().putLong(key.equals("daily")?"daily":"limit:"+key,Math.max(0,n)*60000).apply();if(key.equals("daily"))total.setText(fmt(Math.max(0,n)*60000));else loadApps();}catch(Exception ignored){}}).show();}
    void startBreak(){long until=System.currentTimeMillis()+600000;p.edit().putLong("break_until",until).putBoolean("warn_daily",false).putBoolean("warn_app",false).apply();new AlertDialog.Builder(this).setTitle("استراحت فعال شد").setMessage("تا ۱۰ دقیقه تمام محدودیت‌ها موقتاً برداشته شدند. پس از آن محدودیت‌ها خودکار برمی‌گردند.").setPositiveButton("باشه",null).show();}
    void permissions(){String[] items={"دسترسی آمار استفاده برنامه‌ها","نمایش هشدار روی برنامه‌های دیگر"};new AlertDialog.Builder(this).setTitle("مجوزهای لازم").setItems(items,(d,w)->{if(w==0)startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));else if(Build.VERSION.SDK_INT>=23)startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}).show();}
    @Override protected void onResume(){super.onResume();if(total!=null)total.setText(fmt(p.getLong("daily",10800000)));}
}

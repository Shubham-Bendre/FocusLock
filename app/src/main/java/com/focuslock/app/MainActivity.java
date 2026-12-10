package com.focuslock.app;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.VpnService;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import com.focuslock.app.core.ScheduleStore;
import com.focuslock.app.vpn.FocusVpnService;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class MainActivity extends Activity {
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private TextView statusTitle, statusSubtitle, accessibilityStatus, startValue, endValue, usageSummary, usagePermissionStatus;


    private LinearLayout usageRows;
    private CheckBox[] choices;
    private int startHour=22, startMinute=0, endHour=7, endMinute=0;

    private final String[] names={"Instagram","Facebook","Snapchat","TikTok","X / Twitter","Reddit","YouTube"};
    private final String[] packages={
        "com.instagram.android","com.facebook.katana","com.snapchat.android",
        "com.zhiliaoapp.musically","com.twitter.android","com.reddit.frontpage","com.google.android.youtube"
    };
    private final String[][] domains={
        {"instagram.com","cdninstagram.com"},{"facebook.com","fbcdn.net","messenger.com"},
        {"snapchat.com","sc-cdn.net"},{"tiktok.com","tiktokcdn.com"},
        {"x.com","twitter.com","twimg.com"},{"reddit.com","redd.it","redditstatic.com"},
        {"youtube.com","googlevideo.com","ytimg.com"}
    };
    private final int[] platformColors={0xffd9467c,0xff3978d5,0xff8b5cf6,0xff111827,0xff374151,0xffff7043,0xffe53935};

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);

        // Initialize the Firebase SDK using app configuration from google-services.json.
        FirebaseApp firebaseApp = FirebaseApp.initializeApp(this);
        if (firebaseApp != null) {
            firebaseAuth = FirebaseAuth.getInstance();
            firestore = FirebaseFirestore.getInstance();
            Toast.makeText(this, "Firebase SDK initialized", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this,
                    "Firebase initialization failed. Check app/google-services.json and Gradle sync.",
                    Toast.LENGTH_LONG).show();
        }

        buildUi();
        loadSettings();
    }
    @Override protected void onResume() {
        super.onResume();
        if(accessibilityStatus!=null) {
            boolean enabled=isAccessibilityEnabled();
            accessibilityStatus.setText(enabled ? "ENABLED  ·  App blocking ready" : "ACTION REQUIRED  ·  Enable accessibility");
            accessibilityStatus.setTextColor(enabled ? 0xff65745F : 0xff9B7445);
            refreshStatus();
        }
    }

    private void buildUi() {
        getWindow().setStatusBarColor(Color.rgb(13,20,36));
        getWindow().setNavigationBarColor(Color.rgb(13,20,36));
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xffF3F0E8);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22),dp(18),dp(22),dp(34));
        scroll.addView(page);
        setContentView(scroll);

        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo=new TextView(this);
        logo.setText("◒");
        logo.setTextColor(0xff75836D);
        logo.setTextSize(31);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(logo, new LinearLayout.LayoutParams(dp(42),dp(48)));
        LinearLayout brand=new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView name=label("FOCUSLOCK",18,0xff252820,true);
        TextView tagline=label("MAKE SPACE FOR REST",9,0xff77796F,true);
        brand.addView(name); brand.addView(tagline);
        top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView version=label("PERSONAL FOCUS",9,0xff75836D,true);
        version.setPadding(dp(10),dp(7),dp(10),dp(7));
        version.setBackground(bg(0xffE7E4DA,14,0xff39365e,1));
        top.addView(version);
        page.addView(top);
        space(page,24);

        TextView eyebrow=label("YOUR DIGITAL WELLNESS",10,0xff75836D,true);
        page.addView(eyebrow);
        TextView headline=label("Own your\n evenings.",34,0xff252820,true);
        headline.setLineSpacing(0,1.0f);
        page.addView(headline);
        TextView intro=label("A calmer night starts with fewer distractions.",14,0xff74766D,false);
        intro.setPadding(0,dp(7),0,0);
        page.addView(intro);
        space(page,22);

        LinearLayout statusCard=card(page,0xffE9E5DA,20);
        LinearLayout statusRow=new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView dot=label("●",15,0xff65745F,true);
        statusRow.addView(dot,new LinearLayout.LayoutParams(dp(25),-2));
        LinearLayout statusText=new LinearLayout(this);
        statusText.setOrientation(LinearLayout.VERTICAL);
        statusTitle=label("Focus protection is off",16,0xff252820,true);
        statusSubtitle=label("Set your window and turn on protection.",12,0xff74766D,false);
        statusText.addView(statusTitle); statusText.addView(statusSubtitle);
        statusRow.addView(statusText,new LinearLayout.LayoutParams(0,-2,1));
        statusCard.addView(statusRow);
        space(page,18);

        sectionHeader(page,"01","Your lockout window","Choose when you want fewer distractions.");
        LinearLayout timeRow=new LinearLayout(this);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout startCard=card(timeRow,0xffE9E5DA,18);
        LinearLayout endCard=card(timeRow,0xffE9E5DA,18);
        LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,-2,1);
        half.rightMargin=dp(7); timeRow.addView(startCard,half);
        LinearLayout.LayoutParams half2=new LinearLayout.LayoutParams(0,-2,1);
        half2.leftMargin=dp(7); timeRow.addView(endCard,half2);
        addTimeCard(startCard,"STARTS","10:00 PM",true);
        addTimeCard(endCard,"ENDS","7:00 AM",false);
        page.addView(timeRow);
        space(page,20);

        sectionHeader(page,"02","Choose your distractions","Selected apps and their supported domains will be restricted.");
        LinearLayout appCard=card(page,0xffE9E5DA,18);
        choices=new CheckBox[names.length];
        for(int i=0;i<names.length;i++) {
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView marker=label("●",13,platformColors[i],true);
            row.addView(marker,new LinearLayout.LayoutParams(dp(28),-2));
            CheckBox cb=new CheckBox(this);
            cb.setText(names[i]);
            cb.setTextColor(0xff34372F);
            cb.setTextSize(14);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(0xff75836D));
            cb.setPadding(0,dp(5),0,dp(5));
            cb.setChecked(true);
            choices[i]=cb;
            row.addView(cb,new LinearLayout.LayoutParams(0,-2,1));
            appCard.addView(row);
            if(i<names.length-1) {
                View line=new View(this); line.setBackgroundColor(0xffD5D0C4);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1)); lp.leftMargin=dp(28);
                appCard.addView(line,lp);
            }
        }
        page.addView(appCard);
        space(page,20);

        sectionHeader(page,"03","Your weekly screen time","See how much time you spend in your selected social apps.");
        LinearLayout usageCard=card(page,0xffE9E5DA,18);
        usageSummary=label("Your last 7 days",12,0xff74766D,false);
        usageCard.addView(usageSummary);
        usagePermissionStatus=label("Usage access permission is needed to read app screen time.",12,0xff9B7445,false);
        usagePermissionStatus.setPadding(0,dp(7),0,dp(10));
        usageCard.addView(usagePermissionStatus);
        Button usageAccess=actionButton("Enable usage access",false);
        usageCard.addView(usageAccess);
        usageAccess.setOnClickListener(v->{
            try { startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
            catch(Exception e){ Toast.makeText(this,"Open Settings > Special app access > Usage access",Toast.LENGTH_LONG).show(); }
        });
        Button refreshUsage=actionButton("Refresh weekly usage",false);
        LinearLayout.LayoutParams refreshLp=new LinearLayout.LayoutParams(-1,dp(48)); refreshLp.topMargin=dp(8);
        usageCard.addView(refreshUsage,refreshLp);
        refreshUsage.setOnClickListener(v->refreshUsageStats());
        usageRows=new LinearLayout(this);
        usageRows.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowsLp=new LinearLayout.LayoutParams(-1,-2); rowsLp.topMargin=dp(12);
        usageCard.addView(usageRows,rowsLp);
        page.addView(usageCard);
        space(page,20);

        sectionHeader(page,"04","Protection permissions","Android requires your approval for both controls.");
        LinearLayout permissionCard=card(page,0xffE9E5DA,18);
        TextView permTitle=label("APP BLOCKING",10,0xff75836D,true);
        permissionCard.addView(permTitle);
        accessibilityStatus=label("Checking accessibility permission…",12,0xff9B7445,false);
        accessibilityStatus.setPadding(0,dp(5),0,dp(10));
        permissionCard.addView(accessibilityStatus);
        Button accessibility=actionButton("Enable app-blocking accessibility",false);
        permissionCard.addView(accessibility);
        accessibility.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        View divider=new View(this); divider.setBackgroundColor(0xffD5D0C4);
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-1,dp(1)); dlp.topMargin=dp(16); dlp.bottomMargin=dp(16);
        permissionCard.addView(divider,dlp);
        TextView vpnTitle=label("WEBSITE FILTERING",10,0xff75836D,true);
        permissionCard.addView(vpnTitle);
        TextView vpnInfo=label("Uses Android's local VPN permission to filter selected DNS domains.",12,0xff74766D,false);
        vpnInfo.setPadding(0,dp(5),0,dp(10)); permissionCard.addView(vpnInfo);
        Button vpn=actionButton("Enable website blocking",true);
        permissionCard.addView(vpn);
        vpn.setOnClickListener(v->{saveSettings();Intent prep=VpnService.prepare(this);if(prep!=null)startActivityForResult(prep,100);else startVpn();});
        page.addView(permissionCard);
        space(page,20);

        Button save=actionButton("Save my focus plan",true);
        page.addView(save);
        save.setOnClickListener(v->{saveSettings();Toast.makeText(this,"Your focus plan is saved",Toast.LENGTH_SHORT).show();});
        Button stop=actionButton("Stop website filtering",false);
        LinearLayout.LayoutParams stopLp=new LinearLayout.LayoutParams(-1,dp(52)); stopLp.topMargin=dp(9);
        page.addView(stop,stopLp);
        stop.setOnClickListener(v->{stopService(new Intent(this,FocusVpnService.class));refreshStatus();});
        Button logout=actionButton("Log out",false);
        LinearLayout.LayoutParams logoutLp=new LinearLayout.LayoutParams(-1,dp(52)); logoutLp.topMargin=dp(10);
        page.addView(logout,logoutLp);
        logout.setOnClickListener(v->{
            if(firebaseAuth!=null) firebaseAuth.signOut();
            Intent login=new Intent(this,com.focuslock.app.auth.AuthActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(login); finish();
        });
        TextView foot=label("FOCUSLOCK  ·  REST WELL, LIVE WELL",9,0xff858579,true);
        foot.setGravity(Gravity.CENTER); foot.setPadding(0,dp(25),0,0); page.addView(foot);
    }

    private void addTimeCard(LinearLayout target,String caption,String initial,boolean start) {
        TextView cap=label(caption,10,0xff77796F,true); target.addView(cap);
        TextView value=label(initial,22,0xff252820,true);
        value.setPadding(0,dp(7),0,dp(3)); target.addView(value);
        TextView hint=label("Tap to change  ↗",10,0xff75836D,false); target.addView(hint);
        if(start) startValue=value; else endValue=value;
        target.setOnClickListener(v->{
            int h=start?startHour:endHour, m=start?startMinute:endMinute;
            new TimePickerDialog(this,(view,hh,mm)->{
                if(start){startHour=hh;startMinute=mm;}else{endHour=hh;endMinute=mm;}
                updateTimes();
            },h,m,false).show();
        });
    }

    private void sectionHeader(LinearLayout parent,String number,String title,String subtitle) {
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.TOP);
        TextView n=label(number,11,0xff75836D,true);
        n.setPadding(0,dp(2),dp(12),0); row.addView(n);
        LinearLayout texts=new LinearLayout(this); texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(label(title,17,0xff292C25,true));
        TextView sub=label(subtitle,11,0xff77796F,false); sub.setPadding(0,dp(4),0,dp(11)); texts.addView(sub);
        row.addView(texts); parent.addView(row);
    }

    private LinearLayout card(LinearLayout parent,int color,int radius) {
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16),dp(15),dp(16),dp(15)); c.setBackground(bg(color,radius,0xffD5D0C4,1));
        return c;
    }
    private Button actionButton(String text,boolean primary) {
        Button b=new Button(this); b.setText(text); b.setAllCaps(false); b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(primary?0xffFFFFFF:0xff34372F);
        b.setBackground(bg(primary?0xff75836D:0xffE5E1D6,14,primary?0xff75836D:0xffB8B2A5,1));
        b.setMinHeight(dp(50)); b.setPadding(dp(12),0,dp(12),0);
        return b;
    }
    private TextView label(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private GradientDrawable bg(int color,int radius,int stroke,int sw) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(0);
        if(sw>0)d.setStroke(dp(sw),stroke); return d;
    }
    private void space(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}

    private void updateTimes() {
        if(startValue!=null) startValue.setText(String.format(Locale.getDefault(),"%02d:%02d %s",startHour%12==0?12:startHour%12,startMinute,startHour<12?"AM":"PM"));
        if(endValue!=null) endValue.setText(String.format(Locale.getDefault(),"%02d:%02d %s",endHour%12==0?12:endHour%12,endMinute,endHour<12?"AM":"PM"));
    }
    private void loadSettings() {
        android.content.SharedPreferences p=getSharedPreferences("focuslock",0);
        startHour=p.getInt("sh",22);startMinute=p.getInt("sm",0);endHour=p.getInt("eh",7);endMinute=p.getInt("em",0);
        String saved=p.getString("selectedPackages",null);
        if(saved!=null){String[] a=saved.split(",");for(int i=0;i<choices.length;i++){boolean on=false;for(String x:a)if(packages[i].equals(x))on=true;choices[i].setChecked(on);}}
        updateTimes();refreshStatus();
    }
    private void saveSettings() {
        ScheduleStore.save(this,startHour,startMinute,endHour,endMinute);
        StringBuilder ds=new StringBuilder(),ps=new StringBuilder();
        for(int i=0;i<choices.length;i++)if(choices[i].isChecked()){
            ps.append(packages[i]).append(",");
            for(String d:domains[i])ds.append(d).append(",");
        }
        getSharedPreferences("focuslock",0).edit().putString("domains",ds.toString()).putString("selectedPackages",ps.toString()).apply();
    }
    private boolean isAccessibilityEnabled() {
        String enabled=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled!=null&&enabled.toLowerCase(Locale.ROOT).contains(getPackageName().toLowerCase(Locale.ROOT));
    }
    private boolean hasUsageAccess() {
        try {
            UsageStatsManager manager=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,now-7L*24*60*60*1000,now);
            // An empty list can also mean no usage has been recorded; verify AppOps explicitly.
            int mode=((android.app.AppOpsManager)getSystemService(APP_OPS_SERVICE))
                    .checkOpNoThrow("android:get_usage_stats",android.os.Process.myUid(),getPackageName());
            return mode==android.app.AppOpsManager.MODE_ALLOWED;
        } catch(Exception e) { return false; }
    }

    private void refreshUsageStats() {
        if(usageRows==null || usageSummary==null)return;
        usageRows.removeAllViews();
        if(!hasUsageAccess()) {
            usagePermissionStatus.setText("Permission needed · Enable Usage access in Android Settings.");
            usagePermissionStatus.setTextColor(0xff9B7445);
            usageSummary.setText("Weekly app usage is not available yet");
            return;
        }
        usagePermissionStatus.setText("USAGE ACCESS ENABLED  ·  Last 7 days");
        usagePermissionStatus.setTextColor(0xff65745F);
        long end=System.currentTimeMillis();
        long begin=end-7L*24L*60L*60L*1000L;
        UsageStatsManager manager=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
        Map<String,UsageStats> stats=manager.queryAndAggregateUsageStats(begin,end);
        ArrayList<long[]> values=new ArrayList<>();
        long total=0,max=0;
        for(int i=0;i<packages.length;i++) {
            UsageStats u=stats==null?null:stats.get(packages[i]);
            long ms=u==null?0:u.getTotalTimeInForeground();
            values.add(new long[]{i,ms});
            total+=ms;
            if(ms>max)max=ms;
        }
        final long maxUsage=Math.max(max,1);
        usageSummary.setText("TOTAL IN SELECTED APPS  ·  "+formatDuration(total));
        for(long[] entry:values) {
            int index=(int)entry[0];
            long millis=entry[1];
            LinearLayout row=new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0,dp(8),0,dp(8));
            LinearLayout top=new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView app=label(names[index],13,0xff34372F,true);
            top.addView(app,new LinearLayout.LayoutParams(0,-2,1));
            TextView time=label(formatDuration(millis),12,0xff65745F,true);
            top.addView(time);
            row.addView(top);
            ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            bar.setMax(1000);
            bar.setProgress((int)Math.min(1000,(millis*1000L)/maxUsage));
            if(android.os.Build.VERSION.SDK_INT>=21) {
                bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff75836D));
                bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffD8D3C7));
            }
            LinearLayout.LayoutParams barLp=new LinearLayout.LayoutParams(-1,dp(5));barLp.topMargin=dp(7);
            row.addView(bar,barLp);
            usageRows.addView(row);
        }
        if(total==0) {
            TextView empty=label("No usage recorded for these selected apps in the last 7 days.",12,0xff74766D,false);
            empty.setPadding(0,dp(12),0,dp(4));usageRows.addView(empty);
        }
    }

    private String formatDuration(long millis) {
        long minutes=millis/(60L*1000L);
        long hours=minutes/60L;
        long rem=minutes%60L;
        if(hours>0)return hours+"h "+rem+"m";
        return rem+"m";
    }

    private void startVpn(){startForegroundService(new Intent(this,FocusVpnService.class));Toast.makeText(this,"Website filtering started",Toast.LENGTH_SHORT).show();refreshStatus();}
    private void refreshStatus() {
        if(statusTitle==null)return;
        boolean active=ScheduleStore.isWithinWindow(this);
        statusTitle.setText(active?"Your lockout window is active":"Your focus plan is ready");
        statusSubtitle.setText(active?"Selected distractions should be restricted now.":"Protection follows your saved daily schedule.");
    }
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==100&&c==RESULT_OK)startVpn();}
}

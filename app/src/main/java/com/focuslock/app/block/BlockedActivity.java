package com.focuslock.app.block;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.focuslock.app.core.ScheduleStore;
import com.focuslock.app.core.ParentalPolicyStore;
import com.focuslock.app.core.StudyModeStore;

public class BlockedActivity extends Activity {
    private TextView message;
    private final android.os.Handler handler=new android.os.Handler();
    private String blockedPackage="";
    private final Runnable refresh=new Runnable(){@Override public void run(){
        boolean parental= !blockedPackage.isEmpty() && ParentalPolicyStore.isRestricted(BlockedActivity.this,blockedPackage);
        boolean study=StudyModeStore.isStudyBlocked(BlockedActivity.this,blockedPackage);
        boolean personal=ScheduleStore.isWithinWindow(BlockedActivity.this);
        if(!parental && !study && !personal){finish();return;}
        message.setText(study ? "Study Mode is active. Social apps stay paused until your study timer finishes." : (parental ? "Your parent has set a limit for this app. You can return when the allowance is available or your parent updates the policy." : "Your focus window is active. Take a breath, put your phone down, and come back when your window ends."));
        handler.postDelayed(this,15000);
    }};
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        blockedPackage=getIntent().getStringExtra("blocked_package");
        if(blockedPackage==null) blockedPackage="";
        getWindow().setStatusBarColor(0xffF3F0E8);getWindow().setNavigationBarColor(0xffF3F0E8);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);
        root.setPadding(dp(30),dp(30),dp(30),dp(30));root.setBackgroundColor(0xffF3F0E8);
        TextView brand=new TextView(this);brand.setText("◒  F O C U S L O C K");brand.setTextColor(0xff75836D);brand.setTextSize(12);brand.setTypeface(Typeface.DEFAULT_BOLD);brand.setGravity(Gravity.CENTER);root.addView(brand);
        TextView moon=new TextView(this);moon.setText("☾");moon.setTextColor(0xff75836D);moon.setTextSize(72);moon.setGravity(Gravity.CENTER);moon.setPadding(0,dp(38),0,dp(20));root.addView(moon);
        TextView title=new TextView(this);title.setText("Time to\nrecharge.");title.setTextColor(0xff252820);title.setTextSize(36);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setGravity(Gravity.CENTER);root.addView(title);
        message=new TextView(this);message.setTextColor(0xff66695F);message.setTextSize(15);message.setGravity(Gravity.CENTER);message.setLineSpacing(dp(5),1f);message.setPadding(0,dp(20),0,dp(30));root.addView(message);
        TextView badge=new TextView(this);badge.setText("  ✦  FOCUS WINDOW ACTIVE  ");badge.setTextColor(0xff65745F);badge.setTextSize(10);badge.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable badgeBg=new GradientDrawable();badgeBg.setColor(0xffE5E1D6);badgeBg.setCornerRadius(0);badge.setBackground(badgeBg);badge.setPadding(dp(13),dp(10),dp(13),dp(10));root.addView(badge);
        Button home=new Button(this);home.setText("Back to home screen");home.setAllCaps(false);home.setTextColor(0xffFFFFFF);home.setTypeface(Typeface.DEFAULT,Typeface.BOLD);home.setBackground(buttBg());home.setPadding(dp(18),0,dp(18),0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(54));lp.topMargin=dp(34);root.addView(home,lp);
        home.setOnClickListener(v->goHome());
        setContentView(root);handler.post(refresh);
    }
    private GradientDrawable buttBg(){GradientDrawable d=new GradientDrawable();d.setColor(0xff75836D);d.setCornerRadius(0);return d;}
    private void goHome(){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_HOME);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);finish();}
    @Override protected void onDestroy(){handler.removeCallbacks(refresh);super.onDestroy();}
    @Override public void onBackPressed(){goHome();}
}

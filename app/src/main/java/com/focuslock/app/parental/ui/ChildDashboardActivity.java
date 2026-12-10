package com.focuslock.app.parental.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import com.focuslock.app.auth.AuthActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.focuslock.app.core.ParentalPolicyStore;
import com.focuslock.app.core.InstalledAppCatalog;
import com.focuslock.app.core.StudyModeStore;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.List;
import android.provider.Settings;
import android.net.Uri;
import android.app.AppOpsManager;
import android.os.Process;

import java.util.HashMap;
import java.util.Map;
import java.util.Collections;
import java.util.Calendar;

public class ChildDashboardActivity extends Activity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private TextView status, details, usageSummaryRef, studyTimer;
    private final android.os.Handler studyHandler = new android.os.Handler();
    private String uninstallPackagePending = "";
    private boolean uninstallPromptOpen = false;
    private LinearLayout analyticsContainer;
    private EditText codeInput;
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { goToLogin(); return; }
        getWindow().setStatusBarColor(0xffF3F0E8); getWindow().setNavigationBarColor(0xffF3F0E8);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(24),dp(30),dp(24),dp(24)); page.setBackgroundColor(0xffF3F0E8);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.addView(page); setContentView(scroll);
        page.addView(label("◒  FOCUSLOCK",19,0xff75836D,true)); spacer(page,dp(32)); page.addView(label("Your focus space",29,0xff252820,true));
        TextView intro=label("Connect your account to your parent.",14,0xff74766D,false); intro.setPadding(0,dp(8),0,dp(22)); page.addView(intro);
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(18),dp(18),dp(18),dp(18)); card.setBackground(round(0xffE9E5DA,18)); page.addView(card);
        card.addView(label("PARENT CONNECTION",11,0xff75836D,true)); status=label("Waiting for parent connection",18,0xff252820,true); status.setPadding(0,dp(12),0,dp(6)); card.addView(status);
        details=label("Ask your parent for an eight-character pairing code. It expires after 15 minutes.",13,0xff74766D,false); card.addView(details);
        codeInput=new EditText(this); codeInput.setSingleLine(true); codeInput.setHint("Enter pairing code"); codeInput.setTextColor(0xff252820); codeInput.setHintTextColor(0xff77796F); codeInput.setLetterSpacing(0.18f); codeInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS); codeInput.setPadding(dp(14),0,dp(14),0); codeInput.setBackground(round(0xffF8F6F0,0)); LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(52)); ep.topMargin=dp(18); card.addView(codeInput,ep);
        Button link=button("Link to parent"); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50)); lp.topMargin=dp(12); card.addView(link,lp); link.setOnClickListener(v -> claimCode());
        Button refresh=button("Refresh connection"); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(46)); rp.topMargin=dp(12); page.addView(refresh,rp); refresh.setOnClickListener(v -> loadParent());
        View fill=new View(this); page.addView(fill,new LinearLayout.LayoutParams(1,0,1)); Button logout=button("Log out"); page.addView(logout); logout.setOnClickListener(v -> {FirebaseAuth.getInstance().signOut();goToLogin();});
        Button usageAccess=button("1. Enable Usage Access"); LinearLayout.LayoutParams uap=new LinearLayout.LayoutParams(-1,dp(46)); uap.topMargin=dp(10); page.addView(usageAccess,uap); usageAccess.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        Button accessibility=button("2. Enable FocusLock blocking"); LinearLayout.LayoutParams acp=new LinearLayout.LayoutParams(-1,dp(46)); acp.topMargin=dp(8); page.addView(accessibility,acp); accessibility.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button sync=button("Sync parent policy now"); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(46)); sp.topMargin=dp(8); page.addView(sync,sp); sync.setOnClickListener(v->{syncPolicy(); refreshUsage(usageSummaryRef);});
        usageSummaryRef=label("Preparing your usage analytics…",14,0xff34372F,false); usageSummaryRef.setPadding(dp(14),dp(16),dp(14),dp(16)); usageSummaryRef.setBackground(round(0xffE9E5DA,16)); LinearLayout.LayoutParams us=new LinearLayout.LayoutParams(-1,-2); us.topMargin=dp(14); page.addView(usageSummaryRef,us);
        LinearLayout studyCard=new LinearLayout(this); studyCard.setOrientation(LinearLayout.VERTICAL); studyCard.setPadding(dp(16),dp(16),dp(16),dp(16)); studyCard.setBackground(round(0xffE5E1D6,18)); LinearLayout.LayoutParams scp=new LinearLayout.LayoutParams(-1,-2); scp.topMargin=dp(14); page.addView(studyCard,scp);
        studyCard.addView(label("STUDY MODE",11,0xff75836D,true));
        studyTimer=label("No active study session",22,0xff252820,true); studyTimer.setPadding(0,dp(8),0,dp(6)); studyCard.addView(studyTimer);
        studyCard.addView(label("Start a focus session. Selected social apps will be blocked until the timer ends.",13,0xff66695F,false));
        Button startStudy=button("Start study session"); LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,dp(48)); stp.topMargin=dp(12); studyCard.addView(startStudy,stp); startStudy.setOnClickListener(v->showStudyDurations());
        Button cancelStudy=button("End study session"); LinearLayout.LayoutParams csp=new LinearLayout.LayoutParams(-1,dp(44)); csp.topMargin=dp(7); studyCard.addView(cancelStudy,csp); cancelStudy.setOnClickListener(v->{StudyModeStore.cancel(this); updateStudyTimer(); Toast.makeText(this,"Study session ended",Toast.LENGTH_SHORT).show();});
        analyticsContainer=new LinearLayout(this); analyticsContainer.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2); ap.topMargin=dp(12); page.addView(analyticsContainer,ap);
        loadName(); loadParent(); syncPolicy(); refreshUsage(usageSummaryRef); checkUninstallRequest(); updateStudyTimer();
    }

    @Override protected void onResume() { super.onResume(); uninstallPromptOpen=false; if (usageSummaryRef != null) { syncPolicy(); refreshUsage(usageSummaryRef); checkUninstallRequest(); updateStudyTimer(); } }

    private void showStudyDurations() {
        String[] options={"25 minutes","50 minutes","1 hour","2 hours","Custom"};
        long[] values={25L*60000,50L*60000,60L*60000,120L*60000,0L};
        new android.app.AlertDialog.Builder(this).setTitle("Start Study Mode").setItems(options,(d,which)->{
            long duration=values[which];
            if(which==4){ EditText input=new EditText(this); input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); input.setHint("Minutes (1–240)"); new android.app.AlertDialog.Builder(this).setTitle("Custom study duration").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Start",(x,w)->{try{long mins=Long.parseLong(input.getText().toString()); if(mins<1||mins>240)throw new Exception(); beginStudy(mins*60000L);}catch(Exception ex){Toast.makeText(this,"Enter 1 to 240 minutes",Toast.LENGTH_SHORT).show();}}).show(); }
            else beginStudy(duration);
        }).show();
    }
    private void beginStudy(long duration){StudyModeStore.start(this,duration); updateStudyTimer(); Toast.makeText(this,"Study Mode started. Social apps are restricted.",Toast.LENGTH_LONG).show();}
    private final Runnable studyTick= new Runnable(){@Override public void run(){ if(studyTimer==null)return; long completed=StudyModeStore.takeCompletedSession(ChildDashboardActivity.this); if(completed>0)recordStudySession(completed); updateStudyTimer(); }};
    private void updateStudyTimer(){ if(studyTimer==null)return; if(StudyModeStore.isActive(this)){long ms=StudyModeStore.remaining(this); long sec=ms/1000; studyTimer.setText(String.format(java.util.Locale.getDefault(),"%02d:%02d:%02d remaining",sec/3600,(sec/60)%60,sec%60));} else studyTimer.setText("No active study session"); studyHandler.removeCallbacks(studyTick); studyHandler.postDelayed(studyTick,1000); }
    private void recordStudySession(long duration){String uid=FirebaseAuth.getInstance().getCurrentUser().getUid(); String weekKey=new java.text.SimpleDateFormat("YYYY-ww",java.util.Locale.US).format(java.util.Calendar.getInstance().getTime()); DocumentReference ref=db.collection("studyReports").document(uid); db.runTransaction(tx->{com.google.firebase.firestore.DocumentSnapshot snap=tx.get(ref); long current=weekKey.equals(snap.getString("weekKey"))&&snap.getLong("completedSessionMillis")!=null?snap.getLong("completedSessionMillis"):0L; Map<String,Object> report=new HashMap<>();report.put("childUid",uid);report.put("weekKey",weekKey);report.put("completedSessionMillis",current+duration);report.put("lastSessionAt",Timestamp.now());tx.set(ref,report);return null;}).addOnFailureListener(e->Toast.makeText(this,"Study session saved locally; report sync failed",Toast.LENGTH_LONG).show()); Toast.makeText(this,"Study session completed! Added to this week's report.",Toast.LENGTH_LONG).show();}

    private void checkUninstallRequest(){if(uninstallPromptOpen)return; String uid=FirebaseAuth.getInstance().getCurrentUser().getUid(); android.content.SharedPreferences prefs=getSharedPreferences("focuslock_uninstall",0); String pending=prefs.getString("pendingPackage",""); if(!pending.isEmpty()){ boolean installed=true; try{getPackageManager().getApplicationInfo(pending,0);}catch(Exception e){installed=false;} if(!installed){db.collection("childAppUninstallRequests").document(uid).update("status","completed","completedAt",Timestamp.now()); Toast.makeText(this,"App successfully uninstalled",Toast.LENGTH_LONG).show();}else{db.collection("childAppUninstallRequests").document(uid).update("status","not_uninstalled","checkedAt",Timestamp.now());} prefs.edit().remove("pendingPackage").apply(); }
        db.collection("childAppUninstallRequests").document(uid).get().addOnSuccessListener(doc->{if(!doc.exists()||!"pending".equals(doc.getString("status")))return; String pkg=doc.getString("packageName"); String name=doc.getString("appName"); if(pkg==null||pkg.equals(getPackageName())){doc.getReference().update("status","rejected");return;} try{getPackageManager().getApplicationInfo(pkg,0); prefs.edit().putString("pendingPackage",pkg).apply(); uninstallPromptOpen=true; doc.getReference().update("status","awaiting_confirmation"); Intent intent=new Intent(Intent.ACTION_DELETE, Uri.parse("package:"+pkg)); startActivity(intent); Toast.makeText(this,"Review the Android uninstall confirmation",Toast.LENGTH_LONG).show();}catch(Exception e){doc.getReference().update("status","already_uninstalled");}});
    }

    @Override protected void onDestroy(){ studyHandler.removeCallbacks(studyTick); super.onDestroy(); }

    private void claimCode() {
        String code=codeInput.getText().toString().trim().toUpperCase();
        if (!code.matches("[A-HJ-NP-Z2-9]{8}")) { codeInput.setError("Enter the 8-character code"); return; }
        String childUid=FirebaseAuth.getInstance().getCurrentUser().getUid();
        DocumentReference codeRef=db.collection("pairingCodes").document(code);
        DocumentReference linkRef=db.collection("parentChildLinks").document(childUid);
        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot codeDoc=transaction.get(codeRef);
            if (!codeDoc.exists()) throw new IllegalStateException("Pairing code not found");
            String parentUid=codeDoc.getString("parentUid"); String claimedBy=codeDoc.getString("claimedBy"); Timestamp expires=codeDoc.getTimestamp("expiresAt");
            if (parentUid==null || expires==null) throw new IllegalStateException("Invalid pairing code");
            if (claimedBy!=null && !claimedBy.isEmpty()) throw new IllegalStateException("This code has already been used");
            if (expires.toDate().getTime() <= System.currentTimeMillis()) throw new IllegalStateException("This code has expired");
            Map<String,Object> link=new HashMap<>(); link.put("parentUid",parentUid); link.put("childUid",childUid); link.put("code",code); link.put("linkedAt",Timestamp.now());
            transaction.update(codeRef,"claimedBy",childUid,"claimedAt",Timestamp.now()); transaction.set(linkRef,link); return null;
        }).addOnSuccessListener(v -> { codeInput.setText(""); Toast.makeText(this,"Parent account linked successfully",Toast.LENGTH_LONG).show(); loadParent(); })
          .addOnFailureListener(e -> Toast.makeText(this, e.getMessage()==null?"Couldn't link account":e.getMessage().replace("com.google.firebase.firestore.FirebaseFirestoreException: ",""),Toast.LENGTH_LONG).show());
    }


    private void syncPolicy(){
        String uid=FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("childPolicies").document(uid).get().addOnSuccessListener(doc->{ if(doc.exists()){ Object raw=doc.get("apps"); if(raw instanceof Map){ @SuppressWarnings("unchecked") Map<String,Object> apps=(Map<String,Object>)raw; ParentalPolicyStore.cache(this,apps); Toast.makeText(this,"Parent policy synced",Toast.LENGTH_SHORT).show(); } } }).addOnFailureListener(e->Toast.makeText(this,"Using last saved policy while offline",Toast.LENGTH_SHORT).show());
    }
    private void refreshUsage(TextView target){
        analyticsContainer.removeAllViews();
        if(!ParentalPolicyStore.hasUsageAccess(this)){ target.setText("WEEKLY ANALYTICS\n\nEnable Usage Access to view your screen time and app breakdown."); return; }
        List<Map<String,Object>> apps=InstalledAppCatalog.discover(this);
        Map<String,Long> usage=InstalledAppCatalog.weeklyUsage(this);
        long total=0; for(Map<String,Object> a:apps){Long v=usage.get(String.valueOf(a.get("packageName"))); if(v!=null) total+=v;}
        target.setText("THIS WEEK\n"+formatDuration(total)+" total screen time\n"+apps.size()+" launchable apps detected");
        Map<String,Object> report=new HashMap<>(); report.put("childUid",FirebaseAuth.getInstance().getCurrentUser().getUid()); report.put("updatedAt",Timestamp.now()); report.put("totalWeeklyMillis",total);
        List<Map<String,Object>> appRows=new ArrayList<>();
        for(Map<String,Object> app:apps){String pkg=(String)app.get("packageName"); long ms=usage.containsKey(pkg)?usage.get(pkg):0L; app.put("weeklyUsageMillis",ms); appRows.add(new HashMap<>(app));}
        report.put("apps",appRows);
        String uid=FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("childApps").document(uid).set(new HashMap<String,Object>(){{put("childUid",uid);put("apps",appRows);put("updatedAt",Timestamp.now());}});
        db.collection("childUsage").document(uid).set(report);
        addAnalyticsHeading("APP USAGE · THIS WEEK");
        Collections.sort(apps,(a,b)->Long.compare((Long)b.get("weeklyUsageMillis"),(Long)a.get("weeklyUsageMillis")));
        int shown=0; for(Map<String,Object> app:apps){long ms=(Long)app.get("weeklyUsageMillis"); if(ms==0 && shown>15)continue; String name=String.valueOf(app.get("appName")); String pkg=String.valueOf(app.get("packageName"));
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(dp(14),dp(12),dp(14),dp(12)); row.setBackgroundColor(0x00000000); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(8);analyticsContainer.addView(row,rp);
            TextView title=label(name,15,0xff252820,true); row.addView(title); TextView sub=label(formatDuration(ms)+"  ·  "+pkg,11,0xff66695F,false); LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(4);row.addView(sub,sl); shown++; }
        if(apps.isEmpty())addAnalyticsHeading("No launchable apps were discovered on this device.");
        addAnalyticsHeading("DAILY SCREEN TIME · LAST 7 DAYS");
        long[] dailyTotals=new long[7]; long maxDaily=1;
        for(int i=0;i<7;i++){int d=6-i;Map<String,Long> day=InstalledAppCatalog.dailyUsage(this,d);for(Map<String,Object> a:apps){Long v=day.get(String.valueOf(a.get("packageName")));if(v!=null)dailyTotals[i]+=v;}if(dailyTotals[i]>maxDaily)maxDaily=dailyTotals[i];}
        for(int i=0;i<7;i++){int d=6-i;Calendar c=Calendar.getInstance();c.add(Calendar.DAY_OF_YEAR,-d);String dayName=new java.text.SimpleDateFormat("EEE",java.util.Locale.getDefault()).format(c.getTime());
            LinearLayout r=new LinearLayout(this);r.setGravity(android.view.Gravity.CENTER_VERTICAL);r.setPadding(0,dp(5),0,dp(5));analyticsContainer.addView(r);TextView dayLabel=label(dayName,12,0xff66695F,true);r.addView(dayLabel,new LinearLayout.LayoutParams(dp(42),-2));
            android.widget.FrameLayout track=new android.widget.FrameLayout(this);track.setBackground(round(0xffDDD8CC,8));LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(9),1);tp.setMargins(dp(8),0,dp(8),0);r.addView(track,tp);View fillBar=new View(this);fillBar.setBackground(round(0xff75836D,8));android.widget.FrameLayout.LayoutParams fp=new android.widget.FrameLayout.LayoutParams(Math.max(dp(3),(int)(getResources().getDisplayMetrics().widthPixels*0.42f*dailyTotals[i]/maxDaily)),dp(9));track.addView(fillBar,fp);TextView val=label(formatDuration(dailyTotals[i]),11,0xff34372F,false);r.addView(val); }
    }
    private void addAnalyticsHeading(String text){TextView h=label(text,11,0xff75836D,true);h.setPadding(0,dp(16),0,dp(9));analyticsContainer.addView(h);}
    private String formatDuration(long ms){long mins=ms/60000;return (mins/60)+"h "+(mins%60)+"m";}

    private void loadParent() {
        String uid=FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("parentChildLinks").document(uid).get().addOnSuccessListener(link -> {
            if (!link.exists()) { status.setText("Waiting for parent connection"); details.setText("Ask your parent for an eight-character pairing code. It expires after 15 minutes."); return; }
            String parentUid=link.getString("parentUid"); if(parentUid==null)return;
            db.collection("users").document(parentUid).get().addOnSuccessListener(user -> {
                String name=user.getString("displayName"); String email=user.getString("email"); status.setText("Connected to " + (name==null||name.isEmpty()?"your parent":name)); details.setText(email==null?"Your parent account is linked.":email+"\nYour parent account is linked.");
            }).addOnFailureListener(e -> details.setText("Connected, but parent details could not be loaded: "+e.getMessage()));
        }).addOnFailureListener(e -> details.setText("Couldn't check connection: "+e.getMessage()));
    }
    private void loadName(){String uid=FirebaseAuth.getInstance().getCurrentUser().getUid();db.collection("users").document(uid).get().addOnSuccessListener(s->{if(s.exists()&&s.getString("displayName")!=null)setTitle("FocusLock · "+s.getString("displayName"));});}
    private void goToLogin(){Intent i=new Intent(this,AuthActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(0xffFFFFFF);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(round(0xff75836D,14));return b;}
    private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(0);d.setStroke(dp(1),0xffD2CDC1);return d;}
    private void spacer(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,h));}
}

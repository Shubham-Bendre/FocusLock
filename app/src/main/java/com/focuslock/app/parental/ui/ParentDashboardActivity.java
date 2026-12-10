package com.focuslock.app.parental.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import com.focuslock.app.auth.AuthActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.List;

public class ParentDashboardActivity extends Activity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private LinearLayout page, childCard;
    private TextView childStatus, childDetails, codeText;
    private Button copyCodeButton;
    private String currentCode = "";
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { goToLogin(); return; }
        getWindow().setStatusBarColor(0xffF3F0E8); getWindow().setNavigationBarColor(0xffF3F0E8);
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(30), dp(24), dp(24)); page.setBackgroundColor(0xffF3F0E8);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.addView(page); setContentView(scroll);
        page.addView(label("◒  FOCUSLOCK", 19, 0xff75836D, true)); spacer(page, dp(32));
        page.addView(label("Parent dashboard", 29, 0xff252820, true));
        TextView intro = label("Link your child's account to manage their digital routine.", 14, 0xff74766D, false);
        intro.setPadding(0, dp(8), 0, dp(22)); page.addView(intro);

        LinearLayout card = makeCard(); page.addView(card);
        card.addView(label("CHILD ACCOUNT", 11, 0xff75836D, true));
        childStatus = label("No child linked yet", 18, 0xff252820, true); childStatus.setPadding(0, dp(12), 0, dp(5)); card.addView(childStatus);
        childDetails = label("Generate a one-time pairing code and ask your child to enter it on their device.", 13, 0xff74766D, false); card.addView(childDetails);
        Button pair = button("Generate pairing code"); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(50)); p.topMargin = dp(18); card.addView(pair, p);
        pair.setOnClickListener(v -> generatePairingCode());
        codeText = label("", 23, 0xff75836D, true); codeText.setGravity(android.view.Gravity.CENTER); codeText.setPadding(0, dp(14), 0, 0); card.addView(codeText);
        copyCodeButton = button("Copy code"); LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(46)); cp.topMargin = dp(8); card.addView(copyCodeButton, cp); copyCodeButton.setVisibility(View.GONE);
        copyCodeButton.setOnClickListener(v -> { if (!currentCode.isEmpty()) { ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText("FocusLock pairing code", currentCode)); Toast.makeText(this, "Pairing code copied", Toast.LENGTH_SHORT).show(); } });

        Button refresh = button("Refresh linked child"); LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(46)); rp.topMargin = dp(12); page.addView(refresh, rp); refresh.setOnClickListener(v -> loadLinkedChild());
        Button unlink = button("Unlink child"); LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-1, dp(46)); up.topMargin = dp(8); page.addView(unlink, up); unlink.setOnClickListener(v -> unlinkChild());
        Button limits = button("Manage weekly app limits"); LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, dp(50)); mlp.topMargin = dp(12); page.addView(limits, mlp); limits.setOnClickListener(v -> showWeeklyLimits());
        Button uninstall = button("Request app uninstall"); LinearLayout.LayoutParams uip = new LinearLayout.LayoutParams(-1, dp(48)); uip.topMargin=dp(8); page.addView(uninstall,uip); uninstall.setOnClickListener(v -> requestAppUninstall());
        Button analytics = button("View child usage analytics"); LinearLayout.LayoutParams anp = new LinearLayout.LayoutParams(-1, dp(48)); anp.topMargin=dp(8); page.addView(analytics,anp); analytics.setOnClickListener(v -> showChildAnalytics());
        View fill = new View(this); page.addView(fill, new LinearLayout.LayoutParams(1, 0, 1));
        Button logout = button("Log out"); page.addView(logout); logout.setOnClickListener(v -> logout());
        loadName(); loadLinkedChild();
    }


    private void requestAppUninstall(){String parentUid=FirebaseAuth.getInstance().getCurrentUser().getUid(); db.collection("parentChildLinks").whereEqualTo("parentUid",parentUid).limit(1).get().addOnSuccessListener(q->{if(q.isEmpty()){Toast.makeText(this,"Link a child first",Toast.LENGTH_SHORT).show();return;} String childUid=q.getDocuments().get(0).getString("childUid"); if(childUid==null)return; db.collection("childApps").document(childUid).get().addOnSuccessListener(doc->{Object raw=doc.get("apps"); java.util.ArrayList<Map<String,Object>> apps=new java.util.ArrayList<>(); if(raw instanceof List){for(Object o:(List<?>)raw)if(o instanceof Map){Map<?,?> m=(Map<?,?>)o;Map<String,Object> a=new HashMap<>();a.put("appName",m.get("appName"));a.put("packageName",m.get("packageName"));apps.add(a);}} if(apps.isEmpty()){Toast.makeText(this,"No installed-app catalogue yet. Open FocusLock on the child's phone first.",Toast.LENGTH_LONG).show();return;} String[] names=new String[apps.size()]; for(int i=0;i<apps.size();i++)names[i]=String.valueOf(apps.get(i).get("appName")); new AlertDialog.Builder(this).setTitle("Request uninstall on child's phone").setItems(names,(d,which)->{Map<String,Object> req=new HashMap<>();req.put("childUid",childUid);req.put("parentUid",parentUid);req.put("packageName",String.valueOf(apps.get(which).get("packageName")));req.put("appName",names[which]);req.put("status","pending");req.put("requestedAt",Timestamp.now());db.collection("childAppUninstallRequests").document(childUid).set(req).addOnSuccessListener(v->Toast.makeText(this,"Uninstall request sent to child device",Toast.LENGTH_LONG).show()).addOnFailureListener(e->Toast.makeText(this,"Request failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}).setNegativeButton("Cancel",null).show();}).addOnFailureListener(e->Toast.makeText(this,"Couldn't load apps: "+e.getMessage(),Toast.LENGTH_LONG).show());}).addOnFailureListener(e->Toast.makeText(this,"Couldn't find linked child: "+e.getMessage(),Toast.LENGTH_LONG).show());}

    private void showChildAnalytics(){String uid=FirebaseAuth.getInstance().getCurrentUser().getUid();db.collection("parentChildLinks").whereEqualTo("parentUid",uid).limit(1).get().addOnSuccessListener(q->{if(q.isEmpty()){Toast.makeText(this,"Link a child first",Toast.LENGTH_SHORT).show();return;}String child=q.getDocuments().get(0).getString("childUid");if(child==null)return;db.collection("childUsage").document(child).get().addOnSuccessListener(doc->{if(!doc.exists()){Toast.makeText(this,"No usage report yet. Open FocusLock on the child's phone first.",Toast.LENGTH_LONG).show();return;}long total=doc.getLong("totalWeeklyMillis")==null?0:doc.getLong("totalWeeklyMillis");StringBuilder b=new StringBuilder("THIS WEEK\nTotal screen time: ").append(total/3600000).append("h ").append((total/60000)%60).append("m\n\nAPP BREAKDOWN\n");Object raw=doc.get("apps");if(raw instanceof java.util.List){for(Object o:(java.util.List<?>)raw)if(o instanceof Map){Map<?,?> a=(Map<?,?>)o;long ms=a.get("weeklyUsageMillis") instanceof Number?((Number)a.get("weeklyUsageMillis")).longValue():0;b.append(a.get("appName")).append(" · ").append(ms/3600000).append("h ").append((ms/60000)%60).append("m\n");}}db.collection("studyReports").document(child).get().addOnSuccessListener(study->{String currentWeek=new java.text.SimpleDateFormat("YYYY-ww",java.util.Locale.US).format(java.util.Calendar.getInstance().getTime()); long studyMs=currentWeek.equals(study.getString("weekKey"))&&study.getLong("completedSessionMillis")!=null?study.getLong("completedSessionMillis"):0; b.append("\nSTUDY MODE\nCompleted focus time: ").append(studyMs/3600000).append("h ").append((studyMs/60000)%60).append("m\n"); new AlertDialog.Builder(this).setTitle("Child weekly report").setMessage(b.toString()).setPositiveButton("Close",null).show();}).addOnFailureListener(e->new AlertDialog.Builder(this).setTitle("Child usage analytics").setMessage(b.toString()+"\nStudy report unavailable.").setPositiveButton("Close",null).show());}).addOnFailureListener(e->Toast.makeText(this,"Analytics unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show());});}

    private void showWeeklyLimits() {
        String parentUid=FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("parentChildLinks").whereEqualTo("parentUid",parentUid).limit(1).get().addOnSuccessListener(q->{
            if(q.isEmpty()){Toast.makeText(this,"Link a child first",Toast.LENGTH_SHORT).show();return;}
            String childUid=q.getDocuments().get(0).getString("childUid"); if(childUid==null)return;
            db.collection("childApps").document(childUid).get().addOnSuccessListener(appDoc->{
                List<Map<String,Object>> appList=new java.util.ArrayList<>(); Object rawList=appDoc.get("apps");
                if(rawList instanceof java.util.List){for(Object o:(java.util.List<?>)rawList)if(o instanceof Map){Map<?,?> m=(Map<?,?>)o;Map<String,Object> a=new HashMap<>();a.put("packageName",m.get("packageName"));a.put("appName",m.get("appName"));appList.add(a);}}
                if(appList.isEmpty()){Toast.makeText(this,"No app catalogue received yet. Open FocusLock on the child's phone and refresh analytics first.",Toast.LENGTH_LONG).show();return;}
                buildDynamicPolicyDialog(parentUid,childUid,appList);
            }).addOnFailureListener(e->Toast.makeText(this,"Couldn't load child's installed apps: "+e.getMessage(),Toast.LENGTH_LONG).show());
        }).addOnFailureListener(e->Toast.makeText(this,"Couldn't find linked child: "+e.getMessage(),Toast.LENGTH_LONG).show());
    }

    private void buildDynamicPolicyDialog(String parentUid,String childUid,java.util.List<Map<String,Object>> appsList){
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(12),dp(16),dp(18));content.setBackgroundColor(0xffF3F0E8);
        TextView intro=label("Manage apps discovered on your child's device. Set a weekly allowance or block an app completely.",13,0xff66695F,false);content.addView(intro);
        EditText[] hours=new EditText[appsList.size()],minutes=new EditText[appsList.size()];CheckBox[] blocked=new CheckBox[appsList.size()];
        for(int i=0;i<appsList.size();i++){
            Map<String,Object> app=appsList.get(i);String name=String.valueOf(app.get("appName"));String pkg=String.valueOf(app.get("packageName"));
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(round(0xffE9E5DA,16));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(10);content.addView(card,cp);
            card.addView(label(name,15,0xff252820,true));TextView packageText=label(pkg,10,0xff77796F,false);card.addView(packageText);
            TextView hint=label("Weekly allowance · hours : minutes",11,0xff66695F,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(9);card.addView(hint,hp);
            LinearLayout inputs=new LinearLayout(this);inputs.setGravity(android.view.Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(46));ip.topMargin=dp(6);card.addView(inputs,ip);
            hours[i]=policyInput("Hours",2);minutes[i]=policyInput("Min",2);inputs.addView(hours[i],new LinearLayout.LayoutParams(0,-1,1));inputs.addView(label(" : ",16,0xff55584F,true));inputs.addView(minutes[i],new LinearLayout.LayoutParams(0,-1,1));
            blocked[i]=new CheckBox(this);blocked[i].setText("Block this app completely");blocked[i].setTextColor(0xff9B554B);blocked[i].setButtonTintList(android.content.res.ColorStateList.valueOf(0xff9B554B));card.addView(blocked[i]);
        }
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xffF3F0E8);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Installed app controls · "+appsList.size()+" apps").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save policy",null).create();
        db.collection("childPolicies").document(childUid).get().addOnSuccessListener(doc->{Object raw=doc.get("apps");if(raw instanceof Map){Map<?,?> saved=(Map<?,?>)raw;for(int i=0;i<appsList.size();i++){String pkg=String.valueOf(appsList.get(i).get("packageName"));Object v=saved.get(pkg);if(v instanceof Map){Map<?,?> a=(Map<?,?>)v;long mins=a.get("weeklyLimitMinutes") instanceof Number?((Number)a.get("weeklyLimitMinutes")).longValue():0;hours[i].setText(String.valueOf(mins/60));minutes[i].setText(String.valueOf(mins%60));blocked[i].setChecked(Boolean.TRUE.equals(a.get("blocked")));}}}}).addOnCompleteListener(t->dialog.show());
        dialog.setOnShowListener(v->{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xff75836D);dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xff66695F);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{Map<String,Object> policies=new HashMap<>();for(int i=0;i<appsList.size();i++){long h=parseNonNegative(hours[i].getText().toString()),m=parseNonNegative(minutes[i].getText().toString());if(m>59){minutes[i].setError("Use 0–59");return;}Map<String,Object> rule=new HashMap<>();rule.put("weeklyLimitMinutes",h*60+m);rule.put("blocked",blocked[i].isChecked());policies.put(String.valueOf(appsList.get(i).get("packageName")),rule);}Map<String,Object> policy=new HashMap<>();policy.put("childUid",childUid);policy.put("parentUid",parentUid);policy.put("apps",policies);policy.put("updatedAt",Timestamp.now());db.collection("childPolicies").document(childUid).set(policy).addOnSuccessListener(x->{Toast.makeText(this,"Policy saved for "+appsList.size()+" installed apps",Toast.LENGTH_LONG).show();dialog.dismiss();}).addOnFailureListener(e->Toast.makeText(this,"Policy save failed: "+e.getMessage(),Toast.LENGTH_LONG).show());});});
    }

    private EditText policyInput(String hint, int inputType) {
        EditText e=new EditText(this); e.setSingleLine(true); e.setInputType(inputType); e.setHint(hint); e.setTextColor(0xff252820); e.setHintTextColor(0xff77796F); e.setTextSize(15); e.setGravity(android.view.Gravity.CENTER); e.setPadding(dp(8),0,dp(8),0); e.setBackground(round(0xffF8F6F0,0)); return e;
    }
    private long parseNonNegative(String value) { try { return Math.max(0,Long.parseLong(value.trim())); } catch(Exception e) { return 0; } }

    private void generatePairingCode() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String code = makeCode();
        Timestamp expiry = new Timestamp(new Date(System.currentTimeMillis() + 15 * 60 * 1000L));
        Map<String,Object> data = new HashMap<>(); data.put("parentUid", uid); data.put("createdAt", Timestamp.now()); data.put("expiresAt", expiry); data.put("claimedBy", null);
        db.collection("pairingCodes").document(code).set(data).addOnSuccessListener(v -> {
            currentCode = code; codeText.setText("PAIRING CODE\n" + code + "\nExpires in 15 minutes");
            copyCodeButton.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Pairing code generated", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> Toast.makeText(this, "Couldn't create code: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private String makeCode() {
        final String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; SecureRandom random = new SecureRandom(); StringBuilder b = new StringBuilder();
        for (int i=0;i<8;i++) b.append(alphabet.charAt(random.nextInt(alphabet.length())));
        return b.toString();
    }

    private void loadLinkedChild() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("parentChildLinks").whereEqualTo("parentUid", uid).limit(1).get().addOnSuccessListener(q -> {
            if (q.isEmpty()) { childStatus.setText("No child linked yet"); childDetails.setText("Generate a one-time pairing code and ask your child to enter it on their device."); return; }
            DocumentSnapshot link = q.getDocuments().get(0); String childUid = link.getString("childUid");
            if (childUid == null) return;
            db.collection("users").document(childUid).get().addOnSuccessListener(user -> {
                String name = user.getString("displayName"); String email = user.getString("email");
                childStatus.setText(name == null || name.isEmpty() ? "Child account linked" : name);
                childDetails.setText((email == null ? "" : email + "\n") + "Account linked successfully. App limits and usage controls will be added in later phases.");
            }).addOnFailureListener(e -> childDetails.setText("Child linked, but profile details could not be loaded: " + e.getMessage()));
        }).addOnFailureListener(e -> childDetails.setText("Couldn't load child link: " + e.getMessage()));
    }

    private void unlinkChild() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("parentChildLinks").whereEqualTo("parentUid", uid).limit(1).get().addOnSuccessListener(q -> {
            if (q.isEmpty()) { Toast.makeText(this, "No child is linked", Toast.LENGTH_SHORT).show(); return; }
            new AlertDialog.Builder(this).setTitle("Unlink child?").setMessage("The parent-child connection will be removed.")
                .setNegativeButton("Cancel", null).setPositiveButton("Unlink", (d,w) -> q.getDocuments().get(0).getReference().delete()
                    .addOnSuccessListener(v -> { childStatus.setText("No child linked yet"); childDetails.setText("Generate a new pairing code to link a child."); Toast.makeText(this, "Child unlinked", Toast.LENGTH_SHORT).show(); })
                    .addOnFailureListener(e -> Toast.makeText(this, "Unlink failed: " + e.getMessage(), Toast.LENGTH_LONG).show())).show();
        }).addOnFailureListener(e -> Toast.makeText(this, "Couldn't check link: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private LinearLayout makeCard() { LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(18),dp(18),dp(18),dp(18)); c.setBackground(round(0xffE9E5DA,18)); return c; }
    private void loadName() { String uid = FirebaseAuth.getInstance().getCurrentUser().getUid(); db.collection("users").document(uid).get().addOnSuccessListener(s -> { if (s.exists() && s.getString("displayName") != null) setTitle("FocusLock · " + s.getString("displayName")); }); }
    private void logout() { FirebaseAuth.getInstance().signOut(); goToLogin(); }
    private void goToLogin() { Intent i = new Intent(this, AuthActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); startActivity(i); finish(); }
    private TextView label(String s,int size,int color,boolean bold) { TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private Button button(String s) { Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(0xffFFFFFF); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD); b.setBackground(round(0xff75836D,14)); return b; }
    private GradientDrawable round(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(0); d.setStroke(dp(1),0xffD2CDC1); return d; }
    private void spacer(LinearLayout p,int h) { View v=new View(this); p.addView(v,new LinearLayout.LayoutParams(1,h)); }
}

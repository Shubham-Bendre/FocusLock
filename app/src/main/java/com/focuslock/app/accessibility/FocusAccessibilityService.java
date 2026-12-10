package com.focuslock.app.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import com.focuslock.app.block.BlockedActivity;
import com.focuslock.app.core.ScheduleStore;
import com.focuslock.app.core.ParentalPolicyStore;
import com.focuslock.app.core.StudyModeStore;
import java.util.HashSet;
import java.util.Set;

public class FocusAccessibilityService extends AccessibilityService {
    private static final Set<String> BLOCKED = new HashSet<>();
    static {
        BLOCKED.add("com.instagram.android"); BLOCKED.add("com.facebook.katana");
        BLOCKED.add("com.snapchat.android"); BLOCKED.add("com.zhiliaoapp.musically");
        BLOCKED.add("com.twitter.android"); BLOCKED.add("com.reddit.frontpage");
        BLOCKED.add("com.google.android.youtube");
    }
    private String lastPackage="";
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if(event==null || event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
        CharSequence pkg=event.getPackageName(); if(pkg==null)return;
        String packageName=pkg.toString();
        if(packageName.equals(getPackageName()) || packageName.equals(lastPackage))return;
        lastPackage=packageName;
        boolean parentalBlock = ParentalPolicyStore.isRestricted(this, packageName);
        boolean studyBlock = StudyModeStore.isStudyBlocked(this, packageName);
        boolean personalBlock = ScheduleStore.isWithinWindow(this);
        String selected=getSharedPreferences("focuslock",0).getString("selectedPackages",null);
        boolean shouldBlock=parentalBlock || studyBlock || (personalBlock && (selected==null?BLOCKED.contains(packageName):isSelected(selected,packageName)));
        if(shouldBlock){
            Intent i=new Intent(this, BlockedActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra("blocked_package",packageName);
            startActivity(i);
        }
    }
    private boolean isSelected(String csv,String pkg){for(String p:csv.split(","))if(pkg.equals(p.trim()))return true;return false;}
    @Override public void onInterrupt() {}
}

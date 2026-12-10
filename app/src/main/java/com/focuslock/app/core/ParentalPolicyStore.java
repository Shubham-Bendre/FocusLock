package com.focuslock.app.core;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/** Local cached weekly policy and UsageStats helpers. All times are milliseconds. */
public final class ParentalPolicyStore {
    private static final String PREF="focuslock_parent_policy";
    private ParentalPolicyStore() {}
    public static void cache(Context c, Map<String,Object> apps) {
        SharedPreferences.Editor e=c.getSharedPreferences(PREF,0).edit();
        for (String pkg: apps.keySet()) {
            Object value=apps.get(pkg); long limit=0; boolean blocked=false;
            if(value instanceof Map){ Map<?,?> m=(Map<?,?>)value; Object l=m.get("weeklyLimitMinutes"); Object b=m.get("blocked"); if(l instanceof Number)limit=((Number)l).longValue(); if(b instanceof Boolean)blocked=(Boolean)b; }
            e.putLong(pkg+"_limit",limit).putBoolean(pkg+"_blocked",blocked);
        }
        e.putStringSet("packages",new java.util.HashSet<>(apps.keySet())).putLong("cachedAt",System.currentTimeMillis()).apply();
    }
    public static boolean isRestricted(Context c,String pkg) {
        SharedPreferences p=c.getSharedPreferences(PREF,0);
        if(!p.getStringSet("packages",new java.util.HashSet<String>()).contains(pkg))return false;
        if(p.getBoolean(pkg+"_blocked",false))return true;
        long limit=p.getLong(pkg+"_limit",0); return limit>0 && weeklyUsage(c,pkg)>=limit*60_000L;
    }
    public static long weeklyUsage(Context c,String pkg) {
        UsageStatsManager usm=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
        if(usm==null)return 0;
        Calendar cal=Calendar.getInstance(); cal.set(Calendar.DAY_OF_WEEK,cal.getFirstDayOfWeek()); cal.set(Calendar.HOUR_OF_DAY,0); cal.set(Calendar.MINUTE,0); cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0);
        Map<String,UsageStats> map=usm.queryAndAggregateUsageStats(cal.getTimeInMillis(),System.currentTimeMillis());
        UsageStats s=map.get(pkg); return s==null?0:s.getTotalTimeInForeground();
    }
    public static boolean hasUsageAccess(Context c) {
        try { UsageStatsManager u=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE); return u!=null && !u.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,System.currentTimeMillis()-86400000L,System.currentTimeMillis()).isEmpty(); } catch(Exception e){return false;}
    }
}

package com.focuslock.app.core;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import java.util.*;

/** Discovers launchable apps visible to this app and reads weekly foreground usage. */
public final class InstalledAppCatalog {
  private InstalledAppCatalog() {}
  public static List<Map<String,Object>> discover(Context c) {
    PackageManager pm=c.getPackageManager(); Intent intent=new Intent(Intent.ACTION_MAIN,null); intent.addCategory(Intent.CATEGORY_LAUNCHER);
    List<ResolveInfo> found=pm.queryIntentActivities(intent,0); Map<String,Map<String,Object>> unique=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    for(ResolveInfo ri:found){ if(ri.activityInfo==null) continue; String pkg=ri.activityInfo.packageName; if(pkg.equals(c.getPackageName())) continue;
      Map<String,Object> a=new HashMap<>(); a.put("packageName",pkg); a.put("appName",String.valueOf(ri.loadLabel(pm))); a.put("systemApp",(ri.activityInfo.applicationInfo.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0); unique.put(pkg,a); }
    List<Map<String,Object>> out=new ArrayList<>(unique.values()); Collections.sort(out,(a,b)->String.valueOf(a.get("appName")).compareToIgnoreCase(String.valueOf(b.get("appName")))); return out;
  }
  public static Map<String,Long> weeklyUsage(Context c) {
    UsageStatsManager u=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE); Map<String,Long> out=new HashMap<>(); if(u==null)return out;
    Calendar cal=Calendar.getInstance(); cal.set(Calendar.DAY_OF_WEEK,cal.getFirstDayOfWeek()); cal.set(Calendar.HOUR_OF_DAY,0); cal.set(Calendar.MINUTE,0); cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0);
    Map<String,UsageStats> stats=u.queryAndAggregateUsageStats(cal.getTimeInMillis(),System.currentTimeMillis());
    for(Map.Entry<String,UsageStats> e:stats.entrySet()) out.put(e.getKey(),e.getValue().getTotalTimeInForeground()); return out;
  }
  public static Map<String,Long> dailyUsage(Context c,int daysAgo) {
    UsageStatsManager u=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE); Map<String,Long> out=new HashMap<>(); if(u==null)return out;
    Calendar end=Calendar.getInstance(); end.add(Calendar.DAY_OF_YEAR,-daysAgo); end.set(Calendar.HOUR_OF_DAY,23); end.set(Calendar.MINUTE,59); end.set(Calendar.SECOND,59);
    Calendar start=(Calendar)end.clone(); start.set(Calendar.HOUR_OF_DAY,0); start.set(Calendar.MINUTE,0); start.set(Calendar.SECOND,0);
    for(UsageStats s:u.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,start.getTimeInMillis(),end.getTimeInMillis())) out.put(s.getPackageName(),s.getTotalTimeInForeground()); return out;
  }
}

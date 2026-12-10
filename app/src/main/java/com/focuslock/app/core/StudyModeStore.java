package com.focuslock.app.core;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Local, time-bounded Study Mode. Expiry is based on wall-clock time so it survives process death. */
public final class StudyModeStore {
    private static final String PREF = "focuslock_study_mode";
    private static final String[] SOCIAL = {
        "com.instagram.android", "com.facebook.katana", "com.facebook.orca",
        "com.snapchat.android", "com.zhiliaoapp.musically", "com.twitter.android",
        "com.reddit.frontpage", "com.google.android.youtube", "com.pinterest",
        "com.linkedin.android", "com.discord", "com.whatsapp"
    };
    private StudyModeStore() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }
    public static void start(Context c, long durationMillis) {
        long now = System.currentTimeMillis();
        p(c).edit().putLong("start", now).putLong("end", now + durationMillis)
            .putLong("duration", durationMillis).putBoolean("reported", false).apply();
    }
    public static boolean isActive(Context c) { return p(c).getLong("end", 0L) > System.currentTimeMillis(); }
    public static long remaining(Context c) { return Math.max(0L, p(c).getLong("end", 0L) - System.currentTimeMillis()); }
    public static long startTime(Context c) { return p(c).getLong("start", 0L); }
    public static long endTime(Context c) { return p(c).getLong("end", 0L); }
    public static boolean isStudyBlocked(Context c, String packageName) {
        if (!isActive(c)) return false;
        return new HashSet<>(Arrays.asList(SOCIAL)).contains(packageName);
    }
    /** Returns completed duration once after expiry; zero means nothing to report. */
    public static long takeCompletedSession(Context c) {
        SharedPreferences prefs = p(c);
        long end = prefs.getLong("end", 0L);
        long start = prefs.getLong("start", 0L);
        if (end == 0L || end > System.currentTimeMillis() || prefs.getBoolean("reported", false)) return 0L;
        long duration = Math.max(0L, end - start);
        prefs.edit().putBoolean("reported", true).putLong("end", 0L).apply();
        return duration;
    }
    public static void cancel(Context c) { p(c).edit().putLong("end", 0L).putBoolean("reported", true).apply(); }
}

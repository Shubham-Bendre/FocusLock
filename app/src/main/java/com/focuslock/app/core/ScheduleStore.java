package com.focuslock.app.core;
import android.content.Context;
import java.util.Calendar;
public final class ScheduleStore {
    public static void save(Context c,int sh,int sm,int eh,int em){c.getSharedPreferences("focuslock",0).edit().putInt("sh",sh).putInt("sm",sm).putInt("eh",eh).putInt("em",em).apply();}
    public static boolean isWithinWindow(Context c){
        Calendar now=Calendar.getInstance();int n=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
        android.content.SharedPreferences p=c.getSharedPreferences("focuslock",0);
        int s=p.getInt("sh",22)*60+p.getInt("sm",0),e=p.getInt("eh",7)*60+p.getInt("em",0);
        if(s==e)return true;
        return s<e?n>=s&&n<e:n>=s||n<e;
    }
}

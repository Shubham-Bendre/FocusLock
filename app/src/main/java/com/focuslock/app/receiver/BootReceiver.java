package com.focuslock.app.receiver;
import android.content.*;
import android.os.Build;
import com.focuslock.app.core.ScheduleStore;
import com.focuslock.app.vpn.FocusVpnService;
public class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&ScheduleStore.isWithinWindow(c)){Intent s=new Intent(c,FocusVpnService.class);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}}
}

package ir.zyvora.vaghttamomeh;
import android.content.*;
import android.os.Build;
public class UnlockReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_USER_PRESENT.equals(i.getAction())||Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){Intent s=new Intent(c,UsageMonitorService.class);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}}
}

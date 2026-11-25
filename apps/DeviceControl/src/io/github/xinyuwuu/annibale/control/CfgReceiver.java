package io.github.xinyuwuu.annibale.control;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Keeps the cool charging target (next alarm / fallback time) and the UTC offset current: boot, alarm, time zone and
 * clock changes, plug-in. Only writes when cool charging is on and the value changed.
 */
public class CfgReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Ctl.prop(Ctl.COOL_EN)) Ctl.refreshCoolCfg(c);
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) Notifier.update(c);
    }
}

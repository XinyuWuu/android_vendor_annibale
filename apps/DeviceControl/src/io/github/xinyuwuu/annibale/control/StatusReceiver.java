package io.github.xinyuwuu.annibale.control;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Explicit broadcast from init (devicecontrol_status) whenever the power HAL changes sys.parts.bypass_state /
 * cool_state.
 */
public class StatusReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Notifier.update(c); }
}

package io.github.xinyuwuu.annibale.control;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.service.quicksettings.TileService;

/**
 * Status notifications like Lineage's charging control: ongoing while bypass / cool charging is active, a one-off
 * notice when bypass is released (weak charger, low battery). Driven by the power HAL's status (StatusReceiver), no
 * background work of our own.
 */
final class Notifier {
    private static final String CH = "charging";
    private static final int ID_BYPASS = 10, ID_RELEASED = 11, ID_COOL = 12;

    static void update(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CH, c.getString(R.string.ch_charging),
                NotificationManager.IMPORTANCE_LOW));
        SharedPreferences sp = c.getSharedPreferences("status", Context.MODE_PRIVATE);
        String b = Ctl.state(Ctl.BYPASS_STATE), last = sp.getString("bypass", "off");
        String cool = Ctl.state(Ctl.COOL_STATE);

        Intent battery = new Intent(Intent.ACTION_POWER_USAGE_SUMMARY);
        if ("active".equals(b)) {
            nm.notify(ID_BYPASS, build(c, R.drawable.ic_bypass_now, R.string.n_bypass, R.string.n_bypass_text,
                    battery, true));
            nm.cancel(ID_RELEASED);
        } else {
            nm.cancel(ID_BYPASS);
            if (("weak".equals(b) || "low".equals(b)) && "active".equals(last)) {
                nm.notify(ID_RELEASED, build(c, R.drawable.ic_bypass_now, R.string.n_released,
                        "weak".equals(b) ? R.string.n_released_weak : R.string.n_released_low, battery, false));
            }
        }
        if ("active".equals(cool)) {
            nm.notify(ID_COOL, build(c, R.drawable.ic_cool, R.string.n_cool, R.string.n_cool_text,
                    new Intent(c, CoolActivity.class), true));
        } else {
            nm.cancel(ID_COOL);
        }
        sp.edit().putString("bypass", b).apply();

        // tiles and Settings summaries follow the status
        TileService.requestListeningState(c, new ComponentName(c, BypassNowTile.class));
        TileService.requestListeningState(c, new ComponentName(c, CoolNowTile.class));
        SettingsEntries.refreshStatus(c);
    }

    private static Notification build(Context c, int icon, int title, int text, Intent open, boolean ongoing) {
        PendingIntent pi = PendingIntent.getActivity(c, title, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(c, CH)
                .setSmallIcon(icon)
                .setContentTitle(c.getString(title))
                .setContentText(c.getString(text))
                .setContentIntent(pi)
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .build();
    }

    private Notifier() { }
}

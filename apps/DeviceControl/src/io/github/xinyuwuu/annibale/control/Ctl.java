package io.github.xinyuwuu.annibale.control;

import android.app.AlarmManager;
import android.content.Context;
import android.os.SystemProperties;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Stores of the ROM features we control and the status the owner publishes. The power HAL is the
 * only applier (charge_enable vote "devctl", smart_chg, sconfig); we only read/write stores and read its status.
 */
final class Ctl {
    // stores (SELinux parts_perf_prop; devicecontrol_app may set)
    static final String PERF = "persist.sys.parts.perf_mode";
    static final String GAME_BYPASS = "persist.sys.parts.game_bypass";
    static final String CHG_PAUSE = "sys.parts.chg_pause";          // bypass now, resets on reboot
    static final String COOL_EN = "persist.sys.parts.cool_en";      // cool charging schedule on
    static final String COOL_GAME = "persist.sys.parts.cool_game";
    static final String COOL_NOW = "sys.parts.cool_now";            // resets on reboot
    // "mode;start_min;end_min;above_pct;target_epoch_s;utc_offset_s;fallback_min" (HAL reads the first six)
    static final String COOL_CFG = "persist.sys.parts.cool_cfg";
    // status published by the power HAL (parts_state_prop, read only)
    static final String BYPASS_STATE = "sys.parts.bypass_state", COOL_STATE = "sys.parts.cool_state";

    static final int MODE_AUTO = 1, MODE_CUSTOM = 2, MODE_ABOVE = 3;

    static boolean prop(String key) { return SystemProperties.getBoolean(key, false); }
    static void setProp(String key, boolean on) { SystemProperties.set(key, on ? "1" : "0"); }
    static String state(String key) { return SystemProperties.get(key, "off"); }

    /** Cool charging config: {mode, start, end, above, target, offset, fallback}. */
    static int[] coolCfg() {
        int[] v = {MODE_AUTO, 23 * 60, 7 * 60, 80, 0, 0, 7 * 60};
        String[] f = SystemProperties.get(COOL_CFG, "").split(";");
        for (int i = 0; i < f.length && i < v.length; i++) {
            try { v[i] = Integer.parseInt(f[i].trim()); } catch (NumberFormatException e) { /* keep default */ }
        }
        return v;
    }

    /** Writes the config with a fresh target (next alarm, else the next fallback time) and the current UTC offset. */
    static void writeCoolCfg(Context c, int mode, int start, int end, int above, int fallback) {
        long now = System.currentTimeMillis();
        long target = 0;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        AlarmManager.AlarmClockInfo next = am == null ? null : am.getNextAlarmClock();
        if (next != null && next.getTriggerTime() > now) {
            target = next.getTriggerTime() / 1000;
        } else {
            Calendar t = Calendar.getInstance();
            t.set(Calendar.HOUR_OF_DAY, fallback / 60);
            t.set(Calendar.MINUTE, fallback % 60);
            t.set(Calendar.SECOND, 0);
            if (t.getTimeInMillis() <= now) t.add(Calendar.DAY_OF_MONTH, 1);
            target = t.getTimeInMillis() / 1000;
        }
        int offset = TimeZone.getDefault().getOffset(now) / 1000;
        String cfg = mode + ";" + start + ";" + end + ";" + above + ";" + target + ";" + offset + ";" + fallback;
        if (!cfg.equals(SystemProperties.get(COOL_CFG, ""))) SystemProperties.set(COOL_CFG, cfg);
    }

    /** Recomputes target and offset (alarm, time zone, boot, plug-in), keeping the user's choices. */
    static void refreshCoolCfg(Context c) {
        int[] v = coolCfg();
        writeCoolCfg(c, v[0], v[1], v[2], v[3], v[6]);
    }

    /** Next alarm time "HH:MM" or null. */
    static String nextAlarm(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        AlarmManager.AlarmClockInfo next = am == null ? null : am.getNextAlarmClock();
        if (next == null) return null;
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(next.getTriggerTime());
        return hhmm(t.get(Calendar.HOUR_OF_DAY) * 60 + t.get(Calendar.MINUTE));
    }

    static String hhmm(int min) { return String.format("%02d:%02d", min / 60, min % 60); }

    // ---- status texts: one short line each (Settings summaries are always description + status = 2 lines)
    /** Bypass switch status; {@code on} = this switch's own store. */
    static String bypassStatus(boolean on) {
        if (!on) return "Off";
        switch (state(BYPASS_STATE)) {
            case "active": return "Active \u00b7 battery idle";
            case "wait_charger": return "On \u00b7 waiting for a charger";
            case "wait_game": return "On \u00b7 waiting for a game";
            case "weak": return "Released \u00b7 charger too weak";
            case "low": return "Released \u00b7 battery below 20 %";
            default: return "On";
        }
    }

    static boolean coolAny() { return prop(COOL_EN) || prop(COOL_GAME) || prop(COOL_NOW); }

    static String coolStatus() {
        if (!coolAny()) return "Off";
        switch (state(COOL_STATE)) {
            case "active": return "Active \u00b7 charging gently";
            case "wait_charger": return "On \u00b7 waiting for a charger";
            case "wait":
                if (!prop(COOL_EN)) return "On \u00b7 waiting for a game";
                switch (coolCfg()[0]) {
                    case MODE_CUSTOM: return "On \u00b7 outside the schedule";
                    case MODE_ABOVE: return "On \u00b7 below " + coolCfg()[3] + " %";
                    default: return "On \u00b7 charging normally for the alarm";
                }
            default: return "On";
        }
    }

    private Ctl() { }
}

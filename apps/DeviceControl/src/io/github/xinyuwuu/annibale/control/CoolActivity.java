package io.github.xinyuwuu.annibale.control;

import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;
import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.MainSwitchPreference;

/**
 * Cool charging page, built like Lineage's Charging control page: main switch for the schedule, mode,
 * times / percentage, plus the "In games" and "Now" triggers. Writes stores only; the power HAL applies them.
 */
public class CoolActivity extends CollapsingToolbarBaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(R.string.t_cool);
        if (b == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(com.android.settingslib.collapsingtoolbar.R.id.content_frame, new CoolFragment())
                    .commit();
        }
    }

    public static class CoolFragment extends PreferenceFragmentCompat {
        private final Handler h = new Handler(Looper.getMainLooper());
        private MainSwitchPreference main;
        private ListPreference mode;
        private Preference status, start, end, target;
        private SeekBarPreference above;
        private SwitchPreferenceCompat game, now;

        @Override public void onCreatePreferences(Bundle b, String rootKey) {
            Context c = getPreferenceManager().getContext();
            PreferenceScreen s = getPreferenceManager().createPreferenceScreen(c);

            main = new MainSwitchPreference(c);
            main.setKey("cool_en");
            main.setTitle(R.string.cool_use);
            main.setOnPreferenceChangeListener((p, v) -> {
                Ctl.setProp(Ctl.COOL_EN, (Boolean) v);
                if ((Boolean) v) Ctl.refreshCoolCfg(c);
                later();
                return true;
            });
            s.addPreference(main);

            status = new Preference(c);
            status.setKey("cool_status");
            status.setTitle(R.string.cool_status);
            status.setSelectable(false);
            s.addPreference(status);

            mode = new ListPreference(c);
            mode.setKey("cool_mode");
            mode.setTitle(R.string.cool_mode);
            mode.setDialogTitle(R.string.cool_mode);
            mode.setEntries(R.array.cool_modes);
            mode.setEntryValues(new CharSequence[] {"1", "2", "3"});
            mode.setPersistent(false);
            mode.setOnPreferenceChangeListener((p, v) -> {
                int[] f = Ctl.coolCfg();
                Ctl.writeCoolCfg(c, Integer.parseInt((String) v), f[1], f[2], f[3], f[6]);
                later();
                return true;
            });
            s.addPreference(mode);

            target = timePref(c, "cool_target", R.string.cool_target, 6);
            start = timePref(c, "cool_start", R.string.cool_start, 1);
            end = timePref(c, "cool_end", R.string.cool_end, 2);
            s.addPreference(target);
            s.addPreference(start);
            s.addPreference(end);

            above = new SeekBarPreference(c);
            above.setKey("cool_above");
            above.setTitle(R.string.cool_above);
            above.setMin(50);
            above.setMax(100);
            above.setSeekBarIncrement(5);
            above.setShowSeekBarValue(true);
            above.setPersistent(false);
            above.setOnPreferenceChangeListener((p, v) -> {
                int[] f = Ctl.coolCfg();
                Ctl.writeCoolCfg(c, f[0], f[1], f[2], (Integer) v, f[6]);
                later();
                return true;
            });
            s.addPreference(above);

            PreferenceCategory also = new PreferenceCategory(c);
            also.setTitle(R.string.cool_also);
            s.addPreference(also);
            game = propSwitch(c, Ctl.COOL_GAME, R.string.cool_game, R.string.cool_game_summary);
            now = propSwitch(c, Ctl.COOL_NOW, R.string.cool_now, R.string.cool_now_summary);
            also.addPreference(game);
            also.addPreference(now);

            FooterPreference footer = new FooterPreference(c);
            footer.setTitle(R.string.cool_footer);
            s.addPreference(footer);

            setPreferenceScreen(s);
            update();
        }

        @Override public void onResume() {
            super.onResume();
            if (Ctl.prop(Ctl.COOL_EN)) Ctl.refreshCoolCfg(requireContext());  // picks up a changed alarm
            update();
        }

        private SwitchPreferenceCompat propSwitch(Context c, String prop, int title, int summary) {
            SwitchPreferenceCompat p = new SwitchPreferenceCompat(c);
            p.setKey(prop);
            p.setTitle(title);
            p.setSummary(summary);
            p.setPersistent(false);
            p.setOnPreferenceChangeListener((x, v) -> {
                Ctl.setProp(prop, (Boolean) v);
                later();
                return true;
            });
            return p;
        }

        /** field = index in the config (1 start, 2 end, 6 fallback time without an alarm). */
        private Preference timePref(Context c, String key, int title, int field) {
            Preference p = new Preference(c);
            p.setKey(key);
            p.setTitle(title);
            p.setOnPreferenceClickListener(x -> {
                int[] f = Ctl.coolCfg();
                new TimePickerDialog(c, (v, hh, mm) -> {
                    int[] g = Ctl.coolCfg();
                    g[field] = hh * 60 + mm;
                    Ctl.writeCoolCfg(c, g[0], g[1], g[2], g[3], g[6]);
                    later();
                }, f[field] / 60, f[field] % 60, android.text.format.DateFormat.is24HourFormat(c)).show();
                return true;
            });
            return p;
        }

        /** Refresh now and once more after the power HAL has reacted. */
        private void later() {
            h.post(this::update);
            h.postDelayed(this::update, 1500);
            Context c = getContext();
            if (c != null) SettingsEntries.refreshStatus(c);
        }

        private void update() {
            Context c = getContext();
            if (c == null || main == null) return;
            boolean en = Ctl.prop(Ctl.COOL_EN);
            int[] f = Ctl.coolCfg();
            main.setChecked(en);
            status.setSummary(Ctl.coolStatus());
            mode.setValue(String.valueOf(f[0]));
            mode.setSummary(mode.getEntry());
            String alarm = Ctl.nextAlarm(c);
            target.setSummary(alarm != null
                    ? c.getString(R.string.cool_target_alarm, alarm, Ctl.hhmm(f[6]))
                    : c.getString(R.string.cool_target_none, Ctl.hhmm(f[6])));
            start.setSummary(Ctl.hhmm(f[1]));
            end.setSummary(Ctl.hhmm(f[2]));
            above.setValue(f[3]);
            target.setVisible(f[0] == Ctl.MODE_AUTO);
            start.setVisible(f[0] == Ctl.MODE_CUSTOM);
            end.setVisible(f[0] == Ctl.MODE_CUSTOM);
            above.setVisible(f[0] == Ctl.MODE_ABOVE);
            for (Preference p : new Preference[] {mode, target, start, end, above}) p.setEnabled(en);
            game.setChecked(Ctl.prop(Ctl.COOL_GAME));
            now.setChecked(Ctl.prop(Ctl.COOL_NOW));
        }
    }
}

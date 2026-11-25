package io.github.xinyuwuu.annibale.control;

import android.content.ComponentName;
import android.content.Context;
import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.TileService;

import com.android.settingslib.drawer.DynamicSummary;
import com.android.settingslib.drawer.EntriesProvider;
import com.android.settingslib.drawer.EntryController;
import com.android.settingslib.drawer.ProviderSwitch;
import com.android.settingslib.drawer.TileUtils;

import java.util.Arrays;
import java.util.List;

/**
 * Our entries inside system Settings > Battery, registered through SettingsLib's injection API (provider with action
 * com.android.settings.action.IA_SETTINGS; Settings only loads it from system apps). No change to the Settings repo.
 * Each entry only reads/writes its store; the power HAL applies it and publishes the status.
 *
 * Placement: Performance in the battery-saver group above "Battery saver"; then after Lineage's
 * "Charging control" (order 6): Bypass in games, Bypass now, Cool charging at order 7. Settings gives its own XML
 * entries implicit orders by position (page: header 0, header text 1, help 2, tip 3, saver group 4, percentage group 5,
 * charging_control 6, charging_speed 7, footer 8; saver group: battery usage 0, battery saver 1, battery manager 2)
 * and sorts equal orders by title, so order 7 gives: Bypass in games, Bypass now, Charging speed, Cool charging.
 * Summaries of the charging entries are always two lines (description / live status): constant height.
 */
public class SettingsEntries extends EntriesProvider {
    static final String CATEGORY_BATTERY = "com.android.settings.category.ia.battery";
    static final String GROUP_SAVER = "power_usage_summary_category";
    // keys are also used to highlight the entry when a tile is long-pressed (TilePrefs)
    static final String KEY_PERF = "devicecontrol_perf_mode", KEY_GAME = "devicecontrol_game_bypass",
            KEY_NOW = "devicecontrol_bypass_now", KEY_COOL = "devicecontrol_cool";
    static final String AUTHORITY = "io.github.xinyuwuu.annibale.control.settings";
    static final String[] STATUS_KEYS = {KEY_GAME, KEY_NOW};

    @Override
    protected List<? extends EntryController> createEntryControllers() {
        Context c = getContext();
        return Arrays.asList(
                new PropSwitch(c, KEY_PERF, Ctl.PERF, R.string.t_perf, R.string.perf_summary, GROUP_SAVER, 0,
                        PerfTile.class, false),
                new PropSwitch(c, KEY_GAME, Ctl.GAME_BYPASS, R.string.t_game_bypass, R.string.game_bypass_summary,
                        null, 7, null, true),
                new PropSwitch(c, KEY_NOW, Ctl.CHG_PAUSE, R.string.t_bypass_now, R.string.bypass_now_summary,
                        null, 7, BypassNowTile.class, true));
    }

    /** Asks Settings to re-read the live status lines (called on status broadcasts and after switch changes). */
    static void refreshStatus(Context c) {
        for (String k : STATUS_KEYS) {
            // same URI as TileUtils.buildUri (package-private there)
            c.getContentResolver().notifyChange(new Uri.Builder().scheme(ContentResolver.SCHEME_CONTENT)
                    .authority(AUTHORITY).appendPath(EntriesProvider.METHOD_GET_DYNAMIC_SUMMARY).appendPath(k)
                    .build(), null);
        }
    }

    /** Base of our entries: EntryController.MetaData is protected, so the placement helper lives in a subclass. */
    abstract static class DeviceControlEntry extends EntryController {
        /** MetaData has no group-key setter and drops order 0: add both to the bundle Settings reads. */
        static final class PlacedMetaData extends MetaData {
            private final String group;
            private final int order;

            PlacedMetaData(String category, String group, int order) {
                super(category); this.group = group; this.order = order;
            }

            @Override protected Bundle build() {
                Bundle b = super.build();
                b.putInt(TileUtils.META_DATA_KEY_ORDER, order);
                if (group != null) b.putString(TileUtils.META_DATA_PREFERENCE_GROUP_KEY, group);
                return b;
            }
        }
    }

    /** A switch on a boolean system property (store); the owner (power HAL) applies it. */
    static final class PropSwitch extends DeviceControlEntry implements ProviderSwitch, DynamicSummary {
        private final Context ctx;
        private final String key, prop, group;
        private final int title, summary, order;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Class<?> tile;
        private final boolean status;

        PropSwitch(Context ctx, String key, String prop, int title, int summary, String group, int order,
                Class<?> tile, boolean status) {
            this.ctx = ctx; this.key = key; this.prop = prop; this.title = title; this.summary = summary;
            this.group = group; this.order = order; this.tile = tile; this.status = status;
        }

        @Override public String getKey() { return key; }

        @Override protected MetaData getMetaData() {
            // no icon: the other entries on the battery page have none
            return new PlacedMetaData(CATEGORY_BATTERY, group, order).setTitle(title).setSummary(summary);
        }

        @Override public boolean isSwitchChecked() { return Ctl.prop(prop); }

        @Override public boolean onSwitchCheckedChanged(boolean checked) {
            try {
                Ctl.setProp(prop, checked);
                if (ctx != null) {
                    if (tile != null) TileService.requestListeningState(ctx, new ComponentName(ctx, tile));
                    // the HAL publishes the new status within ms; the broadcast refreshes too, this is the fallback
                    h.postDelayed(() -> refreshStatus(ctx), 300);
                }
                return Ctl.prop(prop) == checked;
            } catch (RuntimeException e) {
                android.util.Log.e(BaseTile.TAG, "settings switch " + key + ": write failed", e);
                return false;
            }
        }

        @Override public String getSwitchErrorMessage(boolean attemptedChecked) {
            return "Could not change the setting";
        }

        @Override public String getDynamicSummary() {
            if (ctx == null) return null;
            String base = ctx.getString(summary);
            return status ? base + "\n" + Ctl.bypassStatus(Ctl.prop(prop)) : base;
        }
    }
}

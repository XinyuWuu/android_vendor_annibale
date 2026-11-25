package io.github.xinyuwuu.annibale.control;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

/**
 * Long press on any of our tiles (QS_TILE_PREFERENCES): Cool charging now opens our Cool charging page; the others
 * open Settings > Battery and highlight the matching entry.
 */
public class TilePrefs extends Activity {
    private static final String EXTRA_ARGS_KEY = ":settings:fragment_args_key";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String key = null;
        ComponentName from = getIntent().getParcelableExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName.class);
        String c = from == null ? "" : from.getClassName();
        Intent i;
        if (c.endsWith(".CoolNowTile")) {
            i = new Intent(this, CoolActivity.class);
        } else {
            if (c.endsWith(".PerfTile")) key = SettingsEntries.KEY_PERF;
            else if (c.endsWith(".BypassNowTile")) key = SettingsEntries.KEY_NOW;
            i = new Intent(Intent.ACTION_POWER_USAGE_SUMMARY);
            if (key != null) i.putExtra(EXTRA_ARGS_KEY, key);
        }
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Log.e(BaseTile.TAG, "settings page not found", e);
        }
        finish();
    }
}

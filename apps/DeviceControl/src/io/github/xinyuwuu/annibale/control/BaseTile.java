package io.github.xinyuwuu.annibale.control;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

/**
 * Toggle tile on a store we can read/write directly (no root, no background work).
 * A click writes the store and shows the target state in the same step (no read-back race with the owner); 400 ms
 * later the store is read again and the tile is corrected (with a log line) if the write did not stick.
 */
abstract class BaseTile extends TileService {
    static final String TAG = "DeviceControl";
    private static final long VERIFY_MS = 400;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable verify = this::verifyState;
    private Boolean expected;

    abstract boolean get();
    abstract void set(boolean on);
    String subtitle(boolean on) { return on ? "On" : "Off"; }
    /** Settings entry key of the same switch (SettingsEntries), or null if Settings shows another owner's UI. */
    String settingsKey() { return null; }

    /** Tell an open Settings > Battery page that the switch changed (it observes this URI). */
    private void notifySettings() {
        String k = settingsKey();
        if (k == null) return;
        getContentResolver().notifyChange(
                Uri.parse("content://" + SettingsEntries.AUTHORITY + "/isChecked/" + k), null);
    }

    private void show(boolean on) {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setSubtitle(subtitle(on));
        t.updateTile();
    }

    void update() {
        Tile t = getQsTile();
        if (t == null) return;
        try {
            show(get());
        } catch (RuntimeException e) {
            Log.e(TAG, getClass().getSimpleName() + ": read failed", e);
            t.setState(Tile.STATE_UNAVAILABLE);
            t.setSubtitle("Error");
            t.updateTile();
        }
    }

    @Override public void onStartListening() { update(); }

    @Override public void onStopListening() { h.removeCallbacks(verify); expected = null; }

    @Override public void onClick() {
        Tile t = getQsTile();
        boolean target;
        try {
            // target = opposite of what the user sees (the tile), not of a possibly stale read
            target = t != null ? t.getState() != Tile.STATE_ACTIVE : !get();
            set(target);
            expected = target;
            show(target);
            notifySettings();
        } catch (RuntimeException e) {
            Log.e(TAG, getClass().getSimpleName() + ": write failed", e);
            expected = null;
            update();
            return;
        }
        h.removeCallbacks(verify);
        h.postDelayed(verify, VERIFY_MS);
    }

    private void verifyState() {
        if (expected == null) return;
        try {
            boolean now = get();
            if (now != expected) {
                Log.w(TAG, getClass().getSimpleName() + ": store is " + now + " after writing " + expected);
            }
            show(now);   // redraw also when equal: the subtitle (e.g. clamped charge limit) is fresh now
        } catch (RuntimeException e) {
            Log.e(TAG, getClass().getSimpleName() + ": verify read failed", e);
        }
        expected = null;
    }
}

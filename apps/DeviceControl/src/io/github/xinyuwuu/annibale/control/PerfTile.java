package io.github.xinyuwuu.annibale.control;

/** Performance mode: the power HAL applies the mi_thermald profile (50 = stock Performance, 0 = Balanced; 19 in games). */
public class PerfTile extends BaseTile {
    @Override boolean get() { return Ctl.prop(Ctl.PERF); }
    @Override void set(boolean on) { Ctl.setProp(Ctl.PERF, on); }
    @Override String subtitle(boolean on) { return on ? "Performance" : "Balanced"; }
    @Override String settingsKey() { return SettingsEntries.KEY_PERF; }
}

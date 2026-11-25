package io.github.xinyuwuu.annibale.control;

/** Bypass now: the power HAL votes charging off until switched off (resets on reboot); the charger powers the phone. */
public class BypassNowTile extends BaseTile {
    @Override boolean get() { return Ctl.prop(Ctl.CHG_PAUSE); }
    @Override void set(boolean on) { Ctl.setProp(Ctl.CHG_PAUSE, on); }
    @Override String subtitle(boolean on) {
        if (!on) return "Off";
        switch (Ctl.state(Ctl.BYPASS_STATE)) {
            case "active": return "Battery idle";
            case "wait_charger": return "No charger";
            case "weak": return "Charger too weak";
            case "low": return "Battery below 20 %";
            default: return "On";
        }
    }
    @Override String settingsKey() { return SettingsEntries.KEY_NOW; }
}

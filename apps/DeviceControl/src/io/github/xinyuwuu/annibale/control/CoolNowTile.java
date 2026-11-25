package io.github.xinyuwuu.annibale.control;

/** Cool charging now: the power HAL charges gently until switched off (resets on reboot). */
public class CoolNowTile extends BaseTile {
    @Override boolean get() { return Ctl.prop(Ctl.COOL_NOW); }
    @Override void set(boolean on) { Ctl.setProp(Ctl.COOL_NOW, on); }
    @Override String subtitle(boolean on) {
        if (!on) return "Off";
        switch (Ctl.state(Ctl.COOL_STATE)) {
            case "active": return "Charging gently";
            case "wait_charger": return "No charger";
            default: return "On";
        }
    }
    @Override String settingsKey() { return SettingsEntries.KEY_COOL; }
}

package grami.qol.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One entry of the menu: an optional on/off switch plus a list of settings. */
final class MenuModule {
    final String name;
    BooleanSupplier enabled;
    Consumer<Boolean> setEnabled;
    boolean defEnabled = false;
    final List<Setting> settings = new ArrayList<>();
    boolean open = false;
    float openAnim = 0f, enableAnim = 0f, hover = 0f;

    MenuModule(String name) { this.name = name; }

    MenuModule toggle(BooleanSupplier g, Consumer<Boolean> s) {
        enabled = g;
        setEnabled = s;
        Boolean d = Setting.atDefaults(g::getAsBoolean);
        defEnabled = d != null && d;
        return this;
    }

    MenuModule add(Setting s) { settings.add(s); return this; }

    MenuModule addAll(List<Setting> l) { settings.addAll(l); return this; }

    void resetAll() {
        if (setEnabled != null) setEnabled.accept(defEnabled);
        for (Setting s : settings) s.reset();
    }
}

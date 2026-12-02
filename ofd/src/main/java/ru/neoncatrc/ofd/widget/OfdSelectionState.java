package ru.neoncatrc.ofd.widget;

import java.util.HashSet;
import java.util.Set;

final class OfdSelectionState {
    final Set<Long> selected = new HashSet<>();
    boolean enabled;
    boolean active;

    boolean start() {
        if (!enabled || active) return false;
        active = true;
        return true;
    }

    boolean finish() {
        boolean changed = active || !selected.isEmpty();
        active = false;
        selected.clear();
        return changed;
    }

    boolean setSelected(long key, boolean value) {
        if (!enabled) return false;
        boolean entering = value && !active;
        if (entering) active = true;
        boolean changed = value ? selected.add(key) : selected.remove(key);
        return changed || entering;
    }

    void reconcile(boolean stable, Set<Long> available) {
        if (stable) selected.retainAll(available);
        else selected.clear();
    }
}
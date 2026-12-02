package ru.neoncatrc.ofd.widget;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

final class OfdSelectionDragState {
    private final IntPredicate eligible;
    private final IntPredicate checked;
    private final Map<Integer, Boolean> originals = new HashMap<>();
    private final Set<Integer> applied = new HashSet<>();
    private final boolean target;
    private int last;
    private int direction;
    private boolean started;

    OfdSelectionDragState(int anchor, IntPredicate eligible, IntPredicate checked) {
        this.eligible = eligible;
        this.checked = checked;
        target = !checked.test(anchor);
        originals.put(anchor, target);
        last = anchor;
    }

    Map<Integer, Boolean> moveTo(int position) {
        Map<Integer, Boolean> changes = new LinkedHashMap<>();
        int nextDirection = Integer.compare(position, last);
        if (!started || nextDirection != 0 && direction != 0 && direction != nextDirection) {
            visit(last, changes);
            started = true;
        }
        if (nextDirection == 0) return changes;
        for (int p = last + nextDirection; ; p += nextDirection) {
            visit(p, changes);
            if (p == position) break;
        }
        last = position;
        direction = nextDirection;
        return changes;
    }

    private void visit(int position, Map<Integer, Boolean> changes) {
        if (!eligible.test(position)) return;
        if (!originals.containsKey(position)) originals.put(position, checked.test(position));
        boolean value;
        if (applied.remove(position)) value = originals.get(position);
        else { applied.add(position); value = target; }
        changes.put(position, value);
    }
}
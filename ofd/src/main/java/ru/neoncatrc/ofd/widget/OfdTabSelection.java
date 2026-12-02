package ru.neoncatrc.ofd.widget;

final class OfdTabSelection {
    int count;
    int selected = -1;

    void replace(int size) {
        count = size;
        selected = size == 0 ? -1 : Math.max(0, Math.min(selected, size - 1));
    }

    boolean select(int position) {
        if (position < 0 || position >= count) throw new IndexOutOfBoundsException("Tab " + position);
        if (selected == position) return false;
        selected = position;
        return true;
    }

    int adjacent(int origin, boolean forward) {
        return Math.max(0, Math.min(count - 1, origin + (forward ? 1 : -1)));
    }
}

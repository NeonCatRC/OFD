package ru.neoncatrc.ofd.widget;

import android.view.View;

/**
 * A parent that moves before its scrolling child pulls past its edge: {@link OfdLargeTitleLayout}
 * expands its bar when the list at its top is pulled down, and collapses it when the list at its
 * bottom is pushed up. {@link OfdRecyclerView} asks it before it starts its own overscroll, so the
 * touch goes the nested scrolling way to the parent first, as Flyme's list with the large title.
 */
interface NestedPullParent {
    /** Would the parent take a pull of {@code child} toward its top (or its bottom) now? */
    boolean takesPull(View child, boolean towardTop);
}

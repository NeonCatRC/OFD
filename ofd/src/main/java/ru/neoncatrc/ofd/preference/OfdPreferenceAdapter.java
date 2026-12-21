package ru.neoncatrc.ofd.preference;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreference;
import androidx.preference.SwitchPreferenceCompat;
import androidx.preference.TwoStatePreference;
import androidx.recyclerview.widget.RecyclerView;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdCardRowDrawable;
import ru.neoncatrc.ofd.system.FlymeHaptics;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSwitch;

/**
 * Binds settings rows as Flyme 12 cards (spec: preference.md). A group is a run of OFD rows between
 * group titles; each row gets the place of its piece of the card (HEAD, MIDDLE, FOOT, ALONE) and 8 dp
 * more padding at the card's outer edges. The rows around an inserted, removed or moved row are
 * bound again, so the corners follow. A row with a layout of its own stands outside the cards.
 *
 * <p>Rows take no touches themselves: OfdRecyclerView presses them with Flyme's timings and calls
 * {@link #performRowClick}. A group title without a title is a 16 dp gap; a titled one after a card
 * gets 16 dp more on top.
 */
// PreferenceGroupAdapter is androidx's own class, but the only way from a row to its preference
@SuppressLint("RestrictedApi")
public class OfdPreferenceAdapter extends PreferenceGroupAdapter implements OfdRecyclerView.RowAdapter {
    private static final int[] CARD_ROWS = {R.layout.ofd_preference, R.layout.ofd_preference_single_line,
            R.layout.ofd_preference_app_icon, R.layout.ofd_preference_slider};
    /** a rebind that only moves a row's place in its card: no change animation */
    private static final Object PLACE = new Object();

    private final int mEdge;
    private final int mGroupGap;
    private final AccessibilityDelegateCompat mRowAccessibility = new RowAccessibility();

    public OfdPreferenceAdapter(@NonNull PreferenceGroup group) {
        super(group);
        Resources r = group.getContext().getResources();
        mEdge = r.getDimensionPixelSize(R.dimen.ofd_preference_card_edge);
        mGroupGap = r.getDimensionPixelSize(R.dimen.ofd_preference_group_gap);
        registerAdapterDataObserver(new Neighbours());
    }

    /** A row of the cards: one of the OFD row layouts. A subclass can add its own layouts. */
    protected boolean isCardRow(@Nullable Preference p) {
        if (p == null || p instanceof PreferenceCategory) return false;
        int layout = p.getLayoutResource();
        for (int l : CARD_ROWS) {
            if (l == layout) return true;
        }
        return false;
    }

    @Nullable
    private Preference item(int position) {
        return position >= 0 && position < getItemCount() ? getItem(position) : null;
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        Preference p = getItem(position);
        View row = holder.itemView;
        row.setTag(R.id.ofd_preference_item, p);
        if (p instanceof PreferenceCategory) {
            bindCategory(row, (PreferenceCategory) p, position);
        } else if (isCardRow(p)) {
            bindRow(row, p, position);
        }
    }

    private void bindRow(View row, Preference p, int position) {
        boolean first = !isCardRow(item(position - 1));
        boolean last = !isCardRow(item(position + 1));
        int place = first ? (last ? OfdCardRowDrawable.ALONE : OfdCardRowDrawable.HEAD)
                : (last ? OfdCardRowDrawable.FOOT : OfdCardRowDrawable.MIDDLE);
        // the card is the layout's background; androidx drops it from a row that copies but is not selectable
        Drawable card = (Drawable) row.getTag(R.id.ofd_preference_card);
        if (card == null && row.getBackground() instanceof OfdCardRowDrawable) {
            card = row.getBackground();
            row.setTag(R.id.ofd_preference_card, card);
        }
        if (card != null) {
            if (row.getBackground() != card) row.setBackground(card);
            ((OfdCardRowDrawable) card).setPosition(place);
        }
        int[] base = basePadding(row);
        row.setPaddingRelative(row.getPaddingStart(), base[0] + (first ? mEdge : 0), row.getPaddingEnd(), base[1] + (last ? mEdge : 0));

        View gap = row.findViewById(R.id.ofd_preference_gap);
        if (gap != null) gap.setVisibility(hidesGap(p) ? View.GONE : View.VISIBLE);

        // the list presses the row and clicks it (performRowClick); a clickable row would take the touch
        // itself. A row with copying enabled stays long-clickable and handles its touches as androidx does
        row.setClickable(false);
        ViewCompat.setAccessibilityDelegate(row, mRowAccessibility);
    }

    /** A switch row has no gap before the switch, unless OfdSwitchPreference asks for it. */
    private static boolean hidesGap(Preference p) {
        if (p instanceof OfdSwitchPreference) return !((OfdSwitchPreference) p).isShowDivider();
        return p instanceof SwitchPreferenceCompat || p instanceof SwitchPreference;
    }

    private void bindCategory(View row, PreferenceCategory c, int position) {
        // a group title with a layout of its own keeps it as it is. By the layout, not the row's id:
        // Preference.onBindViewHolder has just set the id to the preference's own view id
        if (c.getLayoutResource() != R.layout.ofd_preference_category) return;
        int[] base = basePadding(row);
        boolean titled = !TextUtils.isEmpty(c.getTitle());
        int own = c instanceof OfdPreferenceCategory ? ((OfdPreferenceCategory) c).getTopPadding() : 0;
        int top;
        if (own > 0) {
            top = own;
        } else if (titled) {
            top = base[0] + (isCardRow(item(position - 1)) ? mGroupGap : 0);
        } else {
            top = mGroupGap;
        }
        row.setPaddingRelative(row.getPaddingStart(), top, row.getPaddingEnd(), titled ? base[1] : 0);
    }

    /** The layout's own top and bottom padding, kept before the first change. */
    private static int[] basePadding(View row) {
        int[] base = (int[]) row.getTag(R.id.ofd_preference_padding);
        if (base == null) {
            base = new int[]{row.getPaddingTop(), row.getPaddingBottom()};
            row.setTag(R.id.ofd_preference_padding, base);
        }
        return base;
    }

    // ------------------------------------------------------------------ the list's taps

    /** A row takes a press and a click unless it is disabled, not selectable, or a group title. */
    @Override
    public boolean isEnabled(int position) {
        Preference p = item(position);
        return p != null && !(p instanceof PreferenceCategory) && p.isEnabled() && p.isSelectable();
    }

    /** The row's click, from the list: the preference runs it; a switch that flipped ticks, as Flyme's row does. */
    public void performRowClick(@NonNull View row, int position) {
        Preference p = item(position);
        boolean was = p instanceof TwoStatePreference && ((TwoStatePreference) p).isChecked();
        // the preference's own listener, without a second click sound and accessibility event
        row.callOnClick();
        if (p instanceof TwoStatePreference && ((TwoStatePreference) p).isChecked() != was) {
            View widget = switchWidget(row);
            if (widget instanceof OfdSwitch) FlymeHaptics.toggle(widget, !was);
        }
    }

    @Nullable
    private static View switchWidget(View row) {
        View w = row.findViewById(androidx.preference.R.id.switchWidget);
        return w != null ? w : row.findViewById(android.R.id.switch_widget);
    }

    // ------------------------------------------------------------------ neighbours

    private void rebind(int position) {
        if (position >= 0 && position < getItemCount()) notifyItemChanged(position, PLACE);
    }

    /** The rows next to a change get their new place in the card. */
    private final class Neighbours extends RecyclerView.AdapterDataObserver {
        @Override
        public void onItemRangeInserted(int start, int count) {
            rebind(start - 1);
            rebind(start + count);
        }

        @Override
        public void onItemRangeRemoved(int start, int count) {
            rebind(start - 1);
            rebind(start);
        }

        @Override
        public void onItemRangeMoved(int from, int to, int count) {
            rebind(from - 1);
            rebind(from);
            rebind(to - 1);
            rebind(to);
            rebind(to + count);
        }
    }

    // ------------------------------------------------------------------ accessibility

    /** A row with a switch or a check box is read as one: its role, its state, its title and summary. */
    private static final class RowAccessibility extends AccessibilityDelegateCompat {
        @Override
        public void onInitializeAccessibilityNodeInfo(@NonNull View host, @NonNull AccessibilityNodeInfoCompat info) {
            super.onInitializeAccessibilityNodeInfo(host, info);
            Object p = host.getTag(R.id.ofd_preference_item);
            if (!(p instanceof TwoStatePreference)) return;
            TwoStatePreference t = (TwoStatePreference) p;
            CharSequence state = null;
            if (p instanceof SwitchPreferenceCompat) {
                SwitchPreferenceCompat s = (SwitchPreferenceCompat) p;
                state = t.isChecked() ? s.getSwitchTextOn() : s.getSwitchTextOff();
            } else if (p instanceof SwitchPreference) {
                SwitchPreference s = (SwitchPreference) p;
                state = t.isChecked() ? s.getSwitchTextOn() : s.getSwitchTextOff();
            }
            boolean toggle = p instanceof SwitchPreferenceCompat || p instanceof SwitchPreference;
            info.setClassName(toggle ? "android.widget.Switch" : "android.widget.CheckBox");
            info.setCheckable(true);
            info.setChecked(t.isChecked());
            if (!TextUtils.isEmpty(state)) info.setStateDescription(state);
        }
    }
}

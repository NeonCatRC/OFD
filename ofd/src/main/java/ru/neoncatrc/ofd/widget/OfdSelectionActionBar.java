package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import ru.neoncatrc.ofd.R;

/** Equal-width contextual actions. Place above the navigation-bar inset. */
public class OfdSelectionActionBar extends LinearLayout {
    private final SparseArray<TextView> actions = new SparseArray<>();

    public OfdSelectionActionBar(Context context) { this(context, null); }

    public OfdSelectionActionBar(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.ofd_selection_action_height));
        OfdSelectionBar.applySurface(this);
    }

    public void addAction(int id, CharSequence title, @Nullable Drawable icon,
            @Nullable OnClickListener listener) {
        if (actions.get(id) != null) throw new IllegalArgumentException("Duplicate action id");
        TextView button = OfdSelectionBar.label(getContext(), icon == null
                ? R.style.TextAppearance_Ofd_SelectionAction : R.style.TextAppearance_Ofd_Label_Mini);
        button.setId(id);
        button.setText(title);
        button.setContentDescription(title);
        button.setMinHeight(getResources().getDimensionPixelSize(R.dimen.ofd_selection_action_height));
        if (icon != null) {
            Drawable drawable = icon.mutate();
            int size = getResources().getDimensionPixelSize(R.dimen.ofd_selection_icon_size);
            drawable.setBounds(0, 0, size, size);
            drawable.setTintList(button.getTextColors());
            button.setCompoundDrawables(null, drawable, null, null);
            button.setCompoundDrawablePadding(getResources().getDimensionPixelSize(R.dimen.ofd_selection_icon_gap));
        }
        button.setOnClickListener(listener);
        actions.put(id, button);
        addView(button, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
    }

    public void setActionEnabled(int id, boolean enabled) {
        TextView action = actions.get(id);
        if (action == null) throw new IllegalArgumentException("Unknown action id");
        action.setEnabled(enabled);
    }

    public void clearActions() {
        actions.clear();
        removeAllViews();
    }
}

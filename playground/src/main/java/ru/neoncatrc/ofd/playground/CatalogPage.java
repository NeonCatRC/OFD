package ru.neoncatrc.ofd.playground;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.core.widget.NestedScrollView;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdCardRowDrawable;
import ru.neoncatrc.ofd.widget.OfdLargeTitleLayout;
import ru.neoncatrc.ofd.widget.OfdSwitch;
import ru.neoncatrc.ofd.widget.OfdToolbar;

/** Shared chrome for the interactive catalogue. cmp_* routes deliberately bypass it. */
final class CatalogPage {
    final MainActivity activity;
    final String id;
    final LinearLayout body;
    final OfdToolbar toolbar;
    final NestedScrollView scroll;
    private View root;
    private View anchor;
    private BooleanSupplier back;
    private final ArrayList<Runnable> cleanup = new ArrayList<>();
    private final int margin;

    CatalogPage(MainActivity activity, String id, String title) {
        this.activity = activity;
        this.id = id;
        activity.setTitle(title);
        boolean home = id.equals("home");
        boolean comparing = id.equals("compare");
        margin = home || comparing || id.equals("diag") ? 0 : dp(20);
        toolbar = new OfdToolbar(activity);
        toolbar.setId(ru.neoncatrc.ofd.playground.R.id.pg_catalog_toolbar);
        toolbar.setTitle(title);
        if (!home) {
            toolbar.setNavigationBack();
            toolbar.setNavigationOnClickListener(v -> activity.onBackPressed());
        }
        if (!comparing) {
            toolbar.getMenu().add(0, 1, 0, home ? "Сравнить" : "Flyme")
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            toolbar.setOnMenuItemClickListener(item -> {
                if (home) open("compare");
                else ReferenceApp.open(activity, id);
                return true;
            });
        }
        body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(margin, 0, margin, dp(32));
        body.setClipToPadding(false);
        scroll = new NestedScrollView(activity);
        scroll.setId(ru.neoncatrc.ofd.playground.R.id.pg_catalog_scroll);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(body, new ViewGroup.LayoutParams(-1, -2));
        if (PlaygroundApp.large(activity)) {
            OfdLargeTitleLayout large = new OfdLargeTitleLayout(activity);
            large.setId(ru.neoncatrc.ofd.playground.R.id.pg_catalog_header);
            large.addView(toolbar);
            large.addView(scroll);
            root = large;
        } else {
            LinearLayout column = new LinearLayout(activity);
            column.setOrientation(LinearLayout.VERTICAL);
            column.addView(toolbar, new LinearLayout.LayoutParams(-1, -2));
            column.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            root = column;
        }
        root.setFitsSystemWindows(true);
    }

    int dp(int value) { return ComparePages.dp(activity, value); }
    View view() { return root; }
    void replace(View content) { root = content; }
    void replaceScroll(View content) {
        ViewGroup host = (ViewGroup) scroll.getParent();
        ViewGroup.LayoutParams params = scroll.getLayoutParams();
        host.removeView(scroll);
        host.addView(content, params);
    }
    void onBack(BooleanSupplier handler) { back = handler; }
    boolean back() { return back != null && back.getAsBoolean(); }
    void onStop(Runnable action) { cleanup.add(action); }
    void stop() { for (Runnable action : cleanup) action.run(); }
    View lastAnchor() { return anchor == null ? toolbar : anchor; }

    void open(String route) {
        activity.startActivity(new Intent(activity, MainActivity.class).putExtra("open", route));
    }

    void section(String text) {
        if (margin != 0) {
            TextView title = new TextView(activity);
            title.setTextAppearance(R.style.TextAppearance_Ofd_Label_Medium_Secondary);
            title.setText(text);
            title.setPaddingRelative(dp(8), dp(24), 0, dp(4));
            ViewCompat.setAccessibilityHeading(title, true);
            body.addView(title, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        View header = activity.getLayoutInflater().inflate(R.layout.ofd_preference_category, body, false);
        TextView title = header.findViewById(android.R.id.title);
        title.setText(text);
        ViewCompat.setAccessibilityHeading(title, true);
        fullWidth(header);
    }

    void note(String text) {
        TextView label = label(text);
        int side = Math.max(0, dp(32) - margin);
        label.setPadding(side, dp(12), side, dp(8));
        body.addView(label, new LinearLayout.LayoutParams(-1, -2));
    }

    private TextView label(String text) {
        TextView label = new TextView(activity);
        label.setTextAppearance(R.style.TextAppearance_Ofd_Body_Mini_Secondary);
        label.setText(text);
        return label;
    }

    void copy(String text) {
        activity.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("OFD", text));
        if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(activity, "Скопировано", Toast.LENGTH_SHORT).show();
    }

    void sample(String label, View content) {
        LinearLayout card = new SampleCard(activity, label);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(12), dp(20), dp(20));
        GradientDrawable surface = new GradientDrawable();
        surface.setCornerRadius(activity.getResources().getDimension(R.dimen.ofd_sys_radius_large));
        surface.setColor(ComparePages.attrColor(activity, R.attr.ofdColorSurfaceContainerLowest));
        card.setBackground(surface);
        TextView caption = label(label);
        caption.setPadding(0, 0, 0, dp(8));
        caption.setOnLongClickListener(v -> { copy(label); return true; });
        card.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        if (content.getLayoutParams() == null) card.addView(content, new LinearLayout.LayoutParams(-1, -2));
        else card.addView(content);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(8);
        card.setSaveFromParentEnabled(false);
        body.addView(card, params);
    }

    void link(String title, String summary, String route) {
        action(title, summary, () -> open(route));
    }

    void action(String title, String summary, Runnable action) {
        value(title, summary, null, 0, action);
    }

    void value(String title, String summary, String value, int color, Runnable action) {
        View row = row(title, summary);
        LinearLayout end = row.findViewById(android.R.id.widget_frame);
        end.setOrientation(LinearLayout.HORIZONTAL);
        end.setGravity(Gravity.CENTER_VERTICAL);
        if (value != null) {
            TextView current = label(value);
            current.setId(ru.neoncatrc.ofd.playground.R.id.pg_current_value);
            current.setTextAppearance(R.style.TextAppearance_Ofd_Body_Small_Secondary);
            int screen = activity.getResources().getConfiguration().screenWidthDp;
            current.setMaxWidth(dp(Math.min(160, Math.max(84, screen - 200))) + dp(4));
            current.setMaxLines(2);
            current.setEllipsize(android.text.TextUtils.TruncateAt.END);
            current.setPaddingRelative(0, 0, dp(4), 0);
            end.addView(current, new LinearLayout.LayoutParams(-2, -2));
        }
        if (color != 0) {
            View dot = new View(activity);
            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(color);
            dot.setBackground(swatch);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(20), dp(20));
            params.setMarginEnd(dp(4));
            end.addView(dot, params);
        }
        if (action != null) {
            activity.getLayoutInflater().inflate(R.layout.ofd_preference_widget_arrow, end, true);
            row.setOnClickListener(v -> {
                anchor = v;
                PlaygroundLog.run(activity, title, action);
            });
        }
    }

    OfdSwitch toggle(String title, String summary, boolean selected, CompoundButton.OnCheckedChangeListener listener) {
        View row = row(title, summary);
        ViewGroup end = row.findViewById(android.R.id.widget_frame);
        activity.getLayoutInflater().inflate(R.layout.ofd_preference_widget_switch, end, true);
        OfdSwitch control = (OfdSwitch) end.getChildAt(0);
        control.setChecked(selected, false);
        control.setOnCheckedChangeListener((button, on) ->
                PlaygroundLog.run(activity, title, () -> listener.onCheckedChanged(button, on)));
        row.setOnClickListener(v -> control.toggle());
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(control.isChecked());
            }
        });
        return control;
    }

    private void fullWidth(View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(-margin, 0, -margin, 0);
        body.addView(v, lp);
    }

    // Only the two neighbouring rows change shape when appending to a card.
    private View row(String title, String summary) {
        View row = activity.getLayoutInflater().inflate(R.layout.ofd_preference, body, false);
        row.setSaveFromParentEnabled(false);
        row.findViewById(android.R.id.icon_frame).setVisibility(View.GONE);
        ((TextView) row.findViewById(android.R.id.title)).setText(title);
        TextView subtitle = row.findViewById(android.R.id.summary);
        subtitle.setText(summary);
        if (summary == null || summary.isEmpty()) subtitle.setVisibility(View.GONE);
        View previous = body.getChildAt(body.getChildCount() - 1);
        boolean joined = previous != null && previous.getId() == R.id.ofd_preference_row;
        if (joined) {
            OfdCardRowDrawable drawable = (OfdCardRowDrawable) previous.getBackground();
            drawable.setPosition(drawable.getPosition() == OfdCardRowDrawable.ALONE
                    ? OfdCardRowDrawable.HEAD : OfdCardRowDrawable.MIDDLE);
            previous.setPaddingRelative(previous.getPaddingStart(), previous.getPaddingTop(),
                    previous.getPaddingEnd(), dp(16));
        }
        ((OfdCardRowDrawable) row.getBackground()).setPosition(joined
                ? OfdCardRowDrawable.FOOT : OfdCardRowDrawable.ALONE);
        row.setPaddingRelative(dp(32), dp(joined ? 16 : 24), dp(32), dp(24));
        fullWidth(row);
        return row;
    }
}

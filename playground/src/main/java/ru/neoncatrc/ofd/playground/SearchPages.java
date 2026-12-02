package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSearchEditText;

final class SearchPages {
    private static final String[] APPS = {"Calculator", "Calendar", "Camera", "Clock", "Contacts",
            "Files", "Gallery", "Mail", "Maps", "Music", "Notes", "Settings", "Погода"};

    static View build(Activity a, boolean filled) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setFocusableInTouchMode(true);
        root.addView(text(a, "Приложения", 56));
        OfdSearchView search = new OfdSearchView(a);
        OfdSearchEditText edit = search.getEditText();
        search.setId(ru.neoncatrc.ofd.playground.R.id.pg_search);
        edit.setHint("Поиск приложений");
        edit.setContentDescription("Поиск приложений");
        edit.setSaveEnabled(true);
        edit.setFreezesText(true);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.leftMargin = searchParams.rightMargin = dp(a, 16);
        root.addView(search, searchParams);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout results = new LinearLayout(a);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Runnable filter = () -> {
            results.removeAllViews();
            String query = edit.getText().toString().trim().toLowerCase(Locale.ROOT);
            for (String app : APPS) {
                if (app.toLowerCase(Locale.ROOT).contains(query)) results.addView(text(a, app, 56));
            }
            if (results.getChildCount() == 0) results.addView(text(a, "Приложения не найдены", 96));

        };
        edit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        edit.setOnEditorActionListener((v, action, event) -> {
            if (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN) return true;
            if (action == EditorInfo.IME_ACTION_SEARCH || (event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP)) {
                filter.run();
                edit.showIme(false);
                return true;
            }
            return false;
        });
        if (filled) edit.setText("ca");
        filter.run();
        root.requestFocus();
        if (a.getIntent().getBooleanExtra("searchProbe", false)) root.post(() -> {
            edit.requestFocus();
            edit.setText("");
            android.view.inputmethod.InputConnection input = edit.onCreateInputConnection(new EditorInfo());
            android.util.Log.i("OFDSearchProbe", "empty=" + edit.isInputComplete());
            if (input == null) {
                android.util.Log.e("OFDSearchProbe", "inputConnection=null");
                return;
            }
            boolean composing = input.setComposingText("ПоГ", 1);
            android.util.Log.i("OFDSearchProbe", "setComposingText=" + composing + " complete=" + edit.isInputComplete() + " query=" + edit.getText());
            boolean finished = input.finishComposingText();
            android.util.Log.i("OFDSearchProbe", "finishComposingText=" + finished + " complete=" + edit.isInputComplete() + " query=" + edit.getText());
        });
        return root;
    }

    private static TextView text(Activity a, String value, int height) {
        TextView text = new TextView(a);
        text.setText(value);
        text.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
        text.setTextColor(ComparePages.attrColor(a, R.attr.ofdColorOnSurface));
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(dp(a, 32), 0, dp(a, 32), 0);
        text.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, height)));
        return text;
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }
}
package ru.neoncatrc.ofd.playground;

import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.FrameLayout;
import androidx.preference.EditTextPreference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowToast;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class DialogInputRegressionTest {
    @Test @Config(qualifiers = "w400dp-h800dp-560dpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void dialogUnderlineFillsTheFieldWithoutPlatformInsets() {
        try (ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdDialogEditText editor = new OfdDialogEditText(activity.get());
            assertEquals(0, editor.getPaddingTop());
            assertEquals(0, editor.getPaddingStart());
            assertEquals(0, editor.getPaddingEnd());
            assertEquals(28, editor.getPaddingBottom());
            Drawable line = editor.getBackground();
            line.setState(new int[]{android.R.attr.state_enabled, android.R.attr.state_focused});
            line.setBounds(0, 0, 300, 103);
            Bitmap bitmap = Bitmap.createBitmap(300, 103, Bitmap.Config.ARGB_8888);
            line.draw(new Canvas(bitmap));
            int accent = activity.get().getColor(ru.neoncatrc.ofd.R.color.ofd_sys_color_primary_blue);
            assertEquals(accent, bitmap.getPixel(0, 102));
            assertEquals(accent, bitmap.getPixel(299, 99));
            assertEquals(Color.TRANSPARENT, bitmap.getPixel(150, 98));
        }
    }

    @Test public void initialKeyboardVisibilityCanBeDisabledWithoutBlockingTextInput() {
        try (ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            for (boolean open : new boolean[]{true, false}) {
                OfdDialogEditText editor = new OfdDialogEditText(activity.get());
                OfdAlertDialog dialog = new OfdAlertDialog.Builder(activity.get()).setView(editor).create();
                dialog.setAutoShowSoftInput(open);
                dialog.show();
                WindowManager.LayoutParams window = dialog.getWindow().getAttributes();
                assertEquals(open ? WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                                : WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN,
                        window.softInputMode & WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE);
                assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
                        window.softInputMode & WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST);
                assertEquals(0, window.flags & WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
                assertTrue(editor.onCreateInputConnection(new EditorInfo()).commitText("OK", 1));
                assertEquals("OK", editor.getText().toString());
                dialog.dismiss();
            }
        }
    }

    @Test public void inputLayoutAndInflatedViewUseTheSameSpacingAnimationAndIme() {
        try (ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            // The bare platform preference layout is only a placeholder with no EditText.
            ContextThemeWrapper settings = new ContextThemeWrapper(activity.get(),
                    ru.neoncatrc.ofd.R.style.ThemeOverlay_Ofd_Preference);
            int layout = new EditTextPreference(settings).getDialogLayoutResource();
            View field = LayoutInflater.from(activity.get()).inflate(layout, new FrameLayout(activity.get()), false);
            assertTrue(field.findViewById(android.R.id.edit) instanceof EditText);
            OfdAlertDialog direct = new OfdAlertDialog.Builder(activity.get()).setTitle("Edit")
                    .setView(field).setPositiveButton("OK", null).show();
            int spacing = direct.findViewById(ru.neoncatrc.ofd.R.id.ofd_alert_space2).getLayoutParams().height;
            int animation = direct.getWindow().getAttributes().windowAnimations;
            direct.dismiss();

            OfdAlertDialog resource = new OfdAlertDialog.Builder(activity.get()).setTitle("Edit")
                    .setView(layout).setPositiveButton("OK", null).show();
            assertEquals(spacing, resource.findViewById(ru.neoncatrc.ofd.R.id.ofd_alert_space2).getLayoutParams().height);
            WindowManager.LayoutParams window = resource.getWindow().getAttributes();
            assertEquals(animation, window.windowAnimations);
            assertEquals(0, window.flags & WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            assertTrue(resource.findViewById(android.R.id.edit).hasFocus());
            resource.dismiss();
        }
    }

    @Test public void inputAcceptsImeTextAndOnlyPositiveReportsTheEditedValue() {
        try (ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            for (int button : new int[]{DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE}) {
                OfdAlertDialog dialog = DialogPages.build(activity.get(), "cmp_dialog_input");
                dialog.show();
                EditText editor = dialog.findViewById(android.R.id.edit);
                assertTrue(editor instanceof OfdDialogEditText);
                assertEquals("Новое имя", editor.getHint().toString());
                assertTrue(editor.hasFocus());
                editor.selectAll();
                InputConnection connection = editor.onCreateInputConnection(new EditorInfo());
                assertNotNull(connection);
                assertTrue(connection.commitText("Заметки 42", 1));
                assertEquals("Заметки 42", editor.getText().toString());
                dialog.getButton(button).performClick();
                assertFalse(dialog.isShowing());
                assertEquals(button == DialogInterface.BUTTON_POSITIVE
                        ? "Сохранено: Заметки 42" : "Отменено: Журнал", ShadowToast.getTextOfLatestToast());
            }
        }
    }

    @Test public void customEditorSettingsSurviveDialogAttachment() {
        try (ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdDialogEditText editor = new OfdDialogEditText(activity.get());
            editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            editor.setSingleLine(false);
            editor.setText("First\nSecond");
            editor.setSelection(1, 4);
            editor.setHint("Custom hint");
            editor.setTextColor(Color.MAGENTA);
            ColorDrawable background = new ColorDrawable(Color.YELLOW);
            editor.setBackground(background);
            OfdAlertDialog dialog = new OfdAlertDialog.Builder(activity.get())
                    .setView(editor).setPositiveButton("OK", null).create();
            dialog.show();
            assertSame(background, editor.getBackground());
            assertEquals(Color.MAGENTA, editor.getCurrentTextColor());
            assertEquals("Custom hint", editor.getHint().toString());
            assertEquals(1, editor.getSelectionStart());
            assertEquals(4, editor.getSelectionEnd());
            assertTrue((editor.getInputType() & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0);
            EditorInfo info = new EditorInfo();
            InputConnection connection = editor.onCreateInputConnection(info);
            assertNotNull(connection);
            connection.commitText("X", 1);
            assertEquals("FXt\nSecond", editor.getText().toString());
            editor.setSingleLine(true);
            assertEquals(0, editor.getInputType() & InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            dialog.dismiss();
        }
    }
}

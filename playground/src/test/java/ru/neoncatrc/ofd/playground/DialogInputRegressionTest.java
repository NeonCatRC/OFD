package ru.neoncatrc.ofd.playground;

import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class DialogInputRegressionTest {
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

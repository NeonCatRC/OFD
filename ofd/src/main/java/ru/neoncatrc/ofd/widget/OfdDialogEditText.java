package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;

/** Ordinary editable text with the dialog typography; cursor, IME and selection remain native. */
@SuppressLint("AppCompatCustomView")
public class OfdDialogEditText extends EditText {
    public OfdDialogEditText(@NonNull Context context) {
        this(context, null);
    }

    public OfdDialogEditText(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public OfdDialogEditText(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_DialogEditText);
    }

    public OfdDialogEditText(@NonNull Context context, @Nullable AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }
}

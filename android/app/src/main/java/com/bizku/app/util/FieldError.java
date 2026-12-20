package com.bizku.app.util;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.bizku.app.R;

/** Menandai kolom isian yang salah: garis merah + pesan kecil di bawahnya. */
public final class FieldError {

    private FieldError() {
    }

    public static void show(View row, TextView msg, String text) {
        row.setBackgroundResource(R.drawable.bg_field_error);
        msg.setText(text);
        msg.setVisibility(View.VISIBLE);
    }

    public static void clear(View row, TextView msg) {
        row.setBackgroundResource(R.drawable.bg_field);
        msg.setVisibility(View.GONE);
    }

    /** Hapus tanda salah begitu pengguna mulai mengetik lagi. */
    public static void clearOnType(EditText et, final Runnable onType) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                onType.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}

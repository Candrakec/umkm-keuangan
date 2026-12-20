package com.bizku.app.util;

import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.widget.EditText;

/**
 * Memformat isian nominal saat diketik dengan titik ribuan, misalnya
 * 1500000 menjadi 1.500.000, supaya pengguna langsung tahu jumlah ratusan, ribuan, dan jutanya.
 * Ambil angka aslinya dengan {@link DateField#parseAmount(String)}.
 */
public class MoneyTextWatcher implements TextWatcher {

    private final EditText et;
    private boolean busy = false;

    private MoneyTextWatcher(EditText et) {
        this.et = et;
    }

    /** Pasang ke sebuah EditText nominal (maksimal 13 digit). */
    public static void attach(EditText et) {
        // inputType="number" menolak karakter titik, jadi titik harus diizinkan dulu.
        et.setKeyListener(DigitsKeyListener.getInstance("0123456789."));
        // Keyboard yang muncul tetap keyboard angka.
        et.setRawInputType(InputType.TYPE_CLASS_NUMBER);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(17)});
        et.addTextChangedListener(new MoneyTextWatcher(et));
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (busy) return;
        busy = true;
        try {
            String raw = s.toString();
            int cursor = Math.min(et.getSelectionStart() < 0 ? raw.length() : et.getSelectionStart(), raw.length());

            int digitsBeforeCursor = 0;
            for (int i = 0; i < cursor; i++) {
                if (Character.isDigit(raw.charAt(i))) digitsBeforeCursor++;
            }

            String digits = raw.replaceAll("[^0-9]", "");
            digits = digits.replaceFirst("^0+(?=\\d)", "");
            String formatted = group(digits);

            if (!formatted.equals(raw)) {
                s.replace(0, s.length(), formatted);
            }

            int pos = 0, seen = 0;
            while (pos < formatted.length() && seen < digitsBeforeCursor) {
                if (Character.isDigit(formatted.charAt(pos))) seen++;
                pos++;
            }
            et.setSelection(Math.min(pos, et.getText().length()));
        } finally {
            busy = false;
        }
    }

    private static String group(String digits) {
        StringBuilder sb = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) sb.append('.');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }
}

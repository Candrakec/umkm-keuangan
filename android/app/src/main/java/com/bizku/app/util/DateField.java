package com.bizku.app.util;

import android.app.DatePickerDialog;
import android.content.Context;
import android.widget.DatePicker;

import java.util.Calendar;

/** Pemilih tanggal sederhana untuk kolom tanggal pada dialog. */
public final class DateField {

    public interface OnPicked {
        void onPicked(Calendar picked);
    }

    private DateField() {
    }

    public static void pick(Context ctx, Calendar start, final OnPicked cb) {
        new DatePickerDialog(ctx, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int y, int m, int d) {
                Calendar c = Calendar.getInstance();
                c.set(y, m, d);
                cb.onPicked(c);
            }
        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** Parse angka dari isian; 0 jika kosong / tidak valid. */
    public static double parseAmount(String s) {
        try {
            // titik = pemisah ribuan (hasil MoneyTextWatcher), koma = desimal
            return Double.parseDouble(s.trim().replace(".", "").replace(",", "."));
        } catch (Exception e) {
            return 0;
        }
    }
}

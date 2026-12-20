package com.bizku.app.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Fmt {
    private static final Locale ID = new Locale("in", "ID");

    /** 5250000 -> "Rp 5.250.000" */
    /** Huruf pertama menjadi kapital (judul transaksi). */
    public static String capitalize(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.isEmpty()) return t;
        return t.substring(0, 1).toUpperCase(new java.util.Locale("in", "ID")) + t.substring(1);
    }

    public static String rupiah(double v) {
        DecimalFormatSymbols s = new DecimalFormatSymbols(ID);
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        return "Rp " + new DecimalFormat("#,##0", s).format(v);
    }

    /** "2026-06-20" + "14:30" -> "20 Jun 2026 • 14:30" */
    public static String dateTime(String ymd, String time) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd);
            String out = new SimpleDateFormat("dd MMM yyyy", ID).format(d);
            return (time == null || time.isEmpty()) ? out : out + " • " + time;
        } catch (ParseException e) {
            return ymd;
        }
    }

    public static String displayDate(Date d) {
        return new SimpleDateFormat("dd MMM yyyy", ID).format(d);
    }

    public static String apiDate(Date d) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
    }

    /** Singkat sumbu grafik: 6000000 -> "6jt" */
    public static String shortMoney(float v) {
        if (v >= 1_000_000f) return trim(v / 1_000_000f) + "jt";
        if (v >= 1_000f) return trim(v / 1_000f) + "rb";
        return trim(v);
    }

    private static String trim(float f) {
        return f == (long) f ? String.valueOf((long) f) : String.format(Locale.US, "%.1f", f);
    }
}

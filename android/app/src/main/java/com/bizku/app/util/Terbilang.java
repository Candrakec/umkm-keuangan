package com.bizku.app.util;

/** Mengubah angka menjadi ejaan rupiah, misalnya 1500000 menjadi "Satu juta lima ratus ribu rupiah". */
public final class Terbilang {

    private static final String[] SATUAN = {"", "satu", "dua", "tiga", "empat", "lima", "enam",
            "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"};

    private Terbilang() {
    }

    public static String rupiah(long n) {
        if (n <= 0) return "";
        String s = eja(n).trim();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1) + " rupiah";
    }

    private static String eja(long n) {
        if (n < 12) return SATUAN[(int) n];
        if (n < 20) return eja(n - 10) + " belas";
        if (n < 100) return eja(n / 10) + " puluh" + sisa(n % 10);
        if (n < 200) return "seratus" + sisa(n - 100);
        if (n < 1000) return eja(n / 100) + " ratus" + sisa(n % 100);
        if (n < 2000) return "seribu" + sisa(n - 1000);
        if (n < 1000000L) return eja(n / 1000) + " ribu" + sisa(n % 1000);
        if (n < 1000000000L) return eja(n / 1000000L) + " juta" + sisa(n % 1000000L);
        if (n < 1000000000000L) return eja(n / 1000000000L) + " miliar" + sisa(n % 1000000000L);
        return eja(n / 1000000000000L) + " triliun" + sisa(n % 1000000000000L);
    }

    private static String sisa(long n) {
        return n > 0 ? " " + eja(n) : "";
    }
}

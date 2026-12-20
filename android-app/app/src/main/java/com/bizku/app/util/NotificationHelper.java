package com.bizku.app.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.bizku.app.R;
import com.bizku.app.ui.NotificationActivity;

/** Membuat notifikasi HP + mencatatnya ke riwayat saat transaksi, piutang, atau tabungan dicatat. */
public class NotificationHelper {

    private static final String CHANNEL_ID = "bizku_transaksi";

    public static boolean hasPermission(Context c) {
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Dipanggil setelah transaksi berhasil disimpan. Tidak melakukan apa-apa jika notifikasi nonaktif. */
    public static void notifyTransaction(Context ctx, String type, String category, double amount) {
        boolean income = "income".equals(type);
        String title = income ? "Pemasukan ditambahkan" : "Pengeluaran ditambahkan";
        push(ctx, type, title, category, amount);
    }

    /** Dipanggil setelah piutang baru berhasil disimpan. */
    public static void notifyReceivable(Context ctx, String name, double amount) {
        push(ctx, "receivable", "Piutang ditambahkan", name, amount);
    }

    /** Dipanggil setelah pembayaran piutang berhasil dicatat. */
    public static void notifyReceivablePayment(Context ctx, String name, double amount) {
        push(ctx, "receivable_pay", "Pembayaran piutang diterima", name, amount);
    }

    /** Dipanggil setelah setor / tarik tabungan berhasil disimpan. */
    public static void notifySaving(Context ctx, boolean deposit, String label, double amount) {
        push(ctx, deposit ? "saving_deposit" : "saving_withdraw",
                deposit ? "Setoran tabungan" : "Penarikan tabungan", label, amount);
    }

    private static void push(Context ctx, String type, String title, String label, double amount) {
        Context c = ctx.getApplicationContext();
        NotificationStore store = new NotificationStore(c);
        if (!store.isEnabled()) return;

        String message = label + " \u2022 " + Fmt.rupiah(amount);
        store.add(type, title, message);

        if (!hasPermission(c)) return;

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "Transaksi", NotificationManager.IMPORTANCE_DEFAULT));
        }

        Intent open = new Intent(c, NotificationActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(c).notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), b.build());
        } catch (SecurityException ignored) {
        }
    }
}

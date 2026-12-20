package com.bizku.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bizku.app.R;
import com.bizku.app.util.NotificationStore;

import java.util.List;

/** Halaman daftar notifikasi (dibuka dari ikon lonceng di beranda). */
public class NotificationActivity extends AppCompatActivity {

    private NotificationStore store;
    private final NotificationAdapter adapter = new NotificationAdapter();
    private TextView tvEmpty;
    private View btnClear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification);
        store = new NotificationStore(this);

        tvEmpty = findViewById(R.id.tvEmpty);
        btnClear = findViewById(R.id.tvClear);

        RecyclerView rv = findViewById(R.id.rvNotif);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.clearHistory();
                refresh(false);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh(true);
    }

    private void refresh(boolean markRead) {
        List<NotificationStore.Item> list = store.list();
        adapter.setItems(list);
        boolean empty = list.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        btnClear.setVisibility(empty ? View.GONE : View.VISIBLE);
        // Titik "belum dibaca" tetap terlihat pada sesi ini; tandai dibaca saat halaman ditutup.
        if (markRead) store.markAllRead();
    }
}

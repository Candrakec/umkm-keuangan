package com.bizku.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bizku.app.R;
import com.bizku.app.util.NotificationStore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    private final List<NotificationStore.Item> items = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("in", "ID"));

    public void setItems(List<NotificationStore.Item> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        NotificationStore.Item it = items.get(i);
        h.icon.setImageResource(iconFor(it.type));
        h.title.setText(it.title);
        h.message.setText(it.message);
        h.time.setText(fmt.format(new Date(it.time)));
        h.dot.setVisibility(it.read ? View.GONE : View.VISIBLE);
    }

    private static int iconFor(String type) {
        switch (type) {
            case "income":
                return R.drawable.ic_hist_income;
            case "receivable":
                return R.drawable.ic_notif_receivable;
            case "receivable_pay":
                return R.drawable.ic_notif_receivable_pay;
            case "saving_deposit":
                return R.drawable.ic_notif_saving_in;
            case "saving_withdraw":
                return R.drawable.ic_notif_saving_out;
            default:
                return R.drawable.ic_hist_expense;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title, message, time;
        final View dot;

        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.ivNotifIcon);
            title = v.findViewById(R.id.tvNotifTitle);
            message = v.findViewById(R.id.tvNotifMessage);
            time = v.findViewById(R.id.tvNotifTime);
            dot = v.findViewById(R.id.dotUnread);
        }
    }
}

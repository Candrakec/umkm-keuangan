package com.bizku.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bizku.app.R;
import com.bizku.app.model.Receivable;
import com.bizku.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

public class ReceivableAdapter extends RecyclerView.Adapter<ReceivableAdapter.VH> {

    public interface OnItemClick {
        void onClick(Receivable r);
    }

    private final List<Receivable> items = new ArrayList<>();
    private OnItemClick onItemClick;

    public void setOnItemClick(OnItemClick l) {
        this.onItemClick = l;
    }

    public void setItems(List<Receivable> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_receivable, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Receivable r = items.get(position);
        String name = Fmt.capitalize(r.customerName);
        h.tvInitial.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        h.tvName.setText(name);
        h.tvRemaining.setText(Fmt.rupiah(r.remaining));
        if (r.paidAmount > 0) {
            h.tvPaidInfo.setText("Dibayar " + Fmt.rupiah(r.paidAmount) + " dari " + Fmt.rupiah(r.amount));
        } else {
            h.tvPaidInfo.setText("Belum ada pembayaran dari " + Fmt.rupiah(r.amount));
        }
        float pct = r.amount > 0 ? (float) Math.min(1.0, r.paidAmount / r.amount) : 0f;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) h.progressFill.getLayoutParams();
        lp.weight = pct * 100f;
        h.progressFill.setLayoutParams(lp);
        h.progressFill.setBackgroundResource(r.isPaid() ? R.drawable.bg_rcv_fill_paid : R.drawable.bg_rcv_fill);

        if (r.dueDate != null && !r.dueDate.isEmpty()) {
            h.tvDue.setText("Jatuh tempo " + Fmt.dateTime(r.dueDate, null));
        } else {
            h.tvDue.setText("Utang " + Fmt.dateTime(r.trxDate, null));
        }

        if (r.isPaid()) {
            h.tvBadge.setText("Lunas");
            h.tvBadge.setBackgroundResource(R.drawable.bg_badge_paid);
            h.tvBadge.setTextColor(0xFF15803D);
        } else if (r.overdue) {
            h.tvBadge.setText("Terlambat");
            h.tvBadge.setBackgroundResource(R.drawable.bg_badge_overdue);
            h.tvBadge.setTextColor(0xFFDC2626);
        } else {
            h.tvBadge.setText("Belum lunas");
            h.tvBadge.setBackgroundResource(R.drawable.bg_badge_unpaid);
            h.tvBadge.setTextColor(0xFFC2620A);
        }

        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onItemClick != null) onItemClick.onClick(r);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvInitial, tvName, tvDue, tvBadge, tvRemaining, tvPaidInfo;
        final View progressFill;

        VH(@NonNull View v) {
            super(v);
            tvInitial = v.findViewById(R.id.tvInitial);
            tvName = v.findViewById(R.id.tvName);
            tvDue = v.findViewById(R.id.tvDue);
            tvBadge = v.findViewById(R.id.tvBadge);
            tvRemaining = v.findViewById(R.id.tvRemaining);
            tvPaidInfo = v.findViewById(R.id.tvPaidInfo);
            progressFill = v.findViewById(R.id.progressFill);
        }
    }
}

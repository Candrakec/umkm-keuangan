package com.bizku.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bizku.app.R;
import com.bizku.app.model.Transaction;
import com.bizku.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.VH> {

    public interface OnItemClick {
        void onClick(Transaction t);
    }

    private final List<Transaction> items = new ArrayList<>();
    private final int layoutRes;
    private final boolean historyStyle;
    private OnItemClick onItemClick;

    /** Gaya beranda (ikon bulat solid). */
    public TransactionAdapter() {
        this(R.layout.item_transaction, false);
    }

    /** historyStyle = true: tampilkan tanggal saja (gaya halaman Riwayat). Ikon sama dengan beranda. */
    public TransactionAdapter(int layoutRes, boolean historyStyle) {
        this.layoutRes = layoutRes;
        this.historyStyle = historyStyle;
    }

    public void setOnItemClick(OnItemClick l) {
        this.onItemClick = l;
    }

    public void setItems(List<Transaction> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Transaction t = items.get(position);
        h.tvCategory.setText(Fmt.capitalize(t.category));
        h.tvDate.setText(Fmt.dateTime(t.trxDate, t.time));

        // Nominal selalu hitam; jenis dibedakan oleh ikon dan tanda +/-
        h.tvAmount.setTextColor(h.itemView.getContext().getColor(R.color.navy));

        if (historyStyle) {
            // Gaya Riwayat: ikon orang + panah, nominal "+ Rp 150.000" / "-Rp100.000"
            if (t.isIncome()) {
                h.ivType.setImageResource(R.drawable.ic_hist_income);
                h.tvAmount.setText("+ " + Fmt.rupiah(t.amount));
            } else {
                h.ivType.setImageResource(R.drawable.ic_hist_expense);
                h.tvAmount.setText("-" + Fmt.rupiah(t.amount).replace("Rp ", "Rp"));
            }
        } else if (t.isIncome()) {
            h.ivType.setBackgroundResource(R.drawable.bg_circle_green);
            h.ivType.setImageResource(R.drawable.ic_arrow_down);
            h.tvAmount.setText("+ " + Fmt.rupiah(t.amount));
        } else {
            h.ivType.setBackgroundResource(R.drawable.bg_circle_orange);
            h.ivType.setImageResource(R.drawable.ic_arrow_up_right);
            h.tvAmount.setText("- " + Fmt.rupiah(t.amount));
        }

        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onItemClick != null) onItemClick.onClick(t);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivType;
        final TextView tvCategory, tvDate, tvAmount;

        VH(@NonNull View v) {
            super(v);
            ivType = v.findViewById(R.id.ivType);
            tvCategory = v.findViewById(R.id.tvCategory);
            tvDate = v.findViewById(R.id.tvDate);
            tvAmount = v.findViewById(R.id.tvAmount);
        }
    }
}

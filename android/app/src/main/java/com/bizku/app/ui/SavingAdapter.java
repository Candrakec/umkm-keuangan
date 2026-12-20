package com.bizku.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bizku.app.R;
import com.bizku.app.model.Saving;
import com.bizku.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

public class SavingAdapter extends RecyclerView.Adapter<SavingAdapter.VH> {

    public interface OnItemLongClick {
        void onLongClick(Saving s);
    }

    private final List<Saving> items = new ArrayList<>();
    private OnItemLongClick onLongClick;

    public void setOnItemLongClick(OnItemLongClick l) {
        this.onLongClick = l;
    }

    public void setItems(List<Saving> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_saving, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Saving s = items.get(position);
        h.tvTitle.setText(Fmt.capitalize(s.title));
        h.tvDate.setText(Fmt.dateTime(s.svDate, null));
        if (s.isDeposit()) {
            h.ivType.setImageResource(R.drawable.ic_sav_deposit);
            h.tvAmount.setTextColor(0xFF1675E1);
            h.tvAmount.setText("+ " + Fmt.rupiah(s.amount));
        } else {
            h.ivType.setImageResource(R.drawable.ic_sav_withdraw);
            h.tvAmount.setTextColor(0xFFE0731A);
            h.tvAmount.setText("- " + Fmt.rupiah(s.amount));
        }
        h.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (onLongClick != null) onLongClick.onLongClick(s);
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivType;
        final TextView tvTitle, tvDate, tvAmount;

        VH(@NonNull View v) {
            super(v);
            ivType = v.findViewById(R.id.ivType);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvDate = v.findViewById(R.id.tvDate);
            tvAmount = v.findViewById(R.id.tvAmount);
        }
    }
}

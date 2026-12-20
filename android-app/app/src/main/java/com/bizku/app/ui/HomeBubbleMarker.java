package com.bizku.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import android.widget.TextView;

import com.bizku.app.R;
import com.bizku.app.util.Fmt;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

/** Gelembung nilai di titik terakhir grafik beranda (tampilan saja). */
public class HomeBubbleMarker extends MarkerView {
    private final TextView tv;
    private final ImageView tail;
    private final float gap;

    public HomeBubbleMarker(Context context) {
        super(context, R.layout.marker_home);
        tv = findViewById(R.id.tvMarker);
        tail = findViewById(R.id.ivTail);
        gap = 6f * context.getResources().getDisplayMetrics().density;
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        int color = highlight.getDataSetIndex() == 0 ? 0xFF3593F7 : 0xFFF97316;
        tv.setText("Rp " + Fmt.shortMoney(e.getY()));
        if (tv.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) tv.getBackground().mutate()).setColor(color);
        }
        tail.setColorFilter(color);
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), -getHeight() - gap);
    }
}

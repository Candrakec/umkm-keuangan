package com.bizku.app.ui;

import android.content.Context;
import android.widget.ImageView;
import android.widget.TextView;

import com.bizku.app.R;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

/** Gelembung nilai pada grafik laporan: ikon hijau (masuk) / oranye (keluar). */
public class ReportMarker extends MarkerView {
    private final ImageView icon;
    private final TextView text;
    private final float gap;
    private boolean above = true;

    public ReportMarker(Context context) {
        super(context, R.layout.marker_report);
        icon = findViewById(R.id.ivMarkerIcon);
        text = findViewById(R.id.tvMarkerText);
        gap = 8f * context.getResources().getDisplayMetrics().density;
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        boolean income = highlight.getDataSetIndex() == 0;
        icon.setBackgroundResource(income ? R.drawable.bg_circle_report_green : R.drawable.bg_menu_orange);
        icon.setImageResource(income ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up);
        text.setText(ReportActivity.money(e.getY()));

        // nilai yang lebih tinggi di atas titik, yang lebih rendah di bawah titik
        above = true;
        if (getChartView() != null && getChartView().getData() != null) {
            int other = income ? 1 : 0;
            if (other < getChartView().getData().getDataSetCount()) {
                Entry o = getChartView().getData().getDataSetByIndex(other).getEntryForXValue(e.getX(), Float.NaN);
                if (o != null && o.getY() > e.getY()) above = false;
                if (o != null && o.getY() == e.getY() && !income) above = false;
            }
        }
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), above ? -getHeight() - gap : gap);
    }
}

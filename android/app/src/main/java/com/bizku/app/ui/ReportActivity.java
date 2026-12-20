package com.bizku.app.ui;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.core.content.ContextCompat;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.utils.MPPointD;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.DashboardData;
import com.bizku.app.model.Transaction;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.Fmt;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Laporan dihitung dari transaksi yang sudah tersimpan; tidak mengubah proses pencatatan. */
public class ReportActivity extends AppCompatActivity {
    private static final int CREATE_EXCEL_FILE = 7102;
    private static final Locale ID = new Locale("in", "ID");

    private SwipeRefreshLayout swipe;
    private LineChart chart;
    private TextView tvMonthTitle, tvMonthRange, tvIncome, tvExpense, tvLblIncome, tvLblExpense, tvEmpty;
    private View btnNext, cardIncome, cardExpense, pointerIncome, pointerExpense;
    private final ReportAdapter adapter = new ReportAdapter();
    private final List<Transaction> all = new ArrayList<>();
    /** Semua transaksi pada bulan terpilih (dipakai untuk ekspor Excel). */
    private final List<Transaction> filtered = new ArrayList<>();
    private final Calendar month = Calendar.getInstance();
    /** Transaksi pada rentang tanggal yang dipilih saat ekspor. */
    private final List<Transaction> exportList = new ArrayList<>();
    private String typeFilter = "expense";
    private int selectedDay = -1;

    /** 3265000 -> "Rp3.265.000" */
    public static String money(double v) {
        return Fmt.rupiah(v).replace("Rp ", "Rp");
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_report);
        getWindow().setStatusBarColor(getColor(R.color.page_bg));
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        month.set(Calendar.DAY_OF_MONTH, 1);

        swipe = findViewById(R.id.swipeReport);
        chart = findViewById(R.id.chartReport);
        tvMonthTitle = findViewById(R.id.tvMonthTitle);
        tvMonthRange = findViewById(R.id.tvMonthRange);
        tvIncome = findViewById(R.id.tvReportIncome);
        tvExpense = findViewById(R.id.tvReportExpense);
        tvLblIncome = findViewById(R.id.tvLblIncome);
        tvLblExpense = findViewById(R.id.tvLblExpense);
        tvEmpty = findViewById(R.id.tvReportEmpty);
        btnNext = findViewById(R.id.btnNextMonth);
        cardIncome = findViewById(R.id.cardIncome);
        cardExpense = findViewById(R.id.cardExpense);
        pointerIncome = findViewById(R.id.pointerIncome);
        pointerExpense = findViewById(R.id.pointerExpense);

        RecyclerView rv = findViewById(R.id.rvReport);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
        adapter.setOnItemClick(new ReportAdapter.OnItemClick() {
            @Override public void onClick(Transaction t) { showDetail(t); }
        });

        setupChart();

        findViewById(R.id.btnReportBack).setOnClickListener(v -> finish());
        // "<" : pindah ke bulan sebelumnya
        findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            month.add(Calendar.MONTH, -1);
            selectedDay = -1;
            render();
        });
        // ">" : kembali ke bulan berikutnya (hanya tampil saat melihat bulan lampau)
        btnNext.setOnClickListener(v -> {
            month.add(Calendar.MONTH, 1);
            selectedDay = -1;
            render();
        });
        cardIncome.setOnClickListener(v -> { typeFilter = "income"; render(); });
        cardExpense.setOnClickListener(v -> { typeFilter = "expense"; render(); });
        findViewById(R.id.btnExportReport).setOnClickListener(v -> exportExcel());
        swipe.setOnRefreshListener(this::load);
        render();
        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        ApiClient.get(this).transactions(null).enqueue(new Callback<ApiResponse<List<Transaction>>>() {
            @Override public void onResponse(Call<ApiResponse<List<Transaction>>> call, Response<ApiResponse<List<Transaction>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    all.clear();
                    if (response.body().data != null) all.addAll(response.body().data);
                    sortAndRender();
                    swipe.setRefreshing(false);
                } else if (response.code() == 401) {
                    swipe.setRefreshing(false);
                    Toast.makeText(ReportActivity.this, "Sesi berakhir, silakan login kembali", Toast.LENGTH_LONG).show();
                    finish();
                } else if (response.code() == 404 || response.code() == 405) {
                    loadDashboardFallback();
                } else {
                    swipe.setRefreshing(false);
                    Toast.makeText(ReportActivity.this, ApiError.from(response), Toast.LENGTH_LONG).show();
                }
            }
            @Override public void onFailure(Call<ApiResponse<List<Transaction>>> call, Throwable error) {
                swipe.setRefreshing(false);
                Toast.makeText(ReportActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadDashboardFallback() {
        ApiClient.get(this).dashboard("365").enqueue(new Callback<ApiResponse<DashboardData>>() {
            @Override public void onResponse(Call<ApiResponse<DashboardData>> c, Response<ApiResponse<DashboardData>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    all.clear();
                    if (r.body().data.recent != null) all.addAll(r.body().data.recent);
                    sortAndRender();
                } else Toast.makeText(ReportActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
            }
            @Override public void onFailure(Call<ApiResponse<DashboardData>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(ReportActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void sortAndRender() {
        Collections.sort(all, new Comparator<Transaction>() {
            @Override public int compare(Transaction a, Transaction b) {
                String ka = (a.trxDate == null ? "" : a.trxDate) + " " + (a.time == null ? "" : a.time);
                String kb = (b.trxDate == null ? "" : b.trxDate) + " " + (b.time == null ? "" : b.time);
                int c = kb.compareTo(ka);
                return c != 0 ? c : Integer.compare(b.id, a.id);
            }
        });
        render();
    }

    // ---------- Grafik harian ----------
    private void setupChart() {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDragEnabled(false);
        chart.setNoDataText("");
        chart.getAxisRight().setEnabled(false);
        chart.setExtraBottomOffset(8f);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawAxisLine(false);
        x.setDrawGridLines(false);
        x.setGranularity(1f);
        x.setTextColor(getColor(R.color.report_sub));
        x.setTextSize(12f);
        x.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                return String.valueOf(Math.round(value));
            }
        });

        YAxis y = chart.getAxisLeft();
        y.setAxisMinimum(0f);
        y.setDrawLabels(false);
        y.setDrawAxisLine(false);
        y.setGridColor(Color.parseColor("#DCE4F5"));
        y.setLabelCount(4, true);

        ReportMarker marker = new ReportMarker(this);
        marker.setChartView(chart);
        chart.setMarker(marker);
        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override public void onValueSelected(Entry e, Highlight h) {
                selectedDay = Math.round(e.getX());
                highlightDay(selectedDay);
            }
            @Override public void onNothingSelected() { }
        });
    }

    private LineDataSet styleSet(LineDataSet s, String color, int fillRes) {
        int col = Color.parseColor(color);
        s.setColor(col);
        s.setCircleColor(col);
        s.setLineWidth(2.2f);
        s.setCircleRadius(4f);
        s.setCircleHoleRadius(2f);
        s.setCircleHoleColor(Color.WHITE);
        s.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        s.setDrawFilled(true);
        s.setFillDrawable(ContextCompat.getDrawable(this, fillRes));
        s.setDrawValues(false);
        s.setHighLightColor(Color.parseColor("#C5D1EC"));
        s.setDrawHorizontalHighlightIndicator(false);
        return s;
    }

    private void drawChart(int lastDay, double[] inDay, double[] outDay) {
        List<Entry> in = new ArrayList<>();
        List<Entry> out = new ArrayList<>();
        float max = 0f;
        for (int d = 1; d <= lastDay; d++) {
            in.add(new Entry(d, (float) inDay[d]));
            out.add(new Entry(d, (float) outDay[d]));
            max = Math.max(max, (float) Math.max(inDay[d], outDay[d]));
        }
        LineData data = new LineData(
                styleSet(new LineDataSet(in, "Uang Masuk"), "#1FB77E", R.drawable.chart_fill_green),
                styleSet(new LineDataSet(out, "Uang Keluar"), "#F59E2B", R.drawable.chart_fill_orange));
        data.setDrawValues(false);

        XAxis x = chart.getXAxis();
        x.setAxisMinimum(0.6f);
        x.setAxisMaximum(lastDay + 0.4f);
        x.setLabelCount(Math.min(lastDay, 6), false);
        chart.getAxisLeft().setAxisMaximum(max <= 0f ? 100000f : max * 1.3f);
        chart.setData(data);
        chart.invalidate();
        highlightDay(selectedDay > 0 && selectedDay <= lastDay ? selectedDay : lastDay);
    }

    /** Menampilkan gelembung nilai (uang masuk & keluar) pada hari terpilih. */
    private void highlightDay(final int day) {
        chart.post(new Runnable() {
            @Override public void run() {
                LineData d = chart.getData();
                if (d == null) return;
                chart.notifyDataSetChanged();
                List<Highlight> hs = new ArrayList<>();
                for (int i = 0; i < d.getDataSetCount(); i++) {
                    ILineDataSet set = d.getDataSetByIndex(i);
                    Entry e = set.getEntryForXValue(day, Float.NaN);
                    if (e == null) continue;
                    MPPointD p = chart.getTransformer(set.getAxisDependency()).getPixelForValues(e.getX(), e.getY());
                    hs.add(new Highlight(e.getX(), e.getY(), (float) p.x, (float) p.y, i, set.getAxisDependency()));
                }
                chart.highlightValues(hs.toArray(new Highlight[0]));
            }
        });
    }

    // ---------- Tampilan ----------
    private void render() {
        Calendar now = Calendar.getInstance();
        boolean currentMonth = month.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && month.get(Calendar.MONTH) == now.get(Calendar.MONTH);
        int lastDay = currentMonth ? now.get(Calendar.DAY_OF_MONTH) : month.getActualMaximum(Calendar.DAY_OF_MONTH);
        String key = String.format(Locale.US, "%04d-%02d", month.get(Calendar.YEAR), month.get(Calendar.MONTH) + 1);

        filtered.clear();
        List<Transaction> typed = new ArrayList<>();
        double income = 0, expense = 0;
        double[] inDay = new double[lastDay + 1];
        double[] outDay = new double[lastDay + 1];
        boolean wantIncome = "income".equals(typeFilter);
        for (Transaction t : all) {
            if (t.trxDate == null || !t.trxDate.startsWith(key)) continue;
            filtered.add(t);
            if (t.isIncome()) income += t.amount; else expense += t.amount;
            if (t.isIncome() == wantIncome) typed.add(t);
            try {
                int day = Integer.parseInt(t.trxDate.substring(8, 10));
                if (day >= 1 && day <= lastDay) {
                    if (t.isIncome()) inDay[day] += t.amount; else outDay[day] += t.amount;
                }
            } catch (Exception ignored) { }
        }

        // 5 transaksi terbaru untuk jenis yang dipilih (daftar sudah terurut terbaru -> lama)
        adapter.setItems(typed.size() > 5 ? new ArrayList<>(typed.subList(0, 5)) : typed);
        tvEmpty.setVisibility(typed.isEmpty() ? View.VISIBLE : View.GONE);

        tvIncome.setText(money(income));
        tvExpense.setText(money(expense));

        Calendar end = (Calendar) month.clone();
        end.set(Calendar.DAY_OF_MONTH, lastDay);
        tvMonthTitle.setText(new SimpleDateFormat("MMMM", ID).format(month.getTime()));
        tvMonthRange.setText(new SimpleDateFormat("d MMM", ID).format(month.getTime()) + " - "
                + new SimpleDateFormat("d MMM yyyy", ID).format(end.getTime()));
        btnNext.setVisibility(currentMonth ? View.GONE : View.VISIBLE);

        styleTabs(wantIncome);
        drawChart(lastDay, inDay, outDay);
    }

    private void styleTabs(boolean incomeSelected) {
        cardIncome.setBackgroundResource(incomeSelected ? R.drawable.bg_report_tab_on : R.drawable.bg_report_tab_off);
        cardExpense.setBackgroundResource(incomeSelected ? R.drawable.bg_report_tab_off : R.drawable.bg_report_tab_on);
        pointerIncome.setVisibility(incomeSelected ? View.VISIBLE : View.INVISIBLE);
        pointerExpense.setVisibility(incomeSelected ? View.INVISIBLE : View.VISIBLE);
        int on = Color.WHITE;
        int label = getColor(R.color.report_blue);
        int amount = Color.parseColor("#101828");
        tvLblIncome.setTextColor(incomeSelected ? on : label);
        tvIncome.setTextColor(incomeSelected ? on : amount);
        tvLblExpense.setTextColor(incomeSelected ? label : on);
        tvExpense.setTextColor(incomeSelected ? amount : on);
    }

    /** Daftar 5 transaksi terbaru: ikon hijau (masuk) / oranye (keluar). */
    static class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {
        interface OnItemClick { void onClick(Transaction t); }

        private final List<Transaction> items = new ArrayList<>();
        private OnItemClick onItemClick;

        void setOnItemClick(OnItemClick l) { this.onItemClick = l; }

        void setItems(List<Transaction> list) {
            items.clear();
            if (list != null) items.addAll(list);
            notifyDataSetChanged();
        }

        @Override public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report_trx, parent, false));
        }

        @Override public void onBindViewHolder(VH h, int position) {
            final Transaction t = items.get(position);
            boolean income = t.isIncome();
            h.ivType.setBackgroundResource(income ? R.drawable.bg_circle_report_green : R.drawable.bg_menu_orange);
            h.ivType.setImageResource(income ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up);
            h.tvTitle.setText(income ? "Uang Masuk" : "Uang Keluar");
            String date;
            try {
                date = new SimpleDateFormat("d MMM yyyy", ID).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(t.trxDate));
            } catch (Exception e) {
                date = t.trxDate == null ? "" : t.trxDate;
            }
            h.tvDate.setText(date);
            h.tvAmount.setText(money(t.amount));
            h.itemView.setOnClickListener(v -> { if (onItemClick != null) onItemClick.onClick(t); });
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView ivType;
            final TextView tvTitle, tvDate, tvAmount;
            VH(View v) {
                super(v);
                ivType = v.findViewById(R.id.ivType);
                tvTitle = v.findViewById(R.id.tvTitle);
                tvDate = v.findViewById(R.id.tvDate);
                tvAmount = v.findViewById(R.id.tvAmount);
            }
        }
    }

    private void showDetail(Transaction t) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_transaction_detail, null);
        boolean income = t.isIncome();
        ImageView icon = v.findViewById(R.id.ivDIcon);
        icon.setBackgroundResource(income ? R.drawable.bg_circle_green : R.drawable.bg_circle_orange);
        icon.setImageResource(income ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up_right);
        ((TextView) v.findViewById(R.id.tvDAmount)).setText((income ? "+ " : "- ") + Fmt.rupiah(t.amount));
        ((TextView) v.findViewById(R.id.tvDCategory)).setText(Fmt.capitalize(t.category));
        ((TextView) v.findViewById(R.id.tvDType)).setText(income ? "Pemasukan" : "Pengeluaran");
        ((TextView) v.findViewById(R.id.tvDDate)).setText(Fmt.dateTime(t.trxDate, null));
        ((TextView) v.findViewById(R.id.tvDTime)).setText(t.time == null || t.time.trim().isEmpty() ? "-" : t.time);
        ((TextView) v.findViewById(R.id.tvDNote)).setText(t.note == null || t.note.trim().isEmpty() ? "-" : t.note.trim());
        AlertDialog dialog = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnDClose).setOnClickListener(x -> dialog.dismiss());
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }

    /** Tombol Eksport: pilih dulu rentang tanggal (dari - sampai), lalu simpan file Excel. */
    private void exportExcel() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_export_range, null);
        final TextView tvFrom = v.findViewById(R.id.tvExportFrom);
        final TextView tvTo = v.findViewById(R.id.tvExportTo);

        // Bawaan: seluruh bulan yang sedang dilihat (bulan berjalan sampai hari ini)
        Calendar now = Calendar.getInstance();
        boolean currentMonth = month.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && month.get(Calendar.MONTH) == now.get(Calendar.MONTH);
        final Calendar from = (Calendar) month.clone();
        from.set(Calendar.DAY_OF_MONTH, 1);
        final Calendar to = (Calendar) month.clone();
        to.set(Calendar.DAY_OF_MONTH, currentMonth ? now.get(Calendar.DAY_OF_MONTH) : month.getActualMaximum(Calendar.DAY_OF_MONTH));

        tvFrom.setText(Fmt.displayDate(from.getTime()));
        tvTo.setText(Fmt.displayDate(to.getTime()));
        tvFrom.setOnClickListener(x -> pickExportDate(from, tvFrom));
        tvTo.setOnClickListener(x -> pickExportDate(to, tvTo));

        final AlertDialog dialog = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnExportCancel).setOnClickListener(x -> dialog.dismiss());
        v.findViewById(R.id.btnExportOk).setOnClickListener(x -> {
            String start = Fmt.apiDate(from.getTime());
            String end = Fmt.apiDate(to.getTime());
            if (start.compareTo(end) > 0) {
                Toast.makeText(this, "Tanggal awal tidak boleh lebih besar dari tanggal akhir", Toast.LENGTH_LONG).show();
                return;
            }
            exportList.clear();
            for (Transaction t : all) {
                if (t.trxDate == null) continue;
                String d = t.trxDate.length() >= 10 ? t.trxDate.substring(0, 10) : t.trxDate;
                if (d.compareTo(start) >= 0 && d.compareTo(end) <= 0) exportList.add(t);
            }
            if (exportList.isEmpty()) {
                Toast.makeText(this, "Tidak ada transaksi pada rentang tanggal tersebut", Toast.LENGTH_LONG).show();
                return;
            }
            dialog.dismiss();
            startSaveFile(start, end);
        });
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }

    private void pickExportDate(final Calendar target, final TextView label) {
        new DatePickerDialog(this, (picker, y, m, d) -> {
            target.set(y, m, d);
            label.setText(Fmt.displayDate(target.getTime()));
        }, target.get(Calendar.YEAR), target.get(Calendar.MONTH), target.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void startSaveFile(String start, String end) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        intent.putExtra(Intent.EXTRA_TITLE, "Laporan_BizKu_" + start.replace("-", "") + "_" + end.replace("-", "") + ".xlsx");
        startActivityForResult(intent, CREATE_EXCEL_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != CREATE_EXCEL_FILE || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try (OutputStream out = getContentResolver().openOutputStream(uri);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            if (out == null) throw new IllegalStateException("File tidak dapat dibuka");
            addZipEntry(zip, "[Content_Types].xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                    "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                    "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                    "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                    "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                    "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                    "</Types>");
            addZipEntry(zip, "_rels/.rels",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                    "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
                    "</Relationships>");
            addZipEntry(zip, "xl/workbook.xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                    "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
                    "<sheets><sheet name=\"Laporan Keuangan\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            addZipEntry(zip, "xl/_rels/workbook.xml.rels",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                    "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                    "</Relationships>");

            StringBuilder sheet = new StringBuilder();
            sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                    .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            String[] headers = {"No", "Tanggal", "Waktu", "Jenis", "Kategori", "Keterangan", "Nominal"};
            appendTextRow(sheet, 1, headers);
            int row = 2;
            int no = 1;
            for (Transaction t : exportList) {
                sheet.append("<row r=\"").append(row).append("\">");
                appendTextCell(sheet, "A", row, String.valueOf(no++));
                appendTextCell(sheet, "B", row, t.trxDate);
                appendTextCell(sheet, "C", row, t.time);
                appendTextCell(sheet, "D", row, t.isIncome() ? "Pemasukan" : "Pengeluaran");
                appendTextCell(sheet, "E", row, t.category);
                appendTextCell(sheet, "F", row, t.note);
                sheet.append("<c r=\"G").append(row).append("\"><v>")
                        .append(String.format(Locale.US, "%.2f", t.amount)).append("</v></c>");
                sheet.append("</row>");
                row++;
            }
            sheet.append("</sheetData></worksheet>");
            addZipEntry(zip, "xl/worksheets/sheet1.xml", sheet.toString());
            zip.finish();
            Toast.makeText(this, "Laporan Excel berhasil disimpan", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan laporan Excel", Toast.LENGTH_LONG).show();
        }
    }

    /** Menambahkan satu baris teks ke worksheet Excel. */
    private void appendTextRow(StringBuilder xml, int row, String[] values) {
        xml.append("<row r=\"").append(row).append("\">");
        for (int i = 0; i < values.length; i++) {
            appendTextCell(xml, excelColumnName(i + 1), row, values[i]);
        }
        xml.append("</row>");
    }

    /** Mengubah nomor kolom menjadi nama kolom Excel: 1=A, 2=B, dst. */
    private String excelColumnName(int column) {
        StringBuilder name = new StringBuilder();
        while (column > 0) {
            int remainder = (column - 1) % 26;
            name.insert(0, (char) ('A' + remainder));
            column = (column - 1) / 26;
        }
        return name.toString();
    }

    private void appendTextCell(StringBuilder xml, String col, int row, String value) {
        xml.append("<c r=\"").append(col).append(row).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                .append(xmlEscape(value)).append("</t></is></c>");
    }

    private String xmlEscape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private void addZipEntry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

}

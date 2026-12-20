package com.bizku.app.ui;

import android.app.Dialog;
import android.content.DialogInterface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Halaman Riwayat: seluruh pemasukan & pengeluaran (hanya lihat, tidak bisa dihapus).
 * Fitur: cari, filter jenis, pilih bulan, tap untuk lihat detail, tarik untuk refresh.
 */
public class HistoryController {

    private static final Locale ID = new Locale("in", "ID");

    private final AppCompatActivity act;
    private final Runnable onUnauthorized;
    private final SwipeRefreshLayout swipe;
    private final TextView tvEmpty, tvActiveFilter, tvSummaryLabel, tvSummaryAmount;
    private final View rowActive;
    private final EditText etSearch;
    private final TransactionAdapter adapter = new TransactionAdapter(R.layout.item_transaction_history, true);

    private List<Transaction> all = new ArrayList<>();
    private String typeFilter = "all"; // all | income | expense
    private String monthFilter = null; // null = semua waktu, selain itu "yyyy-MM"
    private String query = "";

    public HistoryController(AppCompatActivity act, View root, Runnable onUnauthorized, final Runnable onBack) {
        this.act = act;
        this.onUnauthorized = onUnauthorized;

        swipe = root.findViewById(R.id.swipeHistory);
        tvEmpty = root.findViewById(R.id.tvHistEmpty);
        rowActive = root.findViewById(R.id.rowActive);
        tvActiveFilter = root.findViewById(R.id.tvActiveFilter);
        etSearch = root.findViewById(R.id.etSearch);
        tvSummaryLabel = root.findViewById(R.id.tvSummaryLabel);
        tvSummaryAmount = root.findViewById(R.id.tvSummaryAmount);
        root.findViewById(R.id.rowSummary).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth();
            }
        });

        RecyclerView rv = root.findViewById(R.id.rvHistory);
        rv.setLayoutManager(new LinearLayoutManager(act));
        rv.setAdapter(adapter);
        adapter.setOnItemClick(new TransactionAdapter.OnItemClick() {
            @Override
            public void onClick(Transaction t) {
                showDetail(t);
            }
        });

        root.findViewById(R.id.btnHistBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideKeyboard();
                onBack.run();
            }
        });
        root.findViewById(R.id.btnCalendar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth();
            }
        });
        root.findViewById(R.id.btnFilter).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickType();
            }
        });
        root.findViewById(R.id.tvResetFilter).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                typeFilter = "all";
                monthFilter = null;
                render();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase(ID);
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        etSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent e) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    hideKeyboard();
                    return true;
                }
                return false;
            }
        });

        swipe.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                load();
            }
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) act.getSystemService(AppCompatActivity.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        etSearch.clearFocus();
    }

    // ---------------- Filter ----------------

    private void pickType() {
        final String[] keys = {"all", "income", "expense"};
        String[] labels = {"Semua", "Pemasukan", "Pengeluaran"};
        int checked = 0;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(typeFilter)) checked = i;
        new AlertDialog.Builder(act)
                .setTitle("Filter Jenis")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        typeFilter = keys[which];
                        d.dismiss();
                        render();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void pickMonth() {
        final SimpleDateFormat label = new SimpleDateFormat("MMMM yyyy", ID);
        final String[] names = new String[13];
        final String[] keys = new String[13];
        names[0] = "Semua waktu";
        keys[0] = null;
        int checked = 0;
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        for (int i = 1; i <= 12; i++) {
            names[i] = label.format(c.getTime());
            keys[i] = String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
            if (keys[i].equals(monthFilter)) checked = i;
            c.add(Calendar.MONTH, -1);
        }
        new AlertDialog.Builder(act)
                .setTitle("Pilih Bulan")
                .setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        monthFilter = keys[which];
                        d.dismiss();
                        render();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private boolean matches(Transaction t) {
        if ("income".equals(typeFilter) && !t.isIncome()) return false;
        if ("expense".equals(typeFilter) && t.isIncome()) return false;
        if (monthFilter != null && (t.trxDate == null || !t.trxDate.startsWith(monthFilter))) return false;
        if (!query.isEmpty()) {
            String hay = (nz(t.category) + " " + nz(t.note) + " " + nz(t.trxDate) + " "
                    + Fmt.dateTime(t.trxDate, t.time) + " " + (long) t.amount + " " + Fmt.rupiah(t.amount)
                    + " " + (t.isIncome() ? "pemasukan" : "pengeluaran")).toLowerCase(ID);
            if (!hay.contains(query)) return false;
        }
        return true;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private void render() {
        List<Transaction> out = new ArrayList<>();
        for (Transaction t : all) if (matches(t)) out.add(t);
        adapter.setItems(out);
        renderSummary();

        boolean filtered = !"all".equals(typeFilter) || monthFilter != null;
        rowActive.setVisibility(filtered ? View.VISIBLE : View.GONE);
        if (filtered) {
            StringBuilder sb = new StringBuilder();
            if (!"all".equals(typeFilter)) sb.append("income".equals(typeFilter) ? "Pemasukan" : "Pengeluaran");
            if (monthFilter != null) {
                if (sb.length() > 0) sb.append(" \u2022 ");
                int y = Integer.parseInt(monthFilter.substring(0, 4));
                int m = Integer.parseInt(monthFilter.substring(5, 7)) - 1;
                Calendar c = Calendar.getInstance();
                c.set(y, m, 1);
                sb.append(new SimpleDateFormat("MMMM yyyy", ID).format(c.getTime()));
            }
            tvActiveFilter.setText(sb.toString());
        }

        if (out.isEmpty()) {
            tvEmpty.setText(all.isEmpty() ? "Belum ada transaksi" : "Transaksi tidak ditemukan");
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    /** Ringkasan bulan: selisih pemasukan - pengeluaran pada bulan terpilih (default bulan ini). */
    private void renderSummary() {
        Calendar now = Calendar.getInstance();
        String thisMonth = String.format(Locale.US, "%04d-%02d", now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        String key = monthFilter != null ? monthFilter : thisMonth;

        double net = 0;
        for (Transaction t : all) {
            if (t.trxDate == null || !t.trxDate.startsWith(key)) continue;
            net += t.isIncome() ? t.amount : -t.amount;
        }

        if (key.equals(thisMonth)) {
            tvSummaryLabel.setText("Bulan Ini");
        } else {
            int y = Integer.parseInt(key.substring(0, 4));
            int m = Integer.parseInt(key.substring(5, 7)) - 1;
            Calendar c = Calendar.getInstance();
            c.set(y, m, 1);
            tvSummaryLabel.setText(new SimpleDateFormat("MMMM yyyy", ID).format(c.getTime()));
        }

        String num = Fmt.rupiah(Math.abs(net)).replace("Rp ", "Rp");
        tvSummaryAmount.setText(net < 0 ? "-" + num : net > 0 ? "+" + num : num);
    }

    // ---------------- Detail ----------------

    private void showDetail(Transaction t) {
        View v = LayoutInflater.from(act).inflate(R.layout.dialog_transaction_detail, null);
        boolean in = t.isIncome();

        ImageView icon = v.findViewById(R.id.ivDIcon);
        icon.setBackgroundResource(in ? R.drawable.bg_circle_green : R.drawable.bg_circle_orange);
        icon.setImageResource(in ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up_right);

        ((TextView) v.findViewById(R.id.tvDAmount)).setText((in ? "+ " : "- ") + Fmt.rupiah(t.amount));
        ((TextView) v.findViewById(R.id.tvDCategory)).setText(Fmt.capitalize(t.category));
        ((TextView) v.findViewById(R.id.tvDType)).setText(in ? "Pemasukan" : "Pengeluaran");
        ((TextView) v.findViewById(R.id.tvDDate)).setText(Fmt.dateTime(t.trxDate, null));
        ((TextView) v.findViewById(R.id.tvDTime)).setText(nz(t.time).isEmpty() ? "-" : t.time);
        ((TextView) v.findViewById(R.id.tvDNote)).setText(nz(t.note).trim().isEmpty() ? "-" : t.note.trim());

        final AlertDialog dialog = new AlertDialog.Builder(act).setView(v).create();
        v.findViewById(R.id.btnDClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                dialog.dismiss();
            }
        });
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }

    // ---------------- Data ----------------

    public void load() {
        swipe.setRefreshing(true);
        ApiClient.get(act).transactions(null).enqueue(new Callback<ApiResponse<List<Transaction>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Transaction>>> c, Response<ApiResponse<List<Transaction>>> r) {
                if (r.isSuccessful() && r.body() != null) {
                    swipe.setRefreshing(false);
                    show(r.body().data);
                } else if (r.code() == 401) {
                    swipe.setRefreshing(false);
                    Toast.makeText(act, "Sesi berakhir, silakan login ulang", Toast.LENGTH_LONG).show();
                    onUnauthorized.run();
                } else if (r.code() == 404 || r.code() == 405) {
                    loadFromDashboard(); // server belum punya daftar lengkap
                } else {
                    swipe.setRefreshing(false);
                    Toast.makeText(act, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Transaction>>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(act, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Cadangan: tampilkan transaksi terbaru dari dashboard bila endpoint daftar belum ada. */
    private void loadFromDashboard() {
        ApiClient.get(act).dashboard("365").enqueue(new Callback<ApiResponse<DashboardData>>() {
            @Override
            public void onResponse(Call<ApiResponse<DashboardData>> c, Response<ApiResponse<DashboardData>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    show(r.body().data.recent);
                } else {
                    Toast.makeText(act, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<DashboardData>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(act, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void show(List<Transaction> list) {
        all = list == null ? new ArrayList<Transaction>() : new ArrayList<>(list);
        Collections.sort(all, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction a, Transaction b) {
                int c = key(b).compareTo(key(a)); // terbaru di atas
                return c != 0 ? c : Integer.compare(b.id, a.id);
            }
        });
        render();
    }

    private static String key(Transaction t) {
        return nz(t.trxDate) + " " + nz(t.time);
    }
}

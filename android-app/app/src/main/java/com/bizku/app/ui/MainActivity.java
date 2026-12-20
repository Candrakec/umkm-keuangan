package com.bizku.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.Manifest;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.CompoundButton;
import android.view.MenuItem;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.content.DialogInterface;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.DashboardData;
import com.bizku.app.model.Transaction;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.FieldError;
import com.bizku.app.util.Fmt;
import com.bizku.app.util.NotificationHelper;
import com.bizku.app.util.NotificationStore;
import com.bizku.app.util.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.utils.MPPointD;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private SessionManager session;
    private SwipeRefreshLayout swipe;
    private TextView tvBusiness, tvBalance, tvGrowth, tvIncome, tvExpense, tvEmpty;
    private LineChart chart;
    private TextView chip7, chip30, chip365;
    private final TransactionAdapter adapter = new TransactionAdapter(R.layout.item_transaction_recent, true);
    private String range = "7";
    private View pageAccount, pageHistory, pageLoading;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideLoading = new Runnable() {
        @Override
        public void run() {
            pageLoading.animate().alpha(0f).setDuration(150).withEndAction(new Runnable() {
                @Override
                public void run() {
                    pageLoading.setVisibility(View.GONE);
                }
            }).start();
        }
    };
    private HistoryController history;
    private DashboardData lastDash;
    private int selYear, selMonth; // bulan ringkasan (0-based)
    private int monthReq = 0;
    private BottomNavigationView nav;
    private NotificationStore notifStore;
    private View dotBell;
    private CompoundButton swNotif;
    private boolean ignoreSwitch = false;

    // Izin notifikasi (Android 13+)
    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    new androidx.activity.result.ActivityResultCallback<Boolean>() {
                        @Override
                        public void onActivityResult(Boolean granted) {
                            if (granted != null && granted) {
                                notifStore.setEnabled(true);
                                Toast.makeText(MainActivity.this, "Notifikasi diaktifkan", Toast.LENGTH_SHORT).show();
                            } else {
                                setSwitch(false);
                                notifStore.setEnabled(false);
                                Toast.makeText(MainActivity.this,
                                        "Izin notifikasi ditolak. Aktifkan lewat pengaturan HP.", Toast.LENGTH_LONG).show();
                            }
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        session = new SessionManager(this);
        notifStore = new NotificationStore(this);
        dotBell = findViewById(R.id.dotBell);

        findViewById(R.id.btnBell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NotificationActivity.class));
            }
        });

        swipe = findViewById(R.id.swipe);
        tvBusiness = findViewById(R.id.tvBusiness);
        tvBalance = findViewById(R.id.tvBalance);
        tvGrowth = findViewById(R.id.tvGrowth);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        tvEmpty = findViewById(R.id.tvEmpty);
        chart = findViewById(R.id.chart);
        chip7 = findViewById(R.id.chip7);
        chip30 = findViewById(R.id.chip30);
        chip365 = findViewById(R.id.chip365);

        Calendar now = Calendar.getInstance();
        selYear = now.get(Calendar.YEAR);
        selMonth = now.get(Calendar.MONTH);

        tvBusiness.setText(session.getBusinessName());
        bindHeader();

        RecyclerView rv = findViewById(R.id.rvRecent);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        setupChart();

        swipe.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                load();
            }
        });

        findViewById(R.id.menuIncome).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAdd("income");
            }
        });
        findViewById(R.id.menuExpense).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAdd("expense");
            }
        });
        findViewById(R.id.menuReceivable).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ReceivableActivity.class));
            }
        });
        findViewById(R.id.menuSaving).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SavingActivity.class));
            }
        });
        findViewById(R.id.menuReport).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ReportActivity.class));
            }
        });
        findViewById(R.id.menuSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });

        setupBottomNav();

        findViewById(R.id.pillMonth).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMonthPicker();
            }
        });
        findViewById(R.id.tvSeeAll).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nav.setSelectedItemId(R.id.nav_trx);
            }
        });

        chip7.setOnClickListener(chipClick("7"));
        chip30.setOnClickListener(chipClick("30"));
        chip365.setOnClickListener(chipClick("365"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBellDot();
        load();
        if (pageHistory != null && pageHistory.getVisibility() == View.VISIBLE) history.load();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openRequestedTab();
    }

    private void updateBellDot() {
        dotBell.setVisibility(notifStore.unreadCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void setSwitch(boolean on) {
        ignoreSwitch = true;
        swNotif.setChecked(on);
        ignoreSwitch = false;
    }

    /** Buka tab Akun jika diminta dari halaman lain (mis. halaman tambah transaksi). */
    private void openRequestedTab() {
        if (getIntent().getBooleanExtra("loading", false)) {
            showLoading();
            getIntent().removeExtra("loading");
        }
        String tab = getIntent().getStringExtra("tab");
        if ("profile".equals(tab)) {
            nav.setSelectedItemId(R.id.nav_profile);
        } else if ("history".equals(tab)) {
            nav.setSelectedItemId(R.id.nav_trx);
        }
        getIntent().removeExtra("tab");
    }

    /** Navigasi bawah: Beranda & Akun ada di halaman ini, sisanya segera hadir. */
    private void setupBottomNav() {
        pageAccount = findViewById(R.id.pageAccount);
        findViewById(R.id.rowBusiness).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEditBusiness();
            }
        });
        pageLoading = findViewById(R.id.pageLoading);
        pageHistory = findViewById(R.id.pageHistory);

        // Jika layar menggambar sampai di bawah status bar, beri jarak tambahan pada header riwayat
        final View historyHeader = findViewById(R.id.historyHeader);
        final int headerTop = historyHeader.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(historyHeader, new OnApplyWindowInsetsListener() {
            @Override
            public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
                int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                v.setPadding(v.getPaddingLeft(), headerTop + top, v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            }
        });
        history = new HistoryController(this, pageHistory, new Runnable() {
            @Override
            public void run() {
                goLogin();
            }
        }, new Runnable() {
            @Override
            public void run() {
                nav.setSelectedItemId(R.id.nav_home);
            }
        });

        findViewById(R.id.btnAccMore).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAccountMenu(v);
            }
        });

        swNotif = findViewById(R.id.swNotif);
        setSwitch(notifStore.isEnabled());
        swNotif.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean on) {
                if (ignoreSwitch) return;
                if (!on) {
                    notifStore.setEnabled(false);
                } else if (!NotificationHelper.hasPermission(MainActivity.this)) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    notifStore.setEnabled(true);
                    Toast.makeText(MainActivity.this, "Notifikasi diaktifkan", Toast.LENGTH_SHORT).show();
                }
            }
        });

        nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_home);
        nav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.nav_home) {
                    showLoading();
                    showPage("home");
                    return true;
                } else if (id == R.id.nav_trx) {
                    showLoading();
                    showPage("history");
                    return true;
                } else if (id == R.id.nav_profile) {
                    showLoading();
                    showPage("account");
                    return true;
                } else if (id == R.id.nav_report) {
                    startActivity(new Intent(MainActivity.this, ReportActivity.class));
                    return false;
                }
                Toast.makeText(MainActivity.this, "Segera hadir", Toast.LENGTH_SHORT).show();
                return false;
            }
        });
        openRequestedTab();
    }

    /** Layar putih dengan lingkaran berputar sebentar saat pindah menu. */
    private void showLoading() {
        uiHandler.removeCallbacks(hideLoading);
        pageLoading.animate().cancel();
        pageLoading.setAlpha(1f);
        pageLoading.setVisibility(View.VISIBLE);
        uiHandler.postDelayed(hideLoading, 600);
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(hideLoading);
        super.onDestroy();
    }

    /** Ubah nama usaha lewat endpoint api/business yang sudah dipakai saat pendaftaran. */
    private void showEditBusiness() {
        View v = getLayoutInflater().inflate(R.layout.dialog_edit_business, null);
        final EditText et = v.findViewById(R.id.etBizName);
        final TextView err = v.findViewById(R.id.errBizName);
        final View row = v.findViewById(R.id.rowBizName);
        final Button save = v.findViewById(R.id.btnBizSave);
        et.setText(session.getBusinessName());
        et.setSelection(et.getText().length());
        FieldError.clearOnType(et, new Runnable() {
            @Override
            public void run() {
                FieldError.clear(row, err);
            }
        });

        final AlertDialog d = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnBizCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                final String name = et.getText().toString().trim();
                if (name.length() < 2) {
                    FieldError.show(row, err, name.isEmpty() ? "Nama usaha wajib diisi" : "Nama usaha minimal 2 karakter");
                    return;
                }
                save.setEnabled(false);
                Map<String, Object> body = new HashMap<>();
                body.put("business_name", name);
                ApiClient.get(MainActivity.this).saveBusiness(body).enqueue(new Callback<ApiResponse<Map<String, String>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Map<String, String>>> c, Response<ApiResponse<Map<String, String>>> r) {
                        save.setEnabled(true);
                        if (r.isSuccessful()) {
                            session.setBusiness(name);
                            ((TextView) findViewById(R.id.tvAccBusiness)).setText(name);
                            showBusinessName(name);
                            d.dismiss();
                            Toast.makeText(MainActivity.this, "Nama usaha diperbarui", Toast.LENGTH_SHORT).show();
                        } else {
                            FieldError.show(row, err, ApiError.from(r));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Map<String, String>>> c, Throwable t) {
                        save.setEnabled(true);
                        FieldError.show(row, err, ApiError.network());
                    }
                });
            }
        });
        d.show();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }

    /** Menu titik tiga di halaman Akun: berisi "Keluar Akun". */
    private void showAccountMenu(View anchor) {
        View content = LayoutInflater.from(this).inflate(R.layout.popup_account_menu, null);
        final PopupWindow pw = new PopupWindow(content, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pw.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        content.findViewById(R.id.menuLogout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pw.dismiss();
                confirmLogout();
            }
        });
        float d = getResources().getDisplayMetrics().density;
        pw.showAsDropDown(anchor, (int) (12 * d), (int) (-14 * d), Gravity.END);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(MainActivity.this)
                .setTitle("Keluar Akun")
                .setMessage("Yakin ingin keluar dari akun ini?")
                .setPositiveButton("Keluar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        logout();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showPage(String page) {
        boolean account = "account".equals(page);
        boolean hist = "history".equals(page);
        if (account) {
            String nm = session.getName();
            ((TextView) findViewById(R.id.tvAccInitial))
                    .setText(nm == null || nm.trim().isEmpty() ? "?" : nm.trim().substring(0, 1).toUpperCase(Locale.getDefault()));
            ((TextView) findViewById(R.id.tvAccName)).setText(session.getName());
            ((TextView) findViewById(R.id.tvAccEmail)).setText(session.getEmail());
            ((TextView) findViewById(R.id.tvAccBusiness)).setText(session.getBusinessName());
        }
        // Sembunyikan beranda saat halaman lain tampil, supaya sentuhan tidak "tembus" ke tombol di belakangnya
        findViewById(R.id.swipe).setVisibility("home".equals(page) ? View.VISIBLE : View.GONE);
        pageAccount.setVisibility(account ? View.VISIBLE : View.GONE);
        pageHistory.setVisibility(hist ? View.VISIBLE : View.GONE);
        // Beranda & Riwayat berheader biru -> ikon status bar putih; Akun terang -> ikon gelap
        boolean home = "home".equals(page);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!(hist || home));
        getWindow().setStatusBarColor(hist ? 0xFF2790F8 : (account ? 0xFFF3F4F8 : Color.TRANSPARENT));
        if (hist) history.load();
    }

    @Override
    public void onBackPressed() {
        boolean notHome = (pageAccount != null && pageAccount.getVisibility() == View.VISIBLE)
                || (pageHistory != null && pageHistory.getVisibility() == View.VISIBLE);
        if (notHome) {
            nav.setSelectedItemId(R.id.nav_home);
        } else {
            super.onBackPressed();
        }
    }

    /** Sapaan dan bulan berjalan di header (hanya tampilan). */
    private void bindHeader() {
        showBusinessName(session.getBusinessName());
        updateMonthLabel();
    }

    // ---------- Ringkasan per bulan ----------
    private boolean isCurrentMonth() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) == selYear && c.get(Calendar.MONTH) == selMonth;
    }

    private String monthKey() {
        return String.format(Locale.US, "%04d-%02d", selYear, selMonth + 1);
    }

    private void updateMonthLabel() {
        Calendar c = Calendar.getInstance();
        c.set(selYear, selMonth, 1);
        ((TextView) findViewById(R.id.tvMonth))
                .setText(new SimpleDateFormat("MMMM yyyy", new Locale("in", "ID")).format(c.getTime()));
        ((TextView) findViewById(R.id.tvSummaryTitle))
                .setText(isCurrentMonth() ? "Ringkasan Bulan Ini" : "Ringkasan Bulanan");
    }

    private void showMonthPicker() {
        final SimpleDateFormat fmt = new SimpleDateFormat("MMMM yyyy", new Locale("in", "ID"));
        final String[] labels = new String[12];
        final int[][] ym = new int[12][2];
        int checked = -1;
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        for (int i = 0; i < 12; i++) {
            labels[i] = fmt.format(c.getTime());
            ym[i][0] = c.get(Calendar.YEAR);
            ym[i][1] = c.get(Calendar.MONTH);
            if (ym[i][0] == selYear && ym[i][1] == selMonth) checked = i;
            c.add(Calendar.MONTH, -1);
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih Bulan")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        selYear = ym[which][0];
                        selMonth = ym[which][1];
                        d.dismiss();
                        updateMonthLabel();
                        applyMonthSummary();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    /** Bulan berjalan memakai data dashboard; bulan lain dihitung dari daftar transaksi bulan itu. */
    private void applyMonthSummary() {
        monthReq++;
        if (isCurrentMonth()) {
            if (lastDash != null) {
                tvIncome.setText(Fmt.rupiah(lastDash.incomeMonth));
                tvExpense.setText(Fmt.rupiah(lastDash.expenseMonth));
            }
            return;
        }
        final int req = monthReq;
        final String key = monthKey();
        tvIncome.setText("...");
        tvExpense.setText("...");
        ApiClient.get(this).transactions(key).enqueue(new Callback<ApiResponse<List<Transaction>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Transaction>>> c, Response<ApiResponse<List<Transaction>>> r) {
                if (req != monthReq) return;
                if (r.isSuccessful() && r.body() != null) {
                    double in = 0, out = 0;
                    List<Transaction> list = r.body().data;
                    if (list != null) {
                        for (Transaction t : list) {
                            if (t.trxDate == null || !t.trxDate.startsWith(key)) continue;
                            if (t.isIncome()) in += t.amount;
                            else out += t.amount;
                        }
                    }
                    tvIncome.setText(Fmt.rupiah(in));
                    tvExpense.setText(Fmt.rupiah(out));
                } else {
                    tvIncome.setText("-");
                    tvExpense.setText("-");
                    Toast.makeText(MainActivity.this, "Gagal memuat ringkasan bulan ini", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Transaction>>> c, Throwable t) {
                if (req != monthReq) return;
                tvIncome.setText("-");
                tvExpense.setText("-");
                Toast.makeText(MainActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showBusinessName(String name) {
        ((TextView) findViewById(R.id.tvGreeting))
                .setText(name == null || name.trim().isEmpty() ? "BizKu" : name.trim());
    }

    private View.OnClickListener chipClick(final String r) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                range = r;
                styleChips();
                load();
            }
        };
    }

    private void styleChips() {
        TextView[] all = {chip7, chip30, chip365};
        String[] keys = {"7", "30", "365"};
        for (int i = 0; i < all.length; i++) {
            boolean sel = keys[i].equals(range);
            all[i].setBackgroundResource(sel ? R.drawable.bg_seg_selected_home : 0);
            all[i].setTextColor(getColor(sel ? R.color.seg_selected_text : R.color.seg_text));
        }
    }

    private void openAdd(String type) {
        Intent i = new Intent(this, AddTransactionActivity.class);
        i.putExtra(AddTransactionActivity.EXTRA_TYPE, type);
        startActivity(i);
    }

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Pengaturan")
                .setMessage("Masuk sebagai " + session.getName())
                .setPositiveButton("Keluar Akun", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        logout();
                    }
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void logout() {
        ApiClient.get(this).logout().enqueue(new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(Call<ApiResponse<Object>> c, Response<ApiResponse<Object>> r) {
            }

            @Override
            public void onFailure(Call<ApiResponse<Object>> c, Throwable t) {
            }
        });
        goLogin();
    }

    private void goLogin() {
        session.clear();
        notifStore.clearHistory();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    private void load() {
        swipe.setRefreshing(true);
        ApiClient.get(this).dashboard(range).enqueue(new Callback<ApiResponse<DashboardData>>() {
            @Override
            public void onResponse(Call<ApiResponse<DashboardData>> call, Response<ApiResponse<DashboardData>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    bind(r.body().data);
                } else if (r.code() == 401) {
                    Toast.makeText(MainActivity.this, "Sesi berakhir, silakan login ulang", Toast.LENGTH_LONG).show();
                    goLogin();
                } else {
                    Toast.makeText(MainActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<DashboardData>> call, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(MainActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bind(DashboardData d) {
        tvBusiness.setText(d.businessName);
        showBusinessName(d.businessName);
        tvBalance.setText(Fmt.rupiah(d.balance));
        long g = Math.round(d.growthPercent);
        tvGrowth.setText((g >= 0 ? "+" : "") + g + "% dari bulan lalu");
        lastDash = d;
        applyMonthSummary();

        adapter.setItems(d.recent);
        tvEmpty.setVisibility(d.recent == null || d.recent.isEmpty() ? View.VISIBLE : View.GONE);

        if (d.chart != null) drawChart(d.chart);
        styleChips();
    }

    // ---------- Grafik ----------
    private void setupChart() {
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setPinchZoom(false);
        chart.setScaleEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.setNoDataText("Memuat grafik...");
        chart.setHighlightPerTapEnabled(false);
        chart.setHighlightPerDragEnabled(false);
        HomeBubbleMarker bubble = new HomeBubbleMarker(this);
        bubble.setChartView(chart);
        chart.setMarker(bubble);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(true);
        x.setGridColor(Color.parseColor("#E3EAF7"));
        x.enableGridDashedLine(8f, 8f, 0f);
        x.setGranularity(1f);
        x.setTextColor(getColor(R.color.muted));
        x.setDrawAxisLine(false);

        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setDrawAxisLine(false);
        chart.getAxisLeft().setGridColor(Color.parseColor("#E3EAF7"));
        chart.getAxisLeft().enableGridDashedLine(8f, 8f, 0f);
        chart.getAxisLeft().setTextColor(getColor(R.color.muted));
        chart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return Fmt.shortMoney(value);
            }
        });

        Legend l = chart.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setForm(Legend.LegendForm.CIRCLE);
        l.setTextColor(getColor(R.color.seg_text));
        l.setTextSize(13f);
        l.setFormSize(11f);
        l.setXEntrySpace(26f);
        l.setFormToTextSpace(8f);
    }

    private void drawChart(DashboardData.Chart c) {
        List<Entry> in = new ArrayList<>();
        List<Entry> out = new ArrayList<>();
        for (int i = 0; i < c.labels.size(); i++) {
            in.add(new Entry(i, c.income.get(i).floatValue()));
            out.add(new Entry(i, c.expense.get(i).floatValue()));
        }

        LineData data = new LineData(
                style(new LineDataSet(in, "Pemasukan"), "#3593F7", true),
                style(new LineDataSet(out, "Pengeluaran"), "#F97316", false));
        data.setDrawValues(false);

        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(c.labels));
        chart.getXAxis().setLabelCount(Math.min(c.labels.size(), 7), false);
        chart.setData(data);
        chart.animateX(400);
        chart.invalidate();
        highlightLastPoints();
    }

    /** Menampilkan gelembung nilai pada titik terakhir kedua garis (tampilan saja). */
    private void highlightLastPoints() {
        chart.post(new Runnable() {
            @Override
            public void run() {
                LineData d = chart.getData();
                if (d == null) return;
                chart.notifyDataSetChanged();
                List<Highlight> hs = new ArrayList<>();
                for (int i = 0; i < d.getDataSetCount(); i++) {
                    ILineDataSet set = d.getDataSetByIndex(i);
                    if (set.getEntryCount() == 0) continue;
                    Entry e = set.getEntryForIndex(set.getEntryCount() - 1);
                    MPPointD p = chart.getTransformer(set.getAxisDependency()).getPixelForValues(e.getX(), e.getY());
                    hs.add(new Highlight(e.getX(), e.getY(), (float) p.x, (float) p.y, i, set.getAxisDependency()));
                }
                chart.highlightValues(hs.toArray(new Highlight[0]));
            }
        });
    }

    private LineDataSet style(LineDataSet s, String color, boolean gradientFill) {
        int col = Color.parseColor(color);
        s.setColor(col);
        s.setCircleColor(col);
        s.setLineWidth(2.5f);
        s.setCircleRadius(4.5f);
        s.setCircleHoleRadius(2.5f);
        s.setCircleHoleColor(Color.WHITE);
        s.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        s.setDrawFilled(true);
        if (gradientFill) {
            s.setFillDrawable(androidx.core.content.ContextCompat.getDrawable(this, R.drawable.chart_fill));
        } else {
            s.setFillDrawable(androidx.core.content.ContextCompat.getDrawable(this, R.drawable.chart_fill_orange));
        }
        return s;
    }
}

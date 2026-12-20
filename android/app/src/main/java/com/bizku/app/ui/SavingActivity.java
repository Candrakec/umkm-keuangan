package com.bizku.app.ui;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.Saving;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.DateField;
import com.bizku.app.util.Fmt;
import com.bizku.app.util.MoneyTextWatcher;
import com.bizku.app.util.NotificationHelper;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Tabungan: catat setoran dan penarikan. Tekan lama sebuah catatan untuk menghapus. */
public class SavingActivity extends AppCompatActivity {

    private SwipeRefreshLayout swipe;
    private TextView tvBalance, tvDeposit, tvWithdraw, tvEmpty;
    private final SavingAdapter adapter = new SavingAdapter();
    private double balance = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saving);

        // Beri ruang untuk status bar & tombol navigasi sistem (layar penuh)
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootSaving), (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, b.top, 0, b.bottom);
            return insets;
        });

        swipe = findViewById(R.id.swipe);
        tvBalance = findViewById(R.id.tvSvBalance);
        tvDeposit = findViewById(R.id.tvSvDeposit);
        tvWithdraw = findViewById(R.id.tvSvWithdraw);
        tvEmpty = findViewById(R.id.tvEmpty);

        RecyclerView rv = findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnDeposit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForm("deposit");
            }
        });
        findViewById(R.id.btnWithdraw).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForm("withdraw");
            }
        });
        swipe.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                load();
            }
        });
        adapter.setOnItemLongClick(new SavingAdapter.OnItemLongClick() {
            @Override
            public void onLongClick(Saving s) {
                confirmDelete(s);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        ApiClient.get(this).savings().enqueue(new Callback<ApiResponse<Saving.ListData>>() {
            @Override
            public void onResponse(Call<ApiResponse<Saving.ListData>> c, Response<ApiResponse<Saving.ListData>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    Saving.ListData d = r.body().data;
                    balance = d.balance;
                    tvBalance.setText(Fmt.rupiah(d.balance));
                    tvDeposit.setText(Fmt.rupiah(d.totalDeposit));
                    tvWithdraw.setText(Fmt.rupiah(d.totalWithdraw));
                    adapter.setItems(d.items);
                    tvEmpty.setVisibility(d.items == null || d.items.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(SavingActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Saving.ListData>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(SavingActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showForm(final String type) {
        final boolean deposit = "deposit".equals(type);
        View v = getLayoutInflater().inflate(R.layout.dialog_saving_form, null);
        ((TextView) v.findViewById(R.id.tvSvFormTitle)).setText(deposit ? "Setor Tabungan" : "Tarik Tabungan");
        TextView info = v.findViewById(R.id.tvSvFormInfo);
        if (deposit) info.setVisibility(View.GONE);
        else info.setText("Saldo tersedia " + Fmt.rupiah(balance));

        final EditText etAmount = v.findViewById(R.id.etSvAmount);
        MoneyTextWatcher.attach(etAmount);
        final EditText etTitle = v.findViewById(R.id.etSvTitle);
        final EditText etNote = v.findViewById(R.id.etSvNote);
        final TextView tvDate = v.findViewById(R.id.tvSvDate);
        final TextView err = v.findViewById(R.id.errSv);
        final Button save = v.findViewById(R.id.btnSvSave);
        final Calendar date = Calendar.getInstance();

        etTitle.setHint(deposit ? "Contoh: Dana darurat" : "Contoh: Beli peralatan");
        tvDate.setText(Fmt.displayDate(date.getTime()));
        tvDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                DateField.pick(SavingActivity.this, date, new DateField.OnPicked() {
                    @Override
                    public void onPicked(Calendar c) {
                        date.setTime(c.getTime());
                        tvDate.setText(Fmt.displayDate(date.getTime()));
                    }
                });
            }
        });

        final AlertDialog d = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnSvCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                final double amount = DateField.parseAmount(etAmount.getText().toString());
                final String title = Fmt.capitalize(etTitle.getText().toString());
                if (amount <= 0) {
                    showErr(err, "Nominal harus lebih dari 0");
                    return;
                }
                if (title.isEmpty()) {
                    showErr(err, "Tujuan / judul wajib diisi");
                    return;
                }
                if (!deposit && amount > balance) {
                    showErr(err, "Saldo tabungan tidak cukup");
                    return;
                }
                err.setVisibility(View.GONE);
                save.setEnabled(false);

                Map<String, Object> body = new HashMap<>();
                body.put("type", type);
                body.put("title", title);
                body.put("amount", amount);
                body.put("sv_date", Fmt.apiDate(date.getTime()));
                body.put("note", etNote.getText().toString().trim());

                ApiClient.get(SavingActivity.this).addSaving(body).enqueue(new Callback<ApiResponse<Saving>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Saving>> c, Response<ApiResponse<Saving>> r) {
                        save.setEnabled(true);
                        if (r.isSuccessful()) {
                            d.dismiss();
                            Toast.makeText(SavingActivity.this,
                                    deposit ? "Setoran disimpan" : "Penarikan disimpan", Toast.LENGTH_SHORT).show();
                            NotificationHelper.notifySaving(SavingActivity.this, deposit, title, amount);
                            load();
                        } else {
                            showErr(err, ApiError.from(r));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Saving>> c, Throwable t) {
                        save.setEnabled(true);
                        showErr(err, ApiError.network());
                    }
                });
            }
        });
        d.show();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }

    private void confirmDelete(final Saving s) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Catatan")
                .setMessage("Hapus \"" + Fmt.capitalize(s.title) + "\" sebesar " + Fmt.rupiah(s.amount) + "?")
                .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface di, int w) {
                        ApiClient.get(SavingActivity.this).deleteSaving(s.id).enqueue(new Callback<ApiResponse<Object>>() {
                            @Override
                            public void onResponse(Call<ApiResponse<Object>> c, Response<ApiResponse<Object>> r) {
                                if (r.isSuccessful()) {
                                    Toast.makeText(SavingActivity.this, "Catatan dihapus", Toast.LENGTH_SHORT).show();
                                    load();
                                } else {
                                    Toast.makeText(SavingActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                                }
                            }

                            @Override
                            public void onFailure(Call<ApiResponse<Object>> c, Throwable t) {
                                Toast.makeText(SavingActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showErr(TextView err, String msg) {
        err.setText(msg);
        err.setVisibility(View.VISIBLE);
    }
}

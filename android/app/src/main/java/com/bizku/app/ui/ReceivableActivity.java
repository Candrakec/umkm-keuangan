package com.bizku.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.content.DialogInterface;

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
import com.bizku.app.model.Receivable;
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

/** Piutang: mencatat utang pelanggan, cicilan, dan pelunasan. */
public class ReceivableActivity extends AppCompatActivity {

    private SwipeRefreshLayout swipe;
    private TextView tvRemaining, tvInfo, tvEmpty;
    private TextView chipUnpaid, chipPaid, chipAll;
    private final ReceivableAdapter adapter = new ReceivableAdapter();
    private String status = "unpaid"; // "unpaid" | "paid" | null (semua)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receivable);

        // Beri ruang untuk status bar & tombol navigasi sistem (layar penuh)
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootRcv), (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, b.top, 0, b.bottom);
            return insets;
        });

        swipe = findViewById(R.id.swipe);
        tvRemaining = findViewById(R.id.tvRcvRemaining);
        tvInfo = findViewById(R.id.tvRcvInfo);
        tvEmpty = findViewById(R.id.tvEmpty);
        chipUnpaid = findViewById(R.id.chipUnpaid);
        chipPaid = findViewById(R.id.chipPaid);
        chipAll = findViewById(R.id.chipAll);

        RecyclerView rv = findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnAdd).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForm();
            }
        });
        swipe.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                load();
            }
        });
        adapter.setOnItemClick(new ReceivableAdapter.OnItemClick() {
            @Override
            public void onClick(Receivable r) {
                openDetail(r.id);
            }
        });

        chipUnpaid.setOnClickListener(chip("unpaid"));
        chipPaid.setOnClickListener(chip("paid"));
        chipAll.setOnClickListener(chip(null));
        styleChips();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private View.OnClickListener chip(final String s) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                status = s;
                styleChips();
                load();
            }
        };
    }

    private void styleChips() {
        TextView[] all = {chipUnpaid, chipPaid, chipAll};
        String[] keys = {"unpaid", "paid", null};
        for (int i = 0; i < all.length; i++) {
            boolean sel = keys[i] == null ? status == null : keys[i].equals(status);
            all[i].setBackgroundResource(sel ? R.drawable.bg_rcv_tab_on : R.drawable.bg_rcv_tab_off);
            all[i].setTextColor(sel ? 0xFF1675E1 : 0xFF6B7894);
        }
    }

    // ---------- Daftar ----------
    private void load() {
        swipe.setRefreshing(true);
        ApiClient.get(this).receivables(status).enqueue(new Callback<ApiResponse<Receivable.ListData>>() {
            @Override
            public void onResponse(Call<ApiResponse<Receivable.ListData>> c, Response<ApiResponse<Receivable.ListData>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    Receivable.ListData d = r.body().data;
                    if (d.summary != null) {
                        tvRemaining.setText(Fmt.rupiah(d.summary.remaining));
                        tvInfo.setText(d.summary.unpaidCount + " piutang belum lunas • Sudah dibayar "
                                + Fmt.rupiah(d.summary.paid));
                    }
                    adapter.setItems(d.items);
                    tvEmpty.setVisibility(d.items == null || d.items.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(ReceivableActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Receivable.ListData>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(ReceivableActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- Tambah piutang ----------
    private void showForm() {
        View v = getLayoutInflater().inflate(R.layout.dialog_receivable_form, null);
        final EditText etName = v.findViewById(R.id.etRcvName);
        final EditText etPhone = v.findViewById(R.id.etRcvPhone);
        final EditText etAmount = v.findViewById(R.id.etRcvAmount);
        MoneyTextWatcher.attach(etAmount);
        final EditText etNote = v.findViewById(R.id.etRcvNote);
        final TextView tvDate = v.findViewById(R.id.tvRcvDate);
        final TextView tvDue = v.findViewById(R.id.tvRcvDue);
        final TextView err = v.findViewById(R.id.errRcv);
        final Button save = v.findViewById(R.id.btnRcvSave);

        final Calendar date = Calendar.getInstance();
        final Calendar[] due = {null};
        tvDate.setText(Fmt.displayDate(date.getTime()));

        tvDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                DateField.pick(ReceivableActivity.this, date, new DateField.OnPicked() {
                    @Override
                    public void onPicked(Calendar c) {
                        date.setTime(c.getTime());
                        tvDate.setText(Fmt.displayDate(date.getTime()));
                    }
                });
            }
        });
        tvDue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                DateField.pick(ReceivableActivity.this, due[0] != null ? due[0] : Calendar.getInstance(),
                        new DateField.OnPicked() {
                            @Override
                            public void onPicked(Calendar c) {
                                due[0] = c;
                                tvDue.setText(Fmt.displayDate(c.getTime()));
                            }
                        });
            }
        });

        final AlertDialog d = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnRcvCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                final String name = Fmt.capitalize(etName.getText().toString());
                final double amount = DateField.parseAmount(etAmount.getText().toString());
                if (name.isEmpty()) {
                    showErr(err, "Nama pelanggan wajib diisi");
                    return;
                }
                if (amount <= 0) {
                    showErr(err, "Nominal harus lebih dari 0");
                    return;
                }
                if (due[0] != null && due[0].before(date) && !Fmt.apiDate(due[0].getTime()).equals(Fmt.apiDate(date.getTime()))) {
                    showErr(err, "Jatuh tempo tidak boleh sebelum tanggal utang");
                    return;
                }
                err.setVisibility(View.GONE);
                save.setEnabled(false);

                Map<String, Object> body = new HashMap<>();
                body.put("customer_name", name);
                body.put("phone", etPhone.getText().toString().trim());
                body.put("amount", amount);
                body.put("trx_date", Fmt.apiDate(date.getTime()));
                if (due[0] != null) body.put("due_date", Fmt.apiDate(due[0].getTime()));
                body.put("note", etNote.getText().toString().trim());

                ApiClient.get(ReceivableActivity.this).addReceivable(body).enqueue(new Callback<ApiResponse<Receivable>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Receivable>> c, Response<ApiResponse<Receivable>> r) {
                        save.setEnabled(true);
                        if (r.isSuccessful()) {
                            d.dismiss();
                            Toast.makeText(ReceivableActivity.this, "Piutang disimpan", Toast.LENGTH_SHORT).show();
                            NotificationHelper.notifyReceivable(ReceivableActivity.this, name, amount);
                            load();
                        } else {
                            showErr(err, ApiError.from(r));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Receivable>> c, Throwable t) {
                        save.setEnabled(true);
                        showErr(err, ApiError.network());
                    }
                });
            }
        });
        showDialog(d);
    }

    // ---------- Detail ----------
    private void openDetail(int id) {
        swipe.setRefreshing(true);
        ApiClient.get(this).receivable(id).enqueue(new Callback<ApiResponse<Receivable>>() {
            @Override
            public void onResponse(Call<ApiResponse<Receivable>> c, Response<ApiResponse<Receivable>> r) {
                swipe.setRefreshing(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    showDetail(r.body().data);
                } else {
                    Toast.makeText(ReceivableActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Receivable>> c, Throwable t) {
                swipe.setRefreshing(false);
                Toast.makeText(ReceivableActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showDetail(final Receivable r) {
        View v = getLayoutInflater().inflate(R.layout.dialog_receivable_detail, null);
        ((TextView) v.findViewById(R.id.tvDName)).setText(Fmt.capitalize(r.customerName));
        TextView phone = v.findViewById(R.id.tvDPhone);
        if (r.phone == null || r.phone.isEmpty()) phone.setVisibility(View.GONE);
        else phone.setText(r.phone);
        ((TextView) v.findViewById(R.id.tvDAmount)).setText(Fmt.rupiah(r.amount));
        ((TextView) v.findViewById(R.id.tvDPaid)).setText(Fmt.rupiah(r.paidAmount));
        ((TextView) v.findViewById(R.id.tvDRemaining)).setText(Fmt.rupiah(r.remaining));
        ((TextView) v.findViewById(R.id.tvDDate)).setText(Fmt.dateTime(r.trxDate, null));
        ((TextView) v.findViewById(R.id.tvDDue)).setText(
                r.dueDate == null || r.dueDate.isEmpty() ? "-" : Fmt.dateTime(r.dueDate, null));
        ((TextView) v.findViewById(R.id.tvDNote)).setText(
                r.note == null || r.note.isEmpty() ? "-" : r.note);

        LinearLayout ll = v.findViewById(R.id.llPayments);
        View none = v.findViewById(R.id.tvDNoPay);
        if (r.payments != null && !r.payments.isEmpty()) {
            none.setVisibility(View.GONE);
            for (Receivable.Payment p : r.payments) {
                TextView row = new TextView(this);
                String line = Fmt.dateTime(p.paidDate, null) + "  •  " + Fmt.rupiah(p.amount);
                if (p.note != null && !p.note.isEmpty()) line += "\n" + p.note;
                row.setText(line);
                row.setTextColor(getColor(R.color.navy));
                row.setTextSize(13);
                row.setPadding(0, 8, 0, 0);
                ll.addView(row);
            }
        }

        final AlertDialog d = new AlertDialog.Builder(this).setView(v).create();
        Button pay = v.findViewById(R.id.btnDPay);
        if (r.isPaid()) pay.setVisibility(View.GONE);
        pay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
                showPay(r);
            }
        });
        v.findViewById(R.id.btnDClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
            }
        });
        v.findViewById(R.id.btnDDelete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
                confirmDelete(r);
            }
        });
        showDialog(d);
    }

    private void confirmDelete(final Receivable r) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Piutang")
                .setMessage("Hapus piutang " + Fmt.capitalize(r.customerName)
                        + "? Riwayat pembayarannya juga ikut terhapus.")
                .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface di, int w) {
                        ApiClient.get(ReceivableActivity.this).deleteReceivable(r.id).enqueue(new Callback<ApiResponse<Object>>() {
                            @Override
                            public void onResponse(Call<ApiResponse<Object>> c, Response<ApiResponse<Object>> resp) {
                                if (resp.isSuccessful()) {
                                    Toast.makeText(ReceivableActivity.this, "Piutang dihapus", Toast.LENGTH_SHORT).show();
                                    load();
                                } else {
                                    Toast.makeText(ReceivableActivity.this, ApiError.from(resp), Toast.LENGTH_LONG).show();
                                }
                            }

                            @Override
                            public void onFailure(Call<ApiResponse<Object>> c, Throwable t) {
                                Toast.makeText(ReceivableActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ---------- Catat pembayaran ----------
    private void showPay(final Receivable r) {
        View v = getLayoutInflater().inflate(R.layout.dialog_receivable_pay, null);
        final EditText etAmount = v.findViewById(R.id.etPayAmount);
        MoneyTextWatcher.attach(etAmount);
        final EditText etNote = v.findViewById(R.id.etPayNote);
        final TextView tvDate = v.findViewById(R.id.tvPayDate);
        final TextView err = v.findViewById(R.id.errPay);
        final Button save = v.findViewById(R.id.btnPaySave);
        final Calendar date = Calendar.getInstance();

        ((TextView) v.findViewById(R.id.tvPayInfo)).setText(
                Fmt.capitalize(r.customerName) + " • Sisa " + Fmt.rupiah(r.remaining));
        tvDate.setText(Fmt.displayDate(date.getTime()));

        v.findViewById(R.id.btnPayFull).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                etAmount.setText(String.valueOf((long) Math.ceil(r.remaining)));
                etAmount.setSelection(etAmount.getText().length());
            }
        });
        tvDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                DateField.pick(ReceivableActivity.this, date, new DateField.OnPicked() {
                    @Override
                    public void onPicked(Calendar c) {
                        date.setTime(c.getTime());
                        tvDate.setText(Fmt.displayDate(date.getTime()));
                    }
                });
            }
        });

        final AlertDialog d = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btnPayCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                d.dismiss();
            }
        });
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                final double amount = DateField.parseAmount(etAmount.getText().toString());
                if (amount <= 0) {
                    showErr(err, "Nominal harus lebih dari 0");
                    return;
                }
                if (amount > r.remaining) {
                    showErr(err, "Nominal melebihi sisa utang (" + Fmt.rupiah(r.remaining) + ")");
                    return;
                }
                err.setVisibility(View.GONE);
                save.setEnabled(false);

                Map<String, Object> body = new HashMap<>();
                body.put("amount", amount);
                body.put("paid_date", Fmt.apiDate(date.getTime()));
                body.put("note", etNote.getText().toString().trim());

                ApiClient.get(ReceivableActivity.this).payReceivable(r.id, body).enqueue(new Callback<ApiResponse<Receivable>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Receivable>> c, Response<ApiResponse<Receivable>> resp) {
                        save.setEnabled(true);
                        if (resp.isSuccessful()) {
                            d.dismiss();
                            Toast.makeText(ReceivableActivity.this, "Pembayaran dicatat", Toast.LENGTH_SHORT).show();
                            NotificationHelper.notifyReceivablePayment(ReceivableActivity.this,
                                    Fmt.capitalize(r.customerName), amount);
                            load();
                        } else {
                            showErr(err, ApiError.from(resp));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Receivable>> c, Throwable t) {
                        save.setEnabled(true);
                        showErr(err, ApiError.network());
                    }
                });
            }
        });
        showDialog(d);
    }

    private void showErr(TextView err, String msg) {
        err.setText(msg);
        err.setVisibility(View.VISIBLE);
    }

    private void showDialog(AlertDialog d) {
        d.show();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
    }
}

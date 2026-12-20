package com.bizku.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.Transaction;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.Fmt;
import com.bizku.app.util.DateField;
import com.bizku.app.util.Terbilang;
import com.bizku.app.util.MoneyTextWatcher;
import com.bizku.app.util.NotificationHelper;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Dipakai untuk Tambah Pemasukan dan Tambah Pengeluaran (EXTRA_TYPE). */
public class AddTransactionActivity extends AppCompatActivity {

    public static final String EXTRA_TYPE = "type"; // "income" | "expense"

    private String type;
    private final Calendar cal = Calendar.getInstance();
    private TextView tvDate;
    private EditText etCategory, etAmount, etNote;
    private Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        type = "expense".equals(getIntent().getStringExtra(EXTRA_TYPE)) ? "expense" : "income";
        boolean income = type.equals("income");

        ((TextView) findViewById(R.id.tvTitle)).setText(income ? "Tambah Pemasukan" : "Tambah Pengeluaran");
        ((TextView) findViewById(R.id.tvSubtitle)).setText(income
                ? "Catat pemasukan usaha Anda" : "Catat pengeluaran usaha Anda");
        ((TextView) findViewById(R.id.tvLabelCategory)).setText(income ? "Jenis Pemasukan" : "Jenis Pengeluaran");

        etCategory = findViewById(R.id.etCategory);
        etCategory.setHint(income ? "Contoh: Penjualan Produk" : "Contoh: Pembelian Bahan Baku");
        etAmount = findViewById(R.id.etAmount);
        MoneyTextWatcher.attach(etAmount);

        // Warna sesuai jenis: biru untuk pemasukan, oranye untuk pengeluaran
        final int accent = income ? 0xFF1675E1 : 0xFFF58220;
        findViewById(R.id.lineAmount).setBackgroundColor(accent);
        final TextView tvTerbilang = findViewById(R.id.tvTerbilang);
        tvTerbilang.setTextColor(accent);
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                tvTerbilang.setText(Terbilang.rupiah((long) DateField.parseAmount(s.toString())));
            }
        });
        etNote = findViewById(R.id.etNote);
        tvDate = findViewById(R.id.tvDate);
        btnSave = findViewById(R.id.btnSave);
        btnSave.setBackgroundResource(income ? R.drawable.bg_sav_btn_blue : R.drawable.bg_sav_btn_orange);

        tvDate.setText(Fmt.displayDate(cal.getTime()));

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.rowDate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new DatePickerDialog(AddTransactionActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int y, int m, int d) {
                        cal.set(y, m, d);
                        tvDate.setText(Fmt.displayDate(cal.getTime()));
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    private void save() {
        final String category = Fmt.capitalize(etCategory.getText().toString());
        String amountStr = etAmount.getText().toString().trim();
        if (category.isEmpty()) {
            Toast.makeText(this, "Jenis wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        final double amount;
        double parsed;
        try {
            parsed = Double.parseDouble(amountStr.replace(".", ""));
        } catch (NumberFormatException e) {
            parsed = 0;
        }
        amount = parsed;
        if (amount <= 0) {
            Toast.makeText(this, "Nominal harus lebih dari 0", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSave.setEnabled(false);
        Map<String, Object> body = new HashMap<>();
        body.put("type", type);
        body.put("category", category);
        body.put("amount", amount);
        body.put("trx_date", Fmt.apiDate(cal.getTime()));
        body.put("note", etNote.getText().toString().trim());

        ApiClient.get(this).addTransaction(body).enqueue(new Callback<ApiResponse<Transaction>>() {
            @Override
            public void onResponse(Call<ApiResponse<Transaction>> call, Response<ApiResponse<Transaction>> r) {
                btnSave.setEnabled(true);
                if (r.isSuccessful()) {
                    Toast.makeText(AddTransactionActivity.this, "Transaksi disimpan", Toast.LENGTH_SHORT).show();
                    NotificationHelper.notifyTransaction(AddTransactionActivity.this, type, category, amount);
                    finish();
                } else if (r.code() == 401) {
                    Toast.makeText(AddTransactionActivity.this, "Sesi berakhir, silakan login ulang", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(AddTransactionActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Transaction>> call, Throwable t) {
                btnSave.setEnabled(true);
                Toast.makeText(AddTransactionActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }
}

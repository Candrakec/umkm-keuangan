package com.bizku.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.AuthData;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.FieldError;
import com.bizku.app.util.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPhone, etPassword, etConfirm;
    private Button btnRegister;
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        btnRegister = findViewById(R.id.btnRegister);
        progress = findViewById(R.id.progress);

        // Hapus tanda merah saat pengguna mengetik lagi
        bindClear(etName, R.id.rowName, R.id.errName);
        bindClear(etEmail, R.id.rowEmail, R.id.errEmail);
        bindClear(etPhone, R.id.rowPhone, R.id.errPhone);
        bindClear(etPassword, R.id.rowPassword, R.id.errPassword);
        bindClear(etConfirm, R.id.rowConfirm, R.id.errConfirm);

        bindToggle(R.id.ivTogglePassword, etPassword);
        bindToggle(R.id.ivToggleConfirm, etConfirm);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.tvLogin).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doRegister();
            }
        });
    }

    private void bindToggle(int iconId, final EditText target) {
        findViewById(iconId).setOnClickListener(new View.OnClickListener() {
            boolean visible = false;

            @Override
            public void onClick(View v) {
                visible = !visible;
                target.setInputType(visible
                        ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                target.setSelection(target.getText().length());
            }
        });
    }

    private void doRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String conf = etConfirm.getText().toString();

        clearAll();
        EditText first = null;

        String eName = name.isEmpty() ? "Nama lengkap wajib diisi"
                : name.length() < 3 ? "Nama minimal 3 karakter" : null;
        String eEmail = email.isEmpty() ? "Email wajib diisi"
                : !Patterns.EMAIL_ADDRESS.matcher(email).matches() ? "Format email tidak valid" : null;
        String ePhone = phone.isEmpty() ? "Nomor HP wajib diisi"
                : phone.length() < 8 ? "Nomor HP tidak valid" : null;
        String ePass = pass.isEmpty() ? "Password wajib diisi"
                : (pass.length() < 8 || !pass.matches(".*[A-Za-z].*") || !pass.matches(".*\\d.*"))
                ? "Minimal 8 karakter, kombinasi huruf dan angka" : null;
        String eConf = conf.isEmpty() ? "Konfirmasi password wajib diisi"
                : !TextUtils.equals(pass, conf) ? "Konfirmasi password tidak sama" : null;

        if (eName != null) { mark(R.id.rowName, R.id.errName, eName); first = etName; }
        if (eEmail != null) { mark(R.id.rowEmail, R.id.errEmail, eEmail); if (first == null) first = etEmail; }
        if (ePhone != null) { mark(R.id.rowPhone, R.id.errPhone, ePhone); if (first == null) first = etPhone; }
        if (ePass != null) { mark(R.id.rowPassword, R.id.errPassword, ePass); if (first == null) first = etPassword; }
        if (eConf != null) { mark(R.id.rowConfirm, R.id.errConfirm, eConf); if (first == null) first = etConfirm; }
        if (first != null) {
            first.requestFocus();
            return;
        }

        setLoading(true);
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("email", email);
        body.put("phone", phone);
        body.put("password", pass);
        body.put("password_confirm", conf);

        ApiClient.get(this).register(body).enqueue(new Callback<ApiResponse<AuthData>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthData>> call, Response<ApiResponse<AuthData>> r) {
                setLoading(false);
                if (r.isSuccessful() && r.body() != null && r.body().data != null) {
                    new SessionManager(RegisterActivity.this).save(r.body().data, true);
                    Intent i = new Intent(RegisterActivity.this, BusinessProfileActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                } else {
                    String msg = ApiError.from(r);
                    String low = msg.toLowerCase();
                    if (low.contains("email")) {
                        mark(R.id.rowEmail, R.id.errEmail, msg);
                    } else if (low.contains("hp") || low.contains("phone") || low.contains("telepon")) {
                        mark(R.id.rowPhone, R.id.errPhone, msg);
                    } else {
                        toast(msg);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthData>> call, Throwable t) {
                setLoading(false);
                toast(ApiError.network());
            }
        });
    }

    private void mark(int rowId, int errId, String msg) {
        FieldError.show(findViewById(rowId), (TextView) findViewById(errId), msg);
    }

    private void clearAll() {
        int[][] ids = {
                {R.id.rowName, R.id.errName}, {R.id.rowEmail, R.id.errEmail}, {R.id.rowPhone, R.id.errPhone},
                {R.id.rowPassword, R.id.errPassword}, {R.id.rowConfirm, R.id.errConfirm}};
        for (int[] p : ids) FieldError.clear(findViewById(p[0]), (TextView) findViewById(p[1]));
    }

    private void bindClear(EditText et, final int rowId, final int errId) {
        FieldError.clearOnType(et, new Runnable() {
            @Override
            public void run() {
                FieldError.clear(findViewById(rowId), (TextView) findViewById(errId));
            }
        });
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!on);
    }
}

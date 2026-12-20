
package com.bizku.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.ImageView;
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

public class LoginActivity extends AppCompatActivity {

    private EditText etLogin, etPassword;
    private CheckBox cbRemember;
    private Button btnLogin;
    private View progress;
    private boolean passVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etLogin = findViewById(R.id.etLogin);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);

        ImageView toggle = findViewById(R.id.ivTogglePassword);

        // Hapus tanda merah begitu pengguna mengetik lagi
        Runnable reset = new Runnable() {
            @Override
            public void run() {
                clearErrors();
            }
        };
        FieldError.clearOnType(etLogin, reset);
        FieldError.clearOnType(etPassword, reset);

        // Tampilkan / sembunyikan password
        if (toggle != null) {
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    passVisible = !passVisible;

                    etPassword.setInputType(passVisible
                            ? InputType.TYPE_CLASS_TEXT
                              | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                            : InputType.TYPE_CLASS_TEXT
                              | InputType.TYPE_TEXT_VARIATION_PASSWORD);

                    etPassword.setSelection(etPassword.getText().length());
                }
            });
        }

        // Tombol login
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLogin();
            }
        });

        // Navigasi daftar akun
        findViewById(R.id.tvRegister).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(
                                LoginActivity.this,
                                RegisterActivity.class
                        ));
                    }
                }
        );

        // Lupa password
        View forgot = findViewById(R.id.tvForgot);

        if (forgot != null) {
            forgot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Toast.makeText(
                            LoginActivity.this,
                            "Fitur ini segera hadir",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }

    }

    private void doLogin() {
        String login = etLogin.getText().toString().trim();
        String pass = etPassword.getText().toString();

        clearErrors();
        boolean bad = false;
        if (TextUtils.isEmpty(login)) {
            FieldError.show(findViewById(R.id.rowLogin), (TextView) findViewById(R.id.errLogin),
                    "Email atau nomor HP wajib diisi");
            etLogin.requestFocus();
            bad = true;
        }
        if (TextUtils.isEmpty(pass)) {
            FieldError.show(findViewById(R.id.rowPassword), (TextView) findViewById(R.id.errPassword),
                    "Password wajib diisi");
            if (!bad) etPassword.requestFocus();
            bad = true;
        }
        if (bad) return;

        setLoading(true);

        Map<String, Object> body = new HashMap<>();
        body.put("login", login);
        body.put("password", pass);

        ApiClient.get(this).login(body).enqueue(
                new Callback<ApiResponse<AuthData>>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse<AuthData>> call,
                            Response<ApiResponse<AuthData>> r
                    ) {
                        setLoading(false);

                        if (r.isSuccessful()
                                && r.body() != null
                                && r.body().data != null) {

                            AuthData d = r.body().data;

                            new SessionManager(LoginActivity.this)
                                    .save(d, cbRemember.isChecked());

                            Class<?> next = d.hasBusiness
                                    ? MainActivity.class
                                    : BusinessProfileActivity.class;

                            Intent i = new Intent(
                                    LoginActivity.this,
                                    next
                            );

                            i.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(i);

                        } else if (r.code() == 400 || r.code() == 401 || r.code() == 422) {
                            // Email/HP atau password salah: tandai kedua kolom merah
                            FieldError.show(findViewById(R.id.rowLogin), (TextView) findViewById(R.id.errLogin), "");
                            findViewById(R.id.errLogin).setVisibility(View.GONE);
                            FieldError.show(findViewById(R.id.rowPassword), (TextView) findViewById(R.id.errPassword),
                                    "Email/nomor HP atau password salah");
                        } else {
                            Toast.makeText(
                                    LoginActivity.this,
                                    ApiError.from(r),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<AuthData>> call,
                            Throwable t
                    ) {
                        setLoading(false);

                        Toast.makeText(
                                LoginActivity.this,
                                ApiError.network(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void clearErrors() {
        FieldError.clear(findViewById(R.id.rowLogin), (TextView) findViewById(R.id.errLogin));
        FieldError.clear(findViewById(R.id.rowPassword), (TextView) findViewById(R.id.errPassword));
    }

    private void setLoading(boolean on) {
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!on);
    }
}

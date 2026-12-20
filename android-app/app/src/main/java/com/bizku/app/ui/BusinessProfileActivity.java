package com.bizku.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bizku.app.R;
import com.bizku.app.model.ApiResponse;
import com.bizku.app.net.ApiClient;
import com.bizku.app.net.ApiError;
import com.bizku.app.util.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Halaman pertama setelah login/daftar bila user belum punya profil usaha. */
public class BusinessProfileActivity extends AppCompatActivity {

    private EditText etBusiness;
    private Button btnSave;
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_business_profile);

        etBusiness = findViewById(R.id.etBusiness);
        btnSave = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);

        // Kembali = keluar akun (user belum boleh masuk tanpa profil usaha)
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new SessionManager(BusinessProfileActivity.this).clear();
                Intent i = new Intent(BusinessProfileActivity.this, LoginActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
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
        final String name = etBusiness.getText().toString().trim();
        if (name.length() < 2) {
            Toast.makeText(this, "Nama usaha wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }

        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);
        Map<String, Object> body = new HashMap<>();
        body.put("business_name", name);

        ApiClient.get(this).saveBusiness(body).enqueue(new Callback<ApiResponse<Map<String, String>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, String>>> call,
                                   Response<ApiResponse<Map<String, String>>> r) {
                progress.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                if (r.isSuccessful()) {
                    new SessionManager(BusinessProfileActivity.this).setBusiness(name);
                    Intent i = new Intent(BusinessProfileActivity.this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                } else {
                    Toast.makeText(BusinessProfileActivity.this, ApiError.from(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, String>>> call, Throwable t) {
                progress.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Toast.makeText(BusinessProfileActivity.this, ApiError.network(), Toast.LENGTH_LONG).show();
            }
        });
    }
}

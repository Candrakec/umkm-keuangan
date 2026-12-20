package com.bizku.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.bizku.app.R;
import com.bizku.app.util.SessionManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                SessionManager s = new SessionManager(SplashActivity.this);
                Class<?> target;
                if (!s.isLoggedIn()) target = LoginActivity.class;
                else if (!s.hasBusiness()) target = BusinessProfileActivity.class;
                else target = MainActivity.class;
                startActivity(new Intent(SplashActivity.this, target));
                finish();
            }
        }, 1800);
    }
}

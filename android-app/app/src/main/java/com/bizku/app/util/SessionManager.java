package com.bizku.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.bizku.app.model.AuthData;

public class SessionManager {
    private static final String PREF = "bizku_session";
    private final SharedPreferences sp;

    public SessionManager(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void save(AuthData d, boolean remember) {
        SharedPreferences.Editor e = sp.edit();
        if (d.token != null) e.putString("token", d.token);
        e.putBoolean("remember", remember);
        if (d.user != null) {
            e.putString("name", d.user.name);
            e.putString("email", d.user.email);
        }
        e.putBoolean("has_business", d.hasBusiness);
        e.putString("business_name", d.businessName);
        e.apply();
    }

    public void setBusiness(String name) {
        sp.edit().putBoolean("has_business", true).putString("business_name", name).apply();
    }

    public String getToken() {
        return sp.getString("token", null);
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public boolean hasBusiness() {
        return sp.getBoolean("has_business", false);
    }

    public String getBusinessName() {
        return sp.getString("business_name", "");
    }

    public String getName() {
        return sp.getString("name", "");
    }

    public String getEmail() {
        return sp.getString("email", "");
    }

    public void clear() {
        sp.edit().clear().apply();
    }
}

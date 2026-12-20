package com.bizku.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Pengaturan notifikasi + riwayat notifikasi (disimpan lokal di HP). */
public class NotificationStore {

    public static class Item {
        public String type;     // income, expense, receivable, receivable_pay, saving_deposit, saving_withdraw
        public String title;
        public String message;
        public long time;
        public boolean read;
    }

    private static final String PREF = "bizku_notif";
    private static final int MAX_ITEMS = 100;
    private final SharedPreferences sp;

    public NotificationStore(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public boolean isEnabled() {
        return sp.getBoolean("enabled", false);
    }

    public void setEnabled(boolean on) {
        sp.edit().putBoolean("enabled", on).apply();
    }

    public void add(String type, String title, String message) {
        List<Item> list = list();
        Item it = new Item();
        it.type = type;
        it.title = title;
        it.message = message;
        it.time = System.currentTimeMillis();
        it.read = false;
        list.add(0, it);
        while (list.size() > MAX_ITEMS) list.remove(list.size() - 1);
        save(list);
    }

    public List<Item> list() {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("items", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.type = o.optString("type");
                it.title = o.optString("title");
                it.message = o.optString("message");
                it.time = o.optLong("time");
                it.read = o.optBoolean("read");
                out.add(it);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public int unreadCount() {
        int n = 0;
        for (Item it : list()) if (!it.read) n++;
        return n;
    }

    public void markAllRead() {
        List<Item> list = list();
        for (Item it : list) it.read = true;
        save(list);
    }

    /** Hapus riwayat (pengaturan aktif/nonaktif tetap). */
    public void clearHistory() {
        sp.edit().remove("items").apply();
    }

    private void save(List<Item> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Item it : list) {
                JSONObject o = new JSONObject();
                o.put("type", it.type);
                o.put("title", it.title);
                o.put("message", it.message);
                o.put("time", it.time);
                o.put("read", it.read);
                arr.put(o);
            }
        } catch (JSONException ignored) {
        }
        sp.edit().putString("items", arr.toString()).apply();
    }
}

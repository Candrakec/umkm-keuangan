package com.bizku.app.net;

import com.bizku.app.model.ApiResponse;
import com.google.gson.Gson;

import retrofit2.Response;

public class ApiError {
    /** Ambil pesan error dari respons non-2xx. */
    public static String from(Response<?> r) {
        try {
            if (r.errorBody() != null) {
                ApiResponse<?> e = new Gson().fromJson(r.errorBody().charStream(), ApiResponse.class);
                if (e != null && e.message != null) return e.message;
            }
        } catch (Exception ignored) {
        }
        return "Terjadi kesalahan (" + r.code() + ")";
    }

    public static String network() {
        return "Tidak dapat terhubung ke server. Periksa koneksi internet Anda.";
    }
}

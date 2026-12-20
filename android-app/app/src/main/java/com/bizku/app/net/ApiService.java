package com.bizku.app.net;

import com.bizku.app.model.ApiResponse;
import com.bizku.app.model.AuthData;
import com.bizku.app.model.DashboardData;
import com.bizku.app.model.Receivable;
import com.bizku.app.model.Saving;
import com.bizku.app.model.Transaction;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("api/register")
    Call<ApiResponse<AuthData>> register(@Body Map<String, Object> body);

    @POST("api/login")
    Call<ApiResponse<AuthData>> login(@Body Map<String, Object> body);

    @POST("api/logout")
    Call<ApiResponse<Object>> logout();

    @GET("api/profile")
    Call<ApiResponse<AuthData>> profile();

    @POST("api/business")
    Call<ApiResponse<Map<String, String>>> saveBusiness(@Body Map<String, Object> body);

    @GET("api/dashboard")
    Call<ApiResponse<DashboardData>> dashboard(@Query("range") String range);

    @POST("api/transactions")
    Call<ApiResponse<Transaction>> addTransaction(@Body Map<String, Object> body);

    /** Daftar transaksi. month = "yyyy-MM" (opsional; null = semua). */
    @GET("api/transactions")
    Call<ApiResponse<List<Transaction>>> transactions(@Query("month") String month);

    // ---------- Piutang (utang pelanggan) ----------
    @GET("api/receivables")
    Call<ApiResponse<Receivable.ListData>> receivables(@Query("status") String status);

    @GET("api/receivables/{id}")
    Call<ApiResponse<Receivable>> receivable(@Path("id") int id);

    @POST("api/receivables")
    Call<ApiResponse<Receivable>> addReceivable(@Body Map<String, Object> body);

    @POST("api/receivables/{id}/pay")
    Call<ApiResponse<Receivable>> payReceivable(@Path("id") int id, @Body Map<String, Object> body);

    @DELETE("api/receivables/{id}")
    Call<ApiResponse<Object>> deleteReceivable(@Path("id") int id);

    // ---------- Tabungan ----------
    @GET("api/savings")
    Call<ApiResponse<Saving.ListData>> savings();

    @POST("api/savings")
    Call<ApiResponse<Saving>> addSaving(@Body Map<String, Object> body);

    @DELETE("api/savings/{id}")
    Call<ApiResponse<Object>> deleteSaving(@Path("id") int id);
}

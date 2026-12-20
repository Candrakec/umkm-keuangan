package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Satu catatan tabungan (setor / tarik). */
public class Saving {
    @SerializedName("id")
    public int id;
    @SerializedName("type")
    public String type; // "deposit" | "withdraw"
    @SerializedName("title")
    public String title;
    @SerializedName("amount")
    public double amount;
    @SerializedName("sv_date")
    public String svDate;
    @SerializedName("note")
    public String note;

    public boolean isDeposit() {
        return "deposit".equals(type);
    }

    /** Respons GET api/savings. */
    public static class ListData {
        @SerializedName("balance")
        public double balance;
        @SerializedName("total_deposit")
        public double totalDeposit;
        @SerializedName("total_withdraw")
        public double totalWithdraw;
        @SerializedName("items")
        public List<Saving> items;
    }
}

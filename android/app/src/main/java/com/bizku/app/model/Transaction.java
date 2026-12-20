package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

public class Transaction {
    @SerializedName("id")
    public int id;
    @SerializedName("type")
    public String type; // "income" | "expense"
    @SerializedName("category")
    public String category;
    @SerializedName("amount")
    public double amount;
    @SerializedName("trx_date")
    public String trxDate; // yyyy-MM-dd
    @SerializedName("time")
    public String time;    // HH:mm
    @SerializedName("note")
    public String note;

    public boolean isIncome() {
        return "income".equals(type);
    }
}

package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Piutang = utang pelanggan. */
public class Receivable {
    @SerializedName("id")
    public int id;
    @SerializedName("customer_name")
    public String customerName;
    @SerializedName("phone")
    public String phone;
    @SerializedName("amount")
    public double amount;
    @SerializedName("paid_amount")
    public double paidAmount;
    @SerializedName("remaining")
    public double remaining;
    @SerializedName("trx_date")
    public String trxDate;
    @SerializedName("due_date")
    public String dueDate;
    @SerializedName("note")
    public String note;
    @SerializedName("status")
    public String status; // "unpaid" | "paid"
    @SerializedName("overdue")
    public boolean overdue;
    @SerializedName("payments")
    public List<Payment> payments; // hanya terisi pada detail

    public boolean isPaid() {
        return "paid".equals(status);
    }

    public static class Payment {
        @SerializedName("id")
        public int id;
        @SerializedName("amount")
        public double amount;
        @SerializedName("paid_date")
        public String paidDate;
        @SerializedName("note")
        public String note;
    }

    /** Respons GET api/receivables. */
    public static class ListData {
        @SerializedName("summary")
        public Summary summary;
        @SerializedName("items")
        public List<Receivable> items;
    }

    public static class Summary {
        @SerializedName("total")
        public double total;
        @SerializedName("paid")
        public double paid;
        @SerializedName("remaining")
        public double remaining;
        @SerializedName("unpaid_count")
        public int unpaidCount;
    }
}

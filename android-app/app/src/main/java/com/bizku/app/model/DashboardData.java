package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class DashboardData {
    @SerializedName("business_name")
    public String businessName;
    @SerializedName("balance")
    public double balance;
    @SerializedName("income_month")
    public double incomeMonth;
    @SerializedName("expense_month")
    public double expenseMonth;
    @SerializedName("growth_percent")
    public double growthPercent;
    @SerializedName("chart")
    public Chart chart;
    @SerializedName("recent")
    public List<Transaction> recent;

    public static class Chart {
        @SerializedName("labels")
        public List<String> labels;
        @SerializedName("income")
        public List<Double> income;
        @SerializedName("expense")
        public List<Double> expense;
    }
}

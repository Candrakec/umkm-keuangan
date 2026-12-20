package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

public class ApiResponse<T> {
    @SerializedName("status")
    public boolean status;
    @SerializedName("message")
    public String message;
    @SerializedName("data")
    public T data;
    @SerializedName("errors")
    public Map<String, String> errors;
}

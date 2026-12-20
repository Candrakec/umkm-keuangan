package com.bizku.app.model;

import com.google.gson.annotations.SerializedName;

public class AuthData {
    @SerializedName("token")
    public String token;
    @SerializedName("user")
    public User user;
    @SerializedName("has_business")
    public boolean hasBusiness;
    @SerializedName("business_name")
    public String businessName;

    public static class User {
        @SerializedName("id")
        public int id;
        @SerializedName("name")
        public String name;
        @SerializedName("email")
        public String email;
        @SerializedName("phone")
        public String phone;
    }
}

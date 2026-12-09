package com.fechup.response;

import java.util.Map;

public class LoginResponse {
    private String token;
    private Map<String, Object> admin;

    public LoginResponse(String token, Map<String, Object> admin) {
        this.token = token;
        this.admin = admin;
    }

    // Getters y Setters
    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Map<String, Object> getAdmin() {
        return admin;
    }

    public void setAdmin(Map<String, Object> admin) {
        this.admin = admin;
    }
}

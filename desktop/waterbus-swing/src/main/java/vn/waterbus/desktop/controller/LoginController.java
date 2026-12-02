package vn.waterbus.desktop.controller;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.model.Session;
import vn.waterbus.desktop.service.ApiClient;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

public final class LoginController {
    private final ApiClient api;
    public LoginController(ApiClient api) { this.api = api; }
    public Session login(String email, char[] password) {
        JsonNode result = api.login(email, password);
        JsonNode user = result.path("user");
        Set<String> roles = values(user.path("roles"));
        Instant expires = result.hasNonNull("expiresAt") ? Instant.parse(result.path("expiresAt").asText()) : null;
        Session session = new Session(result.path("accessToken").asText(), user.path("account").path("email").asText(email), roles, values(user.path("permissions")), expires);
        api.setSession(session);
        if (!roles.contains("NHAN_VIEN") && !roles.contains("QUAN_TRI_VIEN")) {
            api.logout();
            throw new IllegalArgumentException("Tài khoản này không có vai trò Admin hoặc Nhân viên.");
        }
        return session;
    }
    private Set<String> values(JsonNode array) { Set<String> result = new HashSet<>(); if (array.isArray()) array.forEach(n -> result.add(n.asText())); return result; }
}

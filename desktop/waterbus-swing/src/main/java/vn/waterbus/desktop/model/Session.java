package vn.waterbus.desktop.model;

import java.time.Instant;
import java.util.Set;

public record Session(String token, String email, Set<String> roles, Set<String> permissions, Instant expiresAt) {
    public boolean admin() { return roles.contains("QUAN_TRI_VIEN"); }
    public boolean has(String permission) { return admin() || permissions.contains(permission); }
    public boolean expired() { return expiresAt != null && Instant.now().isAfter(expiresAt); }
}

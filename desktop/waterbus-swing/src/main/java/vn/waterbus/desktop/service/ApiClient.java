package vn.waterbus.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.model.Session;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** REST-only client. It never opens a database connection. */
public final class ApiClient {
    public static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final String baseUrl;
    private volatile Session session;

    public ApiClient(String baseUrl) { this.baseUrl = trimSlash(baseUrl); }
    public Session session() { return session; }
    public void setSession(Session session) { this.session = session; }
    public String baseUrl() { return baseUrl; }

    public JsonNode login(String email, char[] password) {
        ObjectNode body = JSON.createObjectNode().put("email", email).put("password", new String(password));
        return request("POST", "/auth/login", body);
    }
    public JsonNode get(String path) { return request("GET", path, null); }
    public JsonNode post(String path, JsonNode body) { return request("POST", path, body); }
    public JsonNode put(String path, JsonNode body) { return request("PUT", path, body); }
    public JsonNode patch(String path, JsonNode body) { return request("PATCH", path, body); }
    public JsonNode delete(String path) { return request("DELETE", path, null); }
    public void logout() {
        try { if (session != null) post("/auth/logout", JSON.createObjectNode()); }
        finally { session = null; }
    }

    public List<JsonNode> allPages(String path) {
        List<JsonNode> result = new ArrayList<>();
        for (int page = 0; page < 10_000; page++) {
            JsonNode body = get(path + (path.contains("?") ? "&" : "?") + "page=" + page + "&size=100");
            JsonNode items = body.path("items");
            if (!items.isArray()) {
                if (body.isArray()) body.forEach(result::add);
                return result;
            }
            items.forEach(result::add);
            if (result.size() >= body.path("total").asInt(result.size()) || items.isEmpty()) return result;
        }
        throw new IllegalStateException("API trả về quá nhiều trang dữ liệu.");
    }

    private JsonNode request(String method, String path, JsonNode body) {
        Session active = session;
        if (active != null && active.expired()) { session = null; throw new ApiException(401, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."); }
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(25))
                    .header("Accept", "application/json");
            if (body != null) builder.header("Content-Type", "application/json; charset=utf-8");
            if (active != null) builder.header("Authorization", "Bearer " + active.token());
            HttpRequest request = builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body), StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode data = response.body() == null || response.body().isBlank() ? JSON.getNodeFactory().nullNode() : JSON.readTree(response.body());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                if (response.statusCode() == 401) session = null;
                throw new ApiException(response.statusCode(), data.path("message").asText("API trả về lỗi " + response.statusCode()));
            }
            return data;
        } catch (ApiException e) { throw e; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Yêu cầu bị gián đoạn.", e); }
        catch (IOException | IllegalArgumentException e) { throw new IllegalStateException("Không kết nối được API tại " + baseUrl + ". " + e.getMessage(), e); }
    }
    private static String trimSlash(String value) { return value.endsWith("/") ? value.substring(0, value.length() - 1) : value; }
    public static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}

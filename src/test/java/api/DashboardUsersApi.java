package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import support.Payloads;

import java.util.Map;

/**
 * REST Assured client for the Admin Dashboard (SRS 6.2) and Admin User Management (SRS 6.6) endpoints,
 * plus Client registration used to create test users. It only sends requests; assertions live in the steps.
 */
public class DashboardUsersApi {

    private static RequestSpecification request(String token) {
        RequestSpecification spec = RestAssured.given().baseUri(Config.baseUrl());
        if (token != null && !token.isBlank()) {
            spec.header("Authorization", "Bearer " + token);
        }
        return spec;
    }

    public static Response getDashboardSummary(String token) {
        return request(token).get("/api/admin/dashboard/summary");
    }

    public static Response getUsers(String token, String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/users"
                : "/api/admin/users?" + queryString;
        return request(token).get(path);
    }

    public static Response deactivateUser(String token, String userId) {
        return request(token).patch("/api/admin/users/" + userId + "/deactivate");
    }

    public static Response activateUser(String token, String userId) {
        return request(token).patch("/api/admin/users/" + userId + "/activate");
    }

    public static Response registerClient(String jsonBody) {
        return request(null)
                .header("X-Requested-With", "XMLHttpRequest")
                .contentType(ContentType.JSON)
                .body(jsonBody)
                .post("/api/client/public/auth/register");
    }

    public static String registerPayload(String fullName, String email, String username, String password) {
        return Payloads.load("client_register.json", Map.of(
                "fullName", fullName, "email", email, "username", username, "password", password));
    }
}

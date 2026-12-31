package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import support.PayloadLoader;

import java.util.Map;

public class CategoryApi {

    private static RequestSpecification baseRequest(String token) {
        RequestSpecification req = RestAssured.given().baseUri(Config.baseUrl());
        if (token != null && !token.isBlank()) {
            req = req.header("Authorization", "Bearer " + token);
        }
        return req;
    }

    public static Response loginAsAdmin(String username, String password) {
        String body = PayloadLoader.load("payloads/login.json",
                Map.of("username", username, "password", password));
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/admin/auth/login");
    }

    public static Response loginAsClient(String username, String password) {
        String body = PayloadLoader.load("payloads/login.json",
                Map.of("username", username, "password", password));
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/client/public/auth/login");
    }

    public static String categoryPayload(String name, String parentId) {
        return PayloadLoader.load("payloads/category.json",
                Map.of("name", name, "parentId", parentId == null ? "null" : parentId));
    }

    public static Response getCategories(String token, String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/categories"
                : "/api/admin/categories?" + queryString;
        return baseRequest(token).get(path);
    }

    public static Response getCategoryById(String token, String id) {
        return baseRequest(token).get("/api/admin/categories/" + id);
    }

    public static Response createCategory(String token, String jsonBody) {
        return baseRequest(token)
                .contentType(ContentType.JSON)
                .body(jsonBody)
                .post("/api/admin/categories");
    }

    public static Response updateCategory(String token, String id, String jsonBody) {
        return baseRequest(token)
                .contentType(ContentType.JSON)
                .body(jsonBody)
                .put("/api/admin/categories/" + id);
    }

    public static Response deleteCategory(String token, String id) {
        return baseRequest(token).delete("/api/admin/categories/" + id);
    }
}

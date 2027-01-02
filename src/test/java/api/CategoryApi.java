package api;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import support.Payloads;

import java.util.Map;

public class CategoryApi {

    public static Response loginAsAdmin(String username, String password) {
        String body = Payloads.load("login.json",
                Map.of("username", username, "password", password));
        return RestAssured.given()
                .spec(ApiClient.jsonSpec(null))
                .body(body)
                .post("/api/admin/auth/login");
    }

    public static Response loginAsClient(String username, String password) {
        String body = Payloads.load("login.json",
                Map.of("username", username, "password", password));
        return RestAssured.given()
                .spec(ApiClient.jsonSpec(null))
                .body(body)
                .post("/api/client/public/auth/login");
    }

    public static String categoryPayload(String name, String parentId) {
        return Payloads.load("category.json",
                Map.of("name", name, "parentId", parentId == null ? "null" : parentId));
    }

    public static Response getCategories(String token, String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/categories"
                : "/api/admin/categories?" + queryString;
        return RestAssured.given().spec(ApiClient.spec(token)).get(path);
    }

    public static Response getCategoryById(String token, String id) {
        return RestAssured.given().spec(ApiClient.spec(token)).get("/api/admin/categories/" + id);
    }

    public static Response createCategory(String token, String jsonBody) {
        return RestAssured.given()
                .spec(ApiClient.jsonSpec(token))
                .body(jsonBody)
                .post("/api/admin/categories");
    }

    public static Response updateCategory(String token, String id, String jsonBody) {
        return RestAssured.given()
                .spec(ApiClient.jsonSpec(token))
                .body(jsonBody)
                .put("/api/admin/categories/" + id);
    }

    public static Response deleteCategory(String token, String id) {
        return RestAssured.given().spec(ApiClient.spec(token)).delete("/api/admin/categories/" + id);
    }
}

package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.Map;

public class CategoryApi {

    public static Response loginAsAdmin(String username, String password) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .contentType(ContentType.JSON)
                .body(Map.of("username", username, "password", password))
                .post("/api/admin/auth/login");
    }

    public static Response getCategories(String token, String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/categories"
                : "/api/admin/categories?" + queryString;
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .get(path);
    }

    public static Response createCategory(String token, String jsonBody) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(jsonBody)
                .post("/api/admin/categories");
    }

    public static Response deleteCategory(String token, String id) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .delete("/api/admin/categories/" + id);
    }
}

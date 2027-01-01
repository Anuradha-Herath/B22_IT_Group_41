package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.Map;

public class ClientPublicApi {

    public static Response register(String jsonBody) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .contentType(ContentType.JSON)
                .body(jsonBody)
                .post("/api/client/public/auth/register");
    }

    public static Response getCategories() {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .get("/api/client/public/categories");
    }

    public static Response getPlants(Map<String, ?> queryParameters) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .queryParams(queryParameters)
                .get("/api/client/public/plants");
    }

    public static Response getPlant(String id) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .get("/api/client/public/plants/" + id);
    }
}

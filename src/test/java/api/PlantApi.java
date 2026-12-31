package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.http.Method;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

/** REST Assured client for the plant, sale and client-login endpoints. It only sends requests; assertions live in the step classes. */
public class PlantApi {

    public static Response send(String token, String method, String path, String body) {
        RequestSpecification spec = RestAssured.given().baseUri(Config.baseUrl());
        if (token != null) {
            spec.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            spec.contentType(ContentType.JSON).body(body);
        }
        return spec.request(Method.valueOf(method.toUpperCase()), path);
    }

    public static Response loginAsClient(String username, String password) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .contentType(ContentType.JSON)
                .body(Map.of("username", username, "password", password))
                .post("/api/client/public/auth/login");
    }

    public static Response getPlants(String token, String queryString) {
        return send(token, "GET", "/api/admin/plants?" + queryString, null);
    }

    public static Response getPlant(String token, String id) {
        return send(token, "GET", "/api/admin/plants/" + id, null);
    }

    public static Response createPlant(String token, String jsonBody) {
        return send(token, "POST", "/api/admin/plants", jsonBody);
    }

    public static Response deletePlant(String token, String id) {
        return send(token, "DELETE", "/api/admin/plants/" + id, null);
    }

    public static Response getSales(String token) {
        return send(token, "GET", "/api/admin/sales?size=100", null);
    }

    public static Response createSale(String token, String plantId, int quantity) {
        return send(token, "POST", "/api/admin/sales", "{\"plantId\":" + plantId + ",\"quantity\":" + quantity + "}");
    }

    public static Response deleteSale(String token, String id) {
        return send(token, "DELETE", "/api/admin/sales/" + id, null);
    }
}

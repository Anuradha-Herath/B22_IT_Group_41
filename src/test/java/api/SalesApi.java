package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public final class SalesApi {

    private SalesApi() {
    }

    private static RequestSpecification request(String token) {
        RequestSpecification request = RestAssured.given().baseUri(Config.baseUrl());
        if (token != null && !token.isBlank()) {
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    public static Response getSales(String token, String query) {
        String path = "/api/admin/sales";
        if (query != null && !query.isBlank()) {
            path += "?" + query;
        }
        return request(token).get(path);
    }

    public static Response createSale(String token, String payload) {
        return request(token).contentType(ContentType.JSON).body(payload).post("/api/admin/sales");
    }

    public static Response deleteSale(String token, String id) {
        return request(token).delete("/api/admin/sales/" + id);
    }

    public static Response getInStockPlants(String token) {
        return request(token).get("/api/admin/plants/in-stock");
    }
}

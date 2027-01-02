package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public final class ClientProtectedApi {

    private ClientProtectedApi() {
    }

    private static RequestSpecification request(String token) {
        RequestSpecification request = RestAssured.given().baseUri(Config.baseUrl());
        if (token != null && !token.isBlank()) {
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    public static Response getBuyInfo(String token, String plantId) {
        return request(token).get("/api/client/plants/" + plantId + "/buy-info");
    }

    public static Response purchase(String token, String payload) {
        return request(token).contentType(ContentType.JSON)
                .body(payload)
                .post("/api/client/purchases");
    }

    public static Response getPurchases(String token, String query) {
        String path = "/api/client/purchases";
        if (query != null && !query.isBlank()) {
            path += "?" + query;
        }
        return request(token).get(path);
    }

    public static Response getAccount(String token) {
        return request(token).get("/api/client/me");
    }
}

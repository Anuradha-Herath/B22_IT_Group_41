package api;

import io.restassured.RestAssured;
import io.restassured.response.Response;

public final class SalesApi {

    private SalesApi() {
    }

    public static Response getSales(String token, String query) {
        String path = "/api/admin/sales";
        if (query != null && !query.isBlank()) {
            path += "?" + query;
        }
        return RestAssured.given().spec(ApiClient.spec(token)).get(path);
    }

    public static Response createSale(String token, String payload) {
        return RestAssured.given().spec(ApiClient.jsonSpec(token)).body(payload).post("/api/admin/sales");
    }

    public static Response deleteSale(String token, String id) {
        return RestAssured.given().spec(ApiClient.spec(token)).delete("/api/admin/sales/" + id);
    }

    public static Response getInStockPlants(String token) {
        return RestAssured.given().spec(ApiClient.spec(token)).get("/api/admin/plants/in-stock");
    }
}

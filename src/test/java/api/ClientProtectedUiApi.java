package api;

import config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import support.Payloads;

import java.util.Map;

public final class ClientProtectedUiApi {
    private ClientProtectedUiApi() {
    }

    public static Response loginClient(String username, String password) {
        return CategoryApi.loginAsClient(username, password);
    }

    public static Response purchase(String token, String plantId, int quantity) {
        String payload = Payloads.load("sale_create.json", Map.of(
                "plantId", plantId,
                "quantity", String.valueOf(quantity)));
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(payload)
                .post("/api/client/purchases");
    }

    public static Response getPurchases(String token, int page, int size) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .get("/api/client/purchases?page=" + page + "&size=" + size);
    }

    public static Response getBuyInfo(String token, String plantId) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .get("/api/client/plants/" + plantId + "/buy-info");
    }

    public static Response updatePlant(String token, String plantId, String payload) {
        return RestAssured.given()
                .baseUri(Config.baseUrl())
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(payload)
                .put("/api/admin/plants/" + plantId);
    }
}

package api;

import io.restassured.RestAssured;
import io.restassured.http.Method;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/** REST Assured client for the plant and sale endpoints. It only sends requests; assertions live in the step classes. */
public class PlantApi {

    public static Response send(String token, String method, String path, String body) {
        RequestSpecification spec = (body != null)
                ? RestAssured.given().spec(ApiClient.jsonSpec(token)).body(body)
                : RestAssured.given().spec(ApiClient.spec(token));
        return spec.request(Method.valueOf(method.toUpperCase()), path);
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

    public static Response createSale(String token, String jsonBody) {
        return send(token, "POST", "/api/admin/sales", jsonBody);
    }

    public static Response deleteSale(String token, String id) {
        return send(token, "DELETE", "/api/admin/sales/" + id, null);
    }
}

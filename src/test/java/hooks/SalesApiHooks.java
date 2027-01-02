package hooks;

import api.CategoryApi;
import api.PlantApi;
import api.SalesApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.restassured.response.Response;
import support.SalesApiContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SalesApiHooks {
    private final SalesApiContext sales;

    public SalesApiHooks(SalesApiContext sales) {
        this.sales = sales;
    }

    @Before(value = "@sales_api", order = 0)
    public void snapshotData() {
        Response login = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        assertEquals(200, login.getStatusCode(), "Sales test setup could not authenticate as Admin");
        sales.setupToken = login.jsonPath().getString("data.token");
        snapshotIds(SalesApi.getSales(sales.setupToken, "size=100"), "sales", sales.existingSaleIds);
        snapshotIds(PlantApi.getPlants(sales.setupToken, "size=100"), "plants", sales.existingPlantIds);
    }

    @After(value = "@sales_api", order = 20000)
    public void removeCreatedSalesAndPlants() {
        if (sales.setupToken == null) return;
        List<String> failures = new ArrayList<>();

        List<Map<String, Object>> currentSales =
                rows(SalesApi.getSales(sales.setupToken, "size=100"), "sales");
        for (Map<String, Object> row : currentSales) {
            String id = String.valueOf(row.get("id"));
            if (!sales.existingSaleIds.contains(id)) {
                Response deleted = SalesApi.deleteSale(sales.setupToken, id);
                if (deleted.getStatusCode() != 200) {
                    failures.add("sale " + id + " (" + deleted.getStatusCode() + "): " + deleted.asString());
                }
            }
        }

        List<Map<String, Object>> currentPlants =
                rows(PlantApi.getPlants(sales.setupToken, "size=100"), "plants");
        for (Map<String, Object> row : currentPlants) {
            String id = String.valueOf(row.get("id"));
            if (!sales.existingPlantIds.contains(id)) {
                Response deleted = PlantApi.deletePlant(sales.setupToken, id);
                if (deleted.getStatusCode() != 200) {
                    failures.add("plant " + id + " (" + deleted.getStatusCode() + "): " + deleted.asString());
                }
            }
        }

        assertTrue(failures.isEmpty(), "Could not clean up sales test records: " + String.join("; ", failures));
    }

    private void snapshotIds(Response response, String entity, Set<String> ids) {
        for (Map<String, Object> row : rows(response, entity)) {
            ids.add(String.valueOf(row.get("id")));
        }
    }

    private List<Map<String, Object>> rows(Response response, String entity) {
        assertEquals(200, response.getStatusCode(),
                "Could not read " + entity + " during sales test setup/cleanup: " + response.asString());
        String path = entity.equals("sales") ? "data.content" : "data.content";
        return response.jsonPath().getList(path);
    }
}

package hooks;

import api.CategoryApi;
import api.ClientProtectedUiApi;
import api.PlantApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.restassured.response.Response;
import support.ClientProtectedUiContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ClientProtectedUiHooks {
    private final ClientProtectedUiContext context;

    public ClientProtectedUiHooks(ClientProtectedUiContext context) {
        this.context = context;
    }

    @Before(value = "@m6-ui", order = 0)
    public void authenticateAdminForFixtures() {
        Response login = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("M6 UI setup could not authenticate as Admin: " + login.asString());
        }
        context.setupToken = login.jsonPath().getString("data.token");
        if (context.setupToken == null || context.setupToken.isBlank()) {
            throw new IllegalStateException("M6 UI setup Admin login returned no token");
        }
    }

    @After(value = "@m6-ui", order = 30000)
    public void cleanM6UiFixtures() {
        if (context.setupToken == null || context.setupToken.isBlank()) {
            return;
        }

        List<String> failures = new ArrayList<>();
        collectPurchasesForTestPlants(failures);
        for (String id : context.purchaseIds) {
            Response deleted = PlantApi.deleteSale(context.setupToken, id);
            if (deleted.getStatusCode() != 200 && deleted.getStatusCode() != 404) {
                failures.add("purchase " + id + " returned " + deleted.getStatusCode()
                        + ": " + deleted.asString());
            }
        }
        for (ClientProtectedUiContext.PlantFixture plant : context.plants.values()) {
            Response deleted = PlantApi.deletePlant(context.setupToken, plant.id());
            if (deleted.getStatusCode() != 200) {
                failures.add("plant " + plant.id() + " returned " + deleted.getStatusCode()
                        + ": " + deleted.asString());
            }
        }
        for (int i = context.categoryIds.size() - 1; i >= 0; i--) {
            String id = context.categoryIds.get(i);
            Response deleted = CategoryApi.deleteCategory(context.setupToken, id);
            if (deleted.getStatusCode() != 200) {
                failures.add("category " + id + " returned " + deleted.getStatusCode()
                        + ": " + deleted.asString());
            }
        }

        if (!failures.isEmpty()) {
            throw new IllegalStateException("M6 UI cleanup failed: " + String.join("; ", failures));
        }
    }

    private void collectPurchasesForTestPlants(List<String> failures) {
        Set<String> testPlantIds = new HashSet<>();
        for (ClientProtectedUiContext.PlantFixture plant : context.plants.values()) {
            testPlantIds.add(plant.id());
        }
        if (testPlantIds.isEmpty()) {
            return;
        }

        for (String token : context.clientTokens.values()) {
            Response response = ClientProtectedUiApi.getPurchases(token, 1, 100);
            if (response.getStatusCode() != 200) {
                failures.add("could not enumerate M6 Client purchases: " + response.getStatusCode()
                        + " " + response.asString());
                continue;
            }
            List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
            if (rows == null) {
                failures.add("M6 Client purchase response omitted data.content");
                continue;
            }
            for (Map<String, Object> row : rows) {
                if (testPlantIds.contains(String.valueOf(row.get("plantId")))) {
                    context.purchaseIds.add(String.valueOf(row.get("id")));
                }
            }
        }
    }
}

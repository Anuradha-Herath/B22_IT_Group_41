package hooks;

import api.CategoryApi;
import api.PlantApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.restassured.response.Response;
import support.Payloads;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

public class ClientPublicApiHooks {
    private String adminToken;
    private final Deque<String> createdCategoryIds = new ArrayDeque<>();
    private final Deque<String> createdPlantIds = new ArrayDeque<>();

    @Before(value = "@client-public-fixture", order = 0)
    public void createCatalogFixtures(Scenario scenario) {
        Response login = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("Admin fixture login failed: " + login.getStatusCode());
        }
        adminToken = login.jsonPath().getString("data.token");
        if (adminToken == null || adminToken.isBlank()) {
            throw new IllegalStateException("Admin fixture login returned no token");
        }

        String mainId = createCategory("M5Main", null);
        String leafAId = createCategory("M5LeafA", mainId);
        String leafBId = createCategory("M5LeafB", mainId);

        if (scenario.getSourceTagNames().contains("@TC_M5_API_014")) {
            for (int i = 1; i <= 13; i++) {
                createPlant(String.format("M5 Plant %02d", i), i % 2 == 0 ? leafBId : leafAId,
                        String.valueOf(10 + i), 10);
            }
        } else if (scenario.getSourceTagNames().contains("@TC_M5_API_015")) {
            createPlant("M5 Plant 01", leafAId, "11", 10);
        }
    }

    @After(value = "@client-public-fixture", order = 20000)
    public void removeCatalogFixtures() {
        while (!createdPlantIds.isEmpty()) {
            String id = createdPlantIds.pop();
            Response response = PlantApi.deletePlant(adminToken, id);
            if (response.getStatusCode() != 200) {
                throw new IllegalStateException("Could not remove test plant " + id + ": "
                        + response.getStatusCode() + " " + response.asString());
            }
        }
        while (!createdCategoryIds.isEmpty()) {
            String id = createdCategoryIds.pop();
            Response response = CategoryApi.deleteCategory(adminToken, id);
            if (response.getStatusCode() != 200) {
                throw new IllegalStateException("Could not remove test category " + id + ": "
                        + response.getStatusCode() + " " + response.asString());
            }
        }
    }

    private String createCategory(String name, String parentId) {
        Response response = CategoryApi.createCategory(adminToken, CategoryApi.categoryPayload(name, parentId));
        if (response.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create test category " + name + ": "
                    + response.getStatusCode() + " " + response.asString());
        }
        String id = response.jsonPath().getString("data.id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Category creation returned no ID for " + name);
        }
        createdCategoryIds.push(id);
        return id;
    }

    private void createPlant(String name, String categoryId, String price, int quantity) {
        String body = Payloads.load("plant_create.json", Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", String.valueOf(quantity)));
        Response response = PlantApi.createPlant(adminToken, body);
        if (response.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create test plant " + name + ": "
                    + response.getStatusCode() + " " + response.asString());
        }
        String id = response.jsonPath().getString("data.id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Plant creation returned no ID for " + name);
        }
        createdPlantIds.push(id);
    }
}

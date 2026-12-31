package steps;

import api.CategoryApi;
import api.PlantApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;
import support.Payloads;
import support.PlantContext;
import support.TestContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plant Management steps used by both the API and the UI features.
 * Login, status code, message and field-error steps come from the shared ApiSteps class.
 * Every assertion is a JUnit 5 assertion on an extracted Response.
 */
public class PlantApiSteps {

    private final TestContext ctx;
    private final PlantContext plants;

    public PlantApiSteps(TestContext ctx, PlantContext plants) {
        this.ctx = ctx;
        this.plants = plants;
    }

    // ------------------------------------------------------------------ Given / And: authentication and test data

    @And("a client is authenticated")
    public void aClientIsAuthenticated() {
        Response login = PlantApi.loginAsClient(Config.clientUsername(), Config.clientPassword());
        assertEquals(200, login.getStatusCode(), "Client login failed");
        plants.clientToken = login.jsonPath().getString("data.token");
    }

    @And("the main category {string} exists")
    public void theMainCategoryExists(String name) {
        ensureCategory(name, null);
    }

    @And("the main category {string} exists with the sub-categories {string}")
    public void theMainCategoryExistsWithSubCategories(String name, String subCategories) {
        ensureCategory(name, null);
        for (String sub : split(subCategories)) {
            ensureCategory(sub, name);
        }
    }

    @And("these plants exist:")
    public void thesePlantsExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            createPlant(row.get("name"), row.get("category"), row.get("price"), Integer.parseInt(row.get("quantity")));
        }
    }

    @And("{int} plants with the name prefix {string} exist in the sub-category {string}")
    public void numberedPlantsExist(int count, String prefix, String subCategory) {
        for (int i = 1; i <= count; i++) {
            createPlant(String.format("%s %02d", prefix, i), subCategory, "10.00", 10);
        }
    }

    @And("the plant {string} has been sold in a sale of quantity {int}")
    public void thePlantHasBeenSold(String plantName, int quantity) {
        String body = Payloads.load("sale_create.json",
                Map.of("plantId", plants.resolve("[plant " + plantName + "]"), "quantity", String.valueOf(quantity)));
        Response sale = PlantApi.createSale(plants.setupToken, body);
        assertEquals(201, sale.getStatusCode(), "Precondition failed: could not record the sale. " + sale.asString());
    }

    // ------------------------------------------------------------------ When: the single request under test

    @When("the {word} sends a {word} request to {string}")
    public void sendRequest(String role, String method, String path) {
        send(role, method, path, null);
    }

    @When("the {word} sends a {word} request to {string} with the payload {string} and the values:")
    public void sendRequestWithPayload(String role, String method, String path, String payloadFile, DataTable values) {
        Map<String, String> resolved = new HashMap<>();
        values.asMaps().get(0).forEach((key, value) -> resolved.put(key, plants.resolve(value)));
        send(role, method, path, Payloads.load(payloadFile, resolved));
    }

    // ------------------------------------------------------------------ Then / And: response checks

    @Then("the response is JSON with success flag {word}")
    public void theResponseIsJsonWithSuccessFlag(String expected) {
        String contentType = ctx.response.getContentType();
        assertNotNull(contentType, "No Content-Type header");
        assertTrue(contentType.startsWith("application/json"), "Content-Type was " + contentType);
        assertEquals(Boolean.parseBoolean(expected), ctx.response.jsonPath().getBoolean("success"));
    }

    @And("the response has no data")
    public void theResponseHasNoData() {
        Map<String, Object> root = ctx.response.jsonPath().getMap("$");
        assertFalse(root.containsKey("data"), "The response should not contain data: " + ctx.response.asString());
    }

    @And("the plant list contains exactly the names {string}")
    public void thePlantListContainsExactlyTheNames(String names) {
        assertEquals(split(names), ctx.response.jsonPath().getList("data.content.name", String.class));
    }

    @And("the plant list contains the names {string}")
    public void thePlantListContainsTheNames(String names) {
        List<String> actual = ctx.response.jsonPath().getList("data.content.name", String.class);
        for (String expected : split(names)) {
            assertTrue(actual.contains(expected), expected + " is missing from " + actual);
        }
    }

    @And("the plant list does not contain the names {string}")
    public void thePlantListDoesNotContainTheNames(String names) {
        List<String> actual = ctx.response.jsonPath().getList("data.content.name", String.class);
        for (String unexpected : split(names)) {
            assertFalse(actual.contains(unexpected), unexpected + " must not be in " + actual);
        }
    }

    @And("every plant in the plant list belongs to one of the sub-categories {string}")
    public void everyPlantBelongsToOneOf(String subCategories) {
        List<String> allowed = split(subCategories);
        for (String category : ctx.response.jsonPath().getList("data.content.categoryName", String.class)) {
            assertTrue(allowed.contains(category), "Unexpected sub-category " + category);
        }
    }

    @And("the plant list shows page {int}, size {int}, total elements {int} and total pages {int}")
    public void thePlantListPaging(int page, int size, int totalElements, int totalPages) {
        assertEquals(page, ctx.response.jsonPath().getInt("data.page"));
        assertEquals(size, ctx.response.jsonPath().getInt("data.size"));
        assertEquals(totalElements, ctx.response.jsonPath().getInt("data.totalElements"));
        assertEquals(totalPages, ctx.response.jsonPath().getInt("data.totalPages"));
    }

    @And("the plant data belongs to the plant {string}")
    public void thePlantDataBelongsToThePlant(String plantName) {
        assertEquals(plants.resolve("[plant " + plantName + "]"), ctx.response.jsonPath().getString("data.id"));
    }

    @And("the plant data has a positive id")
    public void thePlantDataHasAPositiveId() {
        assertTrue(ctx.response.jsonPath().getInt("data.id") > 0);
    }

    @And("the plant data shows the name {string}, the category {string}, the price {string} and the quantity {int}")
    public void thePlantDataShows(String name, String category, String price, int quantity) {
        assertEquals(name, ctx.response.jsonPath().getString("data.name"));
        assertEquals(category, ctx.response.jsonPath().getString("data.categoryName"));
        assertPriceAndQuantity(ctx.response, price, quantity);
    }

    @And("the in-stock list contains {string} with stock {int}")
    public void theInStockListContains(String name, int stock) {
        List<Map<String, Object>> rows = ctx.response.jsonPath().getList("data");
        Map<String, Object> found = rows.stream().filter(r -> name.equals(r.get("name"))).findFirst().orElse(null);
        assertNotNull(found, name + " is missing from the in-stock list");
        assertEquals(stock, ((Number) found.get("quantity")).intValue());
    }

    @And("the in-stock list does not contain {string}")
    public void theInStockListDoesNotContain(String name) {
        assertFalse(ctx.response.jsonPath().getList("data.name", String.class).contains(name),
                name + " must not be in the in-stock list");
    }

    @And("the in-stock list is sorted by name")
    public void theInStockListIsSortedByName() {
        List<String> names = ctx.response.jsonPath().getList("data.name", String.class);
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        assertEquals(sorted, names);
    }

    // ------------------------------------------------------------------ And / But: stored-state checks through follow-up requests

    @And("the stored plant {string} has price {string} and quantity {int}")
    public void theStoredPlantHasPriceAndQuantity(String plantName, String price, int quantity) {
        Response stored = PlantApi.getPlant(plants.setupToken, plants.resolve("[plant " + plantName + "]"));
        assertEquals(200, stored.getStatusCode());
        assertPriceAndQuantity(stored, price, quantity);
    }

    @And("the plant {string} still exists")
    public void thePlantStillExists(String plantName) {
        Response stored = PlantApi.getPlant(plants.setupToken, plants.resolve("[plant " + plantName + "]"));
        assertEquals(200, stored.getStatusCode(), "The plant should still exist");
    }

    @And("the plant {string} no longer exists")
    public void thePlantNoLongerExists(String plantName) {
        Response stored = PlantApi.getPlant(plants.setupToken, plants.resolve("[plant " + plantName + "]"));
        assertEquals(404, stored.getStatusCode());
        assertEquals("Plant not found", stored.jsonPath().getString("message"));
    }

    @And("the number of plants named {string} is {int}")
    public void theNumberOfPlantsNamedIs(String name, int expected) {
        List<Map<String, Object>> rows = PlantApi.getPlants(plants.setupToken, "size=100&search=" + name)
                .jsonPath().getList("data.content");
        long count = rows.stream().filter(row -> name.equalsIgnoreCase(String.valueOf(row.get("name")))).count();
        assertEquals(expected, count, "Number of plants named " + name);
    }

    @And("no new plant has been created")
    public void noNewPlantHasBeenCreated() {
        List<String> created = new ArrayList<>();
        List<Map<String, Object>> rows = PlantApi.getPlants(plants.setupToken, "size=100").jsonPath().getList("data.content");
        for (Map<String, Object> row : rows) {
            String id = String.valueOf(row.get("id"));
            if (!plants.existingPlants.contains(id) && !plants.plantIds.containsValue(id)) {
                created.add(row.get("name") + " (price " + row.get("price") + ")");
            }
        }
        assertTrue(created.isEmpty(), "Plants were created although they should have been rejected: " + created);
    }

    // ------------------------------------------------------------------ helpers (not step definitions)

    private void send(String role, String method, String path, String body) {
        String token = role.equals("client") ? plants.clientToken : ctx.token;
        ctx.response = PlantApi.send(token, method, plants.resolve(path), body);
    }

    private void assertPriceAndQuantity(Response response, String price, int quantity) {
        // the raw JSON is checked so the two-decimal format (for example 12.50) is verified, not just the number
        assertTrue(response.asString().contains("\"price\":" + price), "Expected price " + price + " in " + response.asString());
        assertEquals(quantity, response.jsonPath().getInt("data.quantity"));
    }

    private void ensureCategory(String name, String parentName) {
        String parentId = parentName == null ? null : plants.resolve("[category " + parentName + "]");
        List<Map<String, Object>> rows = CategoryApi.getCategories(plants.setupToken, "size=100").jsonPath().getList("data.content");
        for (Map<String, Object> row : rows) {
            String rowParent = row.get("parentId") == null ? null : String.valueOf(row.get("parentId"));
            if (name.equalsIgnoreCase(String.valueOf(row.get("name"))) && Objects.equals(parentId, rowParent)) {
                plants.categoryIds.put(name, String.valueOf(row.get("id")));
                return;
            }
        }
        String body = Payloads.load("category_create.json", Map.of("name", name, "parentId", String.valueOf(parentId)));
        Response created = CategoryApi.createCategory(plants.setupToken, body);
        assertEquals(201, created.getStatusCode(), "Precondition failed: could not create category " + name + ". " + created.asString());
        String id = created.jsonPath().getString("data.id");
        plants.categoryIds.put(name, id);
        ctx.createdCategoryIds.push(id);   // the shared Hooks delete it after the scenario (newest first, so sub-categories go first)
    }

    private void createPlant(String name, String subCategory, String price, int quantity) {
        String body = Payloads.load("plant_create.json", Map.of("name", name,
                "categoryId", plants.resolve("[category " + subCategory + "]"), "price", price, "quantity", String.valueOf(quantity)));
        Response created = PlantApi.createPlant(plants.setupToken, body);
        assertEquals(201, created.getStatusCode(), "Precondition failed: could not create plant " + name + ". " + created.asString());
        plants.plantIds.put(name, created.jsonPath().getString("data.id"));
    }

    private List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}

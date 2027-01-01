package steps;

import api.CategoryApi;
import api.PlantApi;
import api.SalesApi;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.Payloads;
import support.SalesApiContext;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SalesApiSteps {
    private final TestContext ctx;
    private final SalesApiContext sales;

    public SalesApiSteps(TestContext ctx, SalesApiContext sales) {
        this.ctx = ctx;
        this.sales = sales;
    }

    @And("a sales plant {string} priced {string} with stock {int} exists")
    public void aSalesPlantExists(String plantName, String price, int stock) {
        ensureCategory("M4Indoor", null);
        ensureCategory("M4Ferns", "M4Indoor");

        Response lookup = PlantApi.getPlants(sales.setupToken, "size=100&search=" + plantName);
        assertEquals(200, lookup.getStatusCode(), "Could not search plants while preparing sales test data");
        List<Map<String, Object>> rows = lookup.jsonPath().getList("data.content");
        for (Map<String, Object> row : rows) {
            if (plantName.equalsIgnoreCase(String.valueOf(row.get("name")))) {
                throw new IllegalStateException("Sales test data already exists: " + plantName);
            }
        }

        String payload = Payloads.load("plant_create.json", Map.of(
                "name", plantName,
                "categoryId", sales.categoryIds.get("M4Ferns"),
                "price", price,
                "quantity", String.valueOf(stock)));
        Response created = PlantApi.createPlant(sales.setupToken, payload);
        assertEquals(201, created.getStatusCode(),
                "Could not create sales test plant " + plantName + ": " + created.asString());
        sales.plantIds.put(plantName, created.jsonPath().getString("data.id"));
    }

    @And("{int} sales for the sales plant {string} are recorded")
    public void recordNumberOfSales(int count, String plantName) {
        for (int i = 0; i < count; i++) {
            recordSale(plantName, 1);
        }
    }

    @And("the plant {string} has a sale of {int} recorded")
    public void thePlantHasASaleRecorded(String plantName, int quantity) {
        recordSale(plantName, quantity);
    }

    @When("the admin requests the sales list")
    public void adminRequestsSalesList() {
        ctx.response = SalesApi.getSales(ctx.token, "");
    }

    @When("the admin requests sales with query {string}")
    public void adminRequestsSalesWithQuery(String query) {
        ctx.response = SalesApi.getSales(ctx.token, query);
    }

    @When("the client requests the sales list")
    public void clientRequestsSalesList() {
        ctx.response = SalesApi.getSales(ctx.clientToken, "");
    }

    @When("the admin records a sale of {int} for the sales plant {string}")
    public void adminRecordsSale(int quantity, String plantName) {
        recordSale(plantName, quantity);
    }

    @When("the admin creates a sale with payload {string} and values:")
    public void adminCreatesSaleWithPayload(String fileName, DataTable table) {
        Map<String, String> values = new HashMap<>(table.asMaps().get(0));
        values.replaceAll((key, value) -> resolve(value));
        ctx.response = SalesApi.createSale(ctx.token, Payloads.load(fileName, values));
        rememberSale(values);
    }

    @When("the client records a sale of {int} for the sales plant {string}")
    public void clientRecordsSale(int quantity, String plantName) {
        String payload = Payloads.load("sale_create.json", Map.of(
                "plantId", sales.plantId(plantName), "quantity", String.valueOf(quantity)));
        ctx.response = SalesApi.createSale(ctx.clientToken, payload);
    }

    @When("the admin deletes the sale recorded for the sales plant {string}")
    public void adminDeletesRecordedSale(String plantName) {
        ctx.response = SalesApi.deleteSale(ctx.token, sales.saleId(plantName));
        sales.saleIds.remove(plantName);
    }

    @When("the admin deletes sale id {string}")
    public void adminDeletesSaleId(String id) {
        ctx.response = SalesApi.deleteSale(ctx.token, id);
    }

    @Then("the sales response contains a sale for {string} with quantity {int}, total price {string} and customer {string}")
    public void salesResponseContainsSale(String plantName, int quantity, String totalPrice, String customer) {
        assertEquals(plantName, ctx.response.jsonPath().getString("data.plantName"));
        assertEquals(quantity, ctx.response.jsonPath().getInt("data.quantity"));
        assertDecimalEquals(totalPrice, ctx.response.jsonPath().get("data.totalPrice"));
        assertEquals(customer, ctx.response.jsonPath().getString("data.customer"));
        assertTrue(ctx.response.jsonPath().getLong("data.id") > 0, "Sale ID must be positive");
    }

    @And("the sale response has a UTC sold date")
    public void saleResponseHasUtcSoldDate() {
        String soldDate = ctx.response.jsonPath().getString("data.soldDate");
        assertNotNull(soldDate, "Sale response omitted soldDate");
        assertTrue(soldDate.endsWith("Z"), "Sale date must be UTC ISO-8601: " + soldDate);
        Instant.parse(soldDate);
    }

    @And("the sales list contains at least {int} records and uses the default page size {int}")
    public void salesListContainsAtLeastAndDefaultPageSize(int minimum, int pageSize) {
        assertEquals(pageSize, ctx.response.jsonPath().getInt("data.size"));
        assertTrue(ctx.response.jsonPath().getInt("data.totalElements") >= minimum);
        assertTrue(ctx.response.jsonPath().getInt("data.totalPages") >= 2);
        assertEquals(1, ctx.response.jsonPath().getInt("data.page"));
        List<Map<String, Object>> rows = ctx.response.jsonPath().getList("data.content");
        assertEquals(pageSize, rows.size());
        Instant previous = null;
        for (Map<String, Object> row : rows) {
            assertNotNull(row.get("plantName"));
            assertNotNull(row.get("quantity"));
            assertNotNull(row.get("totalPrice"));
            assertNotNull(row.get("customer"));
            String soldDate = String.valueOf(row.get("soldDate"));
            assertTrue(soldDate.endsWith("Z"), "Sale date must end in Z: " + soldDate);
            Instant current = Instant.parse(soldDate);
            if (previous != null) {
                assertFalse(current.isAfter(previous), "Sales are not sorted newest first");
            }
            previous = current;
        }
    }

    @And("the sales list contains the sale for {string} with quantity {int} and total price {string}")
    public void salesListContainsSale(String plantName, int quantity, String totalPrice) {
        Response list = SalesApi.getSales(ctx.token, "size=100");
        assertEquals(200, list.getStatusCode());
        List<Map<String, Object>> rows = list.jsonPath().getList("data.content");
        Map<String, Object> found = rows.stream()
                .filter(row -> plantName.equals(row.get("plantName")))
                .filter(row -> quantity == ((Number) row.get("quantity")).intValue())
                .findFirst().orElse(null);
        assertNotNull(found, "No matching sale for " + plantName + " in " + list.asString());
        assertDecimalEquals(totalPrice, found.get("totalPrice"));
    }

    @And("the sales list does not contain a sale for {string}")
    public void salesListDoesNotContainSale(String plantName) {
        Response list = SalesApi.getSales(ctx.token, "size=100");
        assertEquals(200, list.getStatusCode());
        List<String> names = list.jsonPath().getList("data.content.plantName", String.class);
        assertFalse(names.contains(plantName), "Unexpected sale for " + plantName);
    }

    @And("the plant stock for {string} is {int}")
    public void plantStockIs(String plantName, int expectedStock) {
        Response plant = PlantApi.getPlant(sales.setupToken, sales.plantId(plantName));
        assertEquals(200, plant.getStatusCode(), plant.asString());
        assertEquals(expectedStock, plant.jsonPath().getInt("data.quantity"));
    }

    @And("the in-stock plants contain {string} with quantity {int}")
    public void inStockPlantsContain(String plantName, int quantity) {
        Response response = SalesApi.getInStockPlants(sales.setupToken);
        assertEquals(200, response.getStatusCode(), response.asString());
        List<Map<String, Object>> rows = response.jsonPath().getList("data");
        Map<String, Object> found = rows.stream()
                .filter(row -> plantName.equals(row.get("name"))).findFirst().orElse(null);
        assertNotNull(found, plantName + " was not in the stock lookup");
        assertEquals(quantity, ((Number) found.get("quantity")).intValue());
    }

    @And("the in-stock plants do not contain {string}")
    public void inStockPlantsDoNotContain(String plantName) {
        Response response = SalesApi.getInStockPlants(sales.setupToken);
        assertEquals(200, response.getStatusCode(), response.asString());
        List<String> names = response.jsonPath().getList("data.name", String.class);
        assertFalse(names.contains(plantName), "Out-of-stock plant appeared in lookup");
    }

    @And("the recorded sale is absent from the sales list")
    public void recordedSaleIsAbsentFromSalesList() {
        Response list = SalesApi.getSales(ctx.token, "size=100");
        assertEquals(200, list.getStatusCode(), list.asString());
        List<String> ids = list.jsonPath().getList("data.content.id", String.class);
        assertFalse(ids.contains(ctx.response.jsonPath().getString("data.id")));
    }

    private void recordSale(String plantName, int quantity) {
        String payload = Payloads.load("sale_create.json", Map.of(
                "plantId", sales.plantId(plantName), "quantity", String.valueOf(quantity)));
        ctx.response = SalesApi.createSale(ctx.token, payload);
        rememberSale(Map.of("plantId", sales.plantId(plantName)));
    }

    private void rememberSale(Map<String, String> values) {
        if (ctx.response.getStatusCode() == 201 && values.containsKey("plantId")) {
            String plantId = values.get("plantId");
            sales.plantIds.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(plantId))
                    .findFirst()
                    .ifPresent(entry -> sales.saleIds.put(entry.getKey(),
                            ctx.response.jsonPath().getString("data.id")));
        }
    }

    private void assertDecimalEquals(String expected, Object actual) {
        assertNotNull(actual, "Expected a decimal amount in the response");
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(String.valueOf(actual))));
    }

    private String resolve(String value) {
        if (value.startsWith("[plant ") && value.endsWith("]")) {
            return sales.plantId(value.substring(7, value.length() - 1));
        }
        return value;
    }

    private void ensureCategory(String name, String parentName) {
        if (sales.categoryIds.containsKey(name)) {
            return;
        }
        Response lookup = CategoryApi.getCategories(sales.setupToken, "size=100&search=" + name);
        assertEquals(200, lookup.getStatusCode(), "Could not search categories for sales test setup");
        List<Map<String, Object>> rows = lookup.jsonPath().getList("data.content");
        String parentId = parentName == null ? null : sales.categoryIds.get(parentName);
        for (Map<String, Object> row : rows) {
            String existingParent = row.get("parentId") == null ? null : String.valueOf(row.get("parentId"));
            if (name.equalsIgnoreCase(String.valueOf(row.get("name")))
                    && java.util.Objects.equals(parentId, existingParent)) {
                sales.categoryIds.put(name, String.valueOf(row.get("id")));
                return;
            }
        }
        Response created = CategoryApi.createCategory(sales.setupToken,
                CategoryApi.categoryPayload(name, parentId));
        assertEquals(201, created.getStatusCode(),
                "Could not create sales test category " + name + ": " + created.asString());
        String id = created.jsonPath().getString("data.id");
        sales.categoryIds.put(name, id);
        ctx.createdCategoryIds.push(id);
        ctx.namedCategoryIds.put(name, id);
    }
}

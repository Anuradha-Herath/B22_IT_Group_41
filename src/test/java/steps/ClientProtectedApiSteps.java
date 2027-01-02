package steps;

import api.CategoryApi;
import api.ClientProtectedApi;
import api.DashboardUsersApi;
import api.PlantApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.ClientProtectedContext;
import support.Payloads;
import support.PlantContext;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientProtectedApiSteps {
    private final TestContext ctx;
    private final PlantContext plants;
    private final ClientProtectedContext clientProtected;

    public ClientProtectedApiSteps(TestContext ctx, PlantContext plants, ClientProtectedContext clientProtected) {
        this.ctx = ctx;
        this.plants = plants;
        this.clientProtected = clientProtected;
    }

    @And("the following M6 test plants exist:")
    public void theFollowingM6TestPlantsExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String alias = row.get("alias");
            String plantName = "M6" + clientProtected.runId + alias.replaceAll("[^A-Za-z0-9]", "");
            String categoryId = plants.resolve("[category " + row.get("category") + "]");
            String payload = Payloads.load("plant_create.json", Map.of(
                    "name", plantName,
                    "categoryId", categoryId,
                    "price", row.get("price"),
                    "quantity", row.get("quantity")));
            Response created = PlantApi.createPlant(clientProtected.setupToken, payload);
            if (created.getStatusCode() != 201) {
                throw new IllegalStateException("Could not create M6 test plant " + plantName + ": "
                        + created.getStatusCode() + " " + created.asString());
            }
            String id = created.jsonPath().getString("data.id");
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("Plant creation returned no ID for " + plantName);
            }
            clientProtected.plantIds.put(alias, id);
            clientProtected.plantNames.put(alias, plantName);
            plants.plantIds.put(alias, id);
        }
    }

    @And("the configured second Client account is authenticated")
    public void theConfiguredSecondClientAccountIsAuthenticated() {
        String username = "m6b_" + clientProtected.runId;
        String password = Config.clientPassword();
        String payload = DashboardUsersApi.registerPayload(
                "M6 Second " + clientProtected.runId,
                username + "@m6.test",
                username,
                password);
        Response registered = DashboardUsersApi.registerClient(payload);
        if (registered.getStatusCode() != 201) {
            throw new IllegalStateException("Could not register unique second Client " + username + ": "
                    + registered.getStatusCode() + " " + registered.asString());
        }

        Response login = CategoryApi.loginAsClient(username, password);
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("The unique second Client could not log in: "
                    + login.getStatusCode() + " " + login.asString());
        }
        clientProtected.secondClientToken = login.jsonPath().getString("data.token");
        if (clientProtected.secondClientToken == null || clientProtected.secondClientToken.isBlank()) {
            throw new IllegalStateException("The second Client login response did not contain a token");
        }
    }

    @And("the Client has purchased {int} from M6 plant {string}")
    public void theClientHasPurchasedFromM6Plant(int quantity, String alias) {
        createPurchase(ctx.clientToken, quantity, alias);
    }

    @And("the second Client has purchased {int} from M6 plant {string}")
    public void theSecondClientHasPurchasedFromM6Plant(int quantity, String alias) {
        createPurchase(clientProtected.secondClientToken, quantity, alias);
    }

    @When("the {word} requests Client buy-info for M6 plant {string}")
    public void roleRequestsClientBuyInfo(String role, String alias) {
        String token = switch (role.toLowerCase()) {
            case "client" -> ctx.clientToken;
            case "admin" -> ctx.token;
            case "guest" -> null;
            default -> throw new IllegalArgumentException("Unsupported role for Client buy-info: " + role);
        };
        ctx.response = ClientProtectedApi.getBuyInfo(token, clientProtected.plantId(alias));
    }

    @When("the Client purchases {int} of M6 plant {string}")
    public void theClientPurchasesOfM6Plant(int quantity, String alias) {
        ctx.response = purchase(ctx.clientToken, quantity, alias);
        clientProtected.buyInfoResponse =
                ClientProtectedApi.getBuyInfo(ctx.clientToken, clientProtected.plantId(alias));
        clientProtected.purchaseListResponse = ClientProtectedApi.getPurchases(ctx.clientToken, "");
    }

    @When("the Client submits purchase payload {string} for plant alias {string} with quantity {string}")
    public void theClientSubmitsPurchasePayload(String payloadName, String alias, String quantity) {
        Map<String, String> values = new HashMap<>();
        if (alias != null && !alias.isBlank()) {
            values.put("plantId", clientProtected.plantId(alias));
        }
        if (quantity != null && !quantity.isBlank()) {
            values.put("quantity", quantity);
        }
        ctx.response = ClientProtectedApi.purchase(ctx.clientToken, Payloads.load(payloadName, values));
        trackSuccessfulPurchase(ctx.response);
        if (alias != null && !alias.isBlank()) {
            clientProtected.buyInfoResponse =
                    ClientProtectedApi.getBuyInfo(ctx.clientToken, clientProtected.plantId(alias));
            clientProtected.purchaseListResponse = ClientProtectedApi.getPurchases(ctx.clientToken, "");
        }
    }

    @When("the Client requests My Purchases with query {string}")
    public void theClientRequestsMyPurchases(String query) {
        ctx.response = ClientProtectedApi.getPurchases(ctx.clientToken, query);
    }

    @When("the second Client requests My Purchases with query {string}")
    public void theSecondClientRequestsMyPurchases(String query) {
        ctx.response = ClientProtectedApi.getPurchases(clientProtected.secondClientToken, query);
    }

    @When("the Client requests their account")
    public void theClientRequestsTheirAccount() {
        ctx.response = ClientProtectedApi.getAccount(ctx.clientToken);
    }

    @And("the buy-info response identifies M6 plant {string} with unit price {string}, stock {int}, and out-of-stock {word}")
    public void buyInfoResponseIdentifiesPlant(String alias, String price, int stock, String outOfStock) {
        assertPlantBuyInfo(ctx.response, alias, price, stock, Boolean.parseBoolean(outOfStock));
    }

    @And("the purchase response identifies M6 plant {string} with quantity {int}, unit price {string}, and total {string}")
    public void purchaseResponseIdentifiesPlant(String alias, int quantity, String unitPrice, String total) {
        assertEquals(clientProtected.plantId(alias), ctx.response.jsonPath().getString("data.plantId"));
        assertEquals(clientProtected.plantName(alias), ctx.response.jsonPath().getString("data.plantName"));
        assertEquals(quantity, ctx.response.jsonPath().getInt("data.quantity"));
        assertMoney(unitPrice, ctx.response.jsonPath().get("data.unitPrice"), "unit price");
        assertMoney(total, ctx.response.jsonPath().get("data.totalPrice"), "total price");
        assertTrue(ctx.response.jsonPath().getLong("data.id") > 0, "Purchase ID must be positive");
    }

    @And("buy-info shows M6 plant {string} with stock {int} and out-of-stock {word}")
    public void buyInfoShowsPlantState(String alias, int stock, String outOfStock) {
        assertNotNull(clientProtected.buyInfoResponse, "No follow-up buy-info response was captured");
        assertPlantBuyInfo(clientProtected.buyInfoResponse, alias, null, stock, Boolean.parseBoolean(outOfStock));
    }

    @And("the Client purchase list contains M6 plant {string} with quantity {int}")
    public void clientPurchaseListContainsPlant(String alias, int quantity) {
        List<Map<String, Object>> rows = purchaseRows(clientProtected.purchaseListResponse);
        Map<String, Object> match = rows.stream()
                .filter(row -> clientProtected.plantName(alias).equals(String.valueOf(row.get("plantName"))))
                .filter(row -> quantity == ((Number) row.get("quantity")).intValue())
                .findFirst().orElse(null);
        assertNotNull(match, "The Client purchase list omitted " + clientProtected.plantName(alias));
    }

    @And("the rejected purchase left M6 plant {string} at stock {int}")
    public void rejectedPurchaseLeftStockUnchanged(String alias, int stock) {
        buyInfoShowsPlantState(alias, stock, Boolean.toString(stock == 0));
        assertFalse(purchaseRows(clientProtected.purchaseListResponse).stream()
                .anyMatch(row -> clientProtected.plantName(alias).equals(String.valueOf(row.get("plantName")))),
                "A rejected purchase was recorded for " + clientProtected.plantName(alias));
    }

    @And("the response contains only the {string} validation error {string}")
    public void responseContainsOnlyValidationError(String field, String expectedMessage) {
        Map<String, Object> errors = ctx.response.jsonPath().getMap("errors");
        assertNotNull(errors, "Validation response omitted errors");
        assertEquals(Map.of(field, expectedMessage), errors);
    }

    @And("My Purchases contains only M6 plant {string} and excludes M6 plant {string}")
    public void myPurchasesContainsOnlyClientOwnedPlant(String ownedAlias, String otherAlias) {
        List<Map<String, Object>> rows = purchaseRows(ctx.response);
        assertFalse(rows.isEmpty(), "Expected the authenticated Client to have purchases");
        assertTrue(rows.stream().allMatch(row ->
                        clientProtected.plantName(ownedAlias).equals(String.valueOf(row.get("plantName")))),
                "My Purchases returned another Client's records: " + rows);
        assertFalse(rows.stream().anyMatch(row ->
                        clientProtected.plantName(otherAlias).equals(String.valueOf(row.get("plantName")))),
                "My Purchases included another Client's purchase");
        assertNewestFirstUtc(rows);
    }

    @And("My Purchases page is {int} with size {int} and total {int}")
    public void myPurchasesPageHasExpectedMetadata(int page, int size, int total) {
        assertEquals(page, ctx.response.jsonPath().getInt("data.page"));
        assertEquals(size, ctx.response.jsonPath().getInt("data.size"));
        assertEquals(total, ctx.response.jsonPath().getInt("data.totalElements"));
        assertTrue(purchaseRows(ctx.response).size() <= size);
    }

    @And("My Purchases is ordered by M6 plants {string}")
    public void myPurchasesIsOrderedByPlants(String aliases) {
        List<String> expected = new ArrayList<>();
        for (String alias : aliases.split(",")) {
            expected.add(clientProtected.plantName(alias.trim()));
        }
        List<String> actual = ctx.response.jsonPath().getList("data.content.plantName", String.class);
        assertEquals(expected, actual);
    }

    @And("the account response matches the authenticated Client")
    public void accountResponseMatchesAuthenticatedClient() {
        assertEquals(Config.clientUsername(), ctx.response.jsonPath().getString("data.username"));
        assertEquals("CLIENT", ctx.response.jsonPath().getString("data.role"));
        assertEquals("ACTIVE", ctx.response.jsonPath().getString("data.status"));
        assertTrue(nonBlank(ctx.response.jsonPath().getString("data.fullName")),
                "Account response omitted fullName");
        assertTrue(nonBlank(ctx.response.jsonPath().getString("data.email")),
                "Account response omitted email");
    }

    private Response purchase(String token, int quantity, String alias) {
        return purchase(token, alias, String.valueOf(quantity));
    }

    private Response purchase(String token, String alias, String quantity) {
        String payload = Payloads.load("sale_create.json", Map.of(
                "plantId", clientProtected.plantId(alias),
                "quantity", quantity));
        Response response = ClientProtectedApi.purchase(token, payload);
        trackSuccessfulPurchase(response);
        return response;
    }

    private void createPurchase(String token, int quantity, String alias) {
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Cannot create purchase fixture without a Client token");
        }
        Response created = purchase(token, quantity, alias);
        if (created.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create M6 purchase fixture for "
                    + clientProtected.plantName(alias) + ": " + created.getStatusCode() + " " + created.asString());
        }
    }

    private void trackSuccessfulPurchase(Response response) {
        if (response.getStatusCode() != 201) {
            return;
        }
        String id = response.jsonPath().getString("data.id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Successful M6 purchase response returned no ID for cleanup");
        }
        clientProtected.saleIds.add(id);
    }

    private void assertPlantBuyInfo(Response response, String alias, String price, int stock, boolean outOfStock) {
        assertEquals(clientProtected.plantId(alias), response.jsonPath().getString("data.plantId"));
        assertEquals(clientProtected.plantName(alias), response.jsonPath().getString("data.plantName"));
        if (price != null) {
            assertMoney(price, response.jsonPath().get("data.unitPrice"), "unit price");
        }
        assertEquals(stock, response.jsonPath().getInt("data.availableStock"));
        assertEquals(outOfStock, response.jsonPath().getBoolean("data.outOfStock"));
    }

    private List<Map<String, Object>> purchaseRows(Response response) {
        assertNotNull(response, "No Client purchase-list response was captured");
        List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
        assertNotNull(rows, "Purchase response omitted data.content");
        return rows;
    }

    private void assertNewestFirstUtc(List<Map<String, Object>> rows) {
        Instant previous = null;
        for (Map<String, Object> row : rows) {
            String timestamp = String.valueOf(row.get("purchaseDate"));
            assertTrue(timestamp.endsWith("Z"), "Purchase date must be UTC ISO-8601: " + timestamp);
            Instant current = Instant.parse(timestamp);
            if (previous != null) {
                assertFalse(current.isAfter(previous), "Purchases are not ordered newest first");
            }
            previous = current;
        }
    }

    private void assertMoney(String expected, Object actualValue, String label) {
        assertNotNull(actualValue, "Response omitted " + label);
        BigDecimal actual = new BigDecimal(String.valueOf(actualValue));
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                label + " expected " + expected + " but was " + actual);
    }

    private boolean nonBlank(String value) {
        return value != null && !value.isBlank();
    }
}

package steps;

import api.CategoryApi;
import api.ClientProtectedUiApi;
import api.DashboardUsersApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import pages.ClientProtectedUiPage;
import support.ClientProtectedUiContext;
import support.Payloads;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientProtectedUiSteps {
    private static final DateTimeFormatter LOCAL_PURCHASE_DATE =
            DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm", Locale.ENGLISH)
                    .withZone(ZoneId.of("Asia/Colombo"));

    private final TestContext testContext;
    private final ClientProtectedUiContext context;
    private boolean numericPlantNotFound;
    private boolean numericBackToCatalog;
    private boolean nonNumericPlantNotFound;
    private boolean nonNumericBackToCatalog;
    private String numericPlantPageText = "";
    private String nonNumericPlantPageText = "";
    private boolean emptyMessageShown;
    private boolean browsePlantsShown;

    public ClientProtectedUiSteps(TestContext testContext, ClientProtectedUiContext context) {
        this.testContext = testContext;
        this.context = context;
    }

    @Given("the configured Client is signed in to the Client App")
    public void theConfiguredClientIsSignedIn() {
        requireCredentials(Config.clientUsername(), Config.clientPassword(), "configured Client");
        clientPage().signInClient(Config.clientUsername(), Config.clientPassword());
        context.defaultClientToken = authenticateClient(Config.clientUsername(), Config.clientPassword());
        context.clientTokens.put("default", context.defaultClientToken);
    }

    @Given("the configured second Client credentials are available")
    public void theConfiguredSecondClientCredentialsAreAvailable() {
        secondClientCredentials();
    }

    @Given("the configured second Client is signed in to the Client App")
    public void theConfiguredSecondClientIsSignedIn() {
        String[] credentials = secondClientCredentials();
        context.secondClientToken = authenticateClient(credentials[0], credentials[1]);
        context.clientTokens.put("second", context.secondClientToken);
        clientPage().signInClient(credentials[0], credentials[1]);
    }

    @And("the following M6 UI plants exist:")
    public void theFollowingM6UiPlantsExist(DataTable table) {
        ensureCategories();
        for (Map<String, String> row : table.asMaps()) {
            String alias = row.get("alias");
            String name = "M6" + context.runId + alias.replaceAll("[^A-Za-z0-9]", "");
            String payload = Payloads.load("plant_create.json", Map.of(
                    "name", name,
                    "categoryId", context.subCategoryId,
                    "price", row.get("price"),
                    "quantity", row.get("quantity")));
            Response created = api.PlantApi.createPlant(context.setupToken, payload);
            if (created.getStatusCode() != 201) {
                throw new IllegalStateException("Could not create M6 UI plant " + name + ": "
                        + created.getStatusCode() + " " + created.asString());
            }
            String id = created.jsonPath().getString("data.id");
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("Plant creation returned no ID for " + name);
            }
            context.plants.put(alias, new ClientProtectedUiContext.PlantFixture(
                    id, name, row.get("price"), Integer.parseInt(row.get("quantity"))));
        }
    }

    @When("the Client opens the M6 Buy Plant page for {string}")
    public void theClientOpensM6BuyPlantPage(String alias) {
        clientPage().openBuyPlant(context.plant(alias).id());
    }

    @When("the Client opens the M6 Buy Plant page for {string} and changes quantity to {string}")
    public void theClientOpensM6BuyPlantPageAndChangesQuantity(String alias, String quantity) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        context.initialQuantity = page.quantityValue();
        context.initialTotal = page.totalPrice();
        page.setQuantity(quantity);
    }

    @When("the Client confirms purchase quantity {string} twice quickly for M6 plant {string}")
    public void theClientConfirmsPurchaseTwice(String quantity, String alias) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        page.setQuantity(quantity);
        page.doubleClickConfirmPurchase();
        page.settleOnPurchasePage();
        collectPurchasesForPlant(context.defaultClientToken, alias);
    }

    @When("the Client submits a blank purchase quantity for M6 plant {string}")
    public void theClientSubmitsBlankQuantity(String alias) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        page.setQuantity("");
        page.clickConfirmPurchase();
        waitForQuantityError(page);
    }

    @When("the Client submits purchase quantity {string} for M6 plant {string}")
    public void theClientSubmitsPurchaseQuantity(String quantity, String alias) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        page.setQuantity(quantity);
        page.clickConfirmPurchase();
        waitForQuantityError(page);
    }

    @When("Client A opens M6 plant {string}, enters {int}, Client B buys {int}, and Client A confirms")
    public void clientAHasAStalePurchasePage(String alias, int clientAQuantity, int clientBQuantity) {
        String[] credentials = secondClientCredentials();
        context.secondClientToken = authenticateClient(credentials[0], credentials[1]);
        context.clientTokens.put("second", context.secondClientToken);

        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        page.setQuantity(String.valueOf(clientAQuantity));

        recordPurchase(context.secondClientToken, alias, clientBQuantity);

        page.clickConfirmPurchase();
        page.settle(() -> page.currentPath(), path ->
                path.equals("/client/purchases") || !page.quantityError().isBlank());
    }

    @When("the Client opens M6 Buy Plant pages for IDs {string} and {string}")
    public void theClientOpensUnknownBuyPlantPages(String numericId, String nonNumericId) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(numericId);
        numericPlantNotFound = page.notFoundDisplayed();
        numericBackToCatalog = page.backToCatalogDisplayed();
        numericPlantPageText = page.pageText();
        page.openBuyPlant(nonNumericId);
        nonNumericPlantNotFound = page.notFoundDisplayed();
        nonNumericBackToCatalog = page.backToCatalogDisplayed();
        nonNumericPlantPageText = page.pageText();
    }

    @When("the Client cancels purchase for M6 plant {string}")
    public void theClientCancelsPurchase(String alias) {
        ClientProtectedUiPage page = clientPage();
        page.openBuyPlant(context.plant(alias).id());
        page.clickCancelPurchase();
        page.settle(() -> page.currentPath(),
                path -> path.equals("/client/plants/" + context.plant(alias).id()));
    }

    @And("the M6 Client accounts have distinct purchase records for the UI test")
    public void theM6ClientAccountsHaveDistinctPurchases() {
        String[] credentials = secondClientCredentials();
        context.secondClientToken = authenticateClient(credentials[0], credentials[1]);
        context.clientTokens.put("second", context.secondClientToken);

        recordPurchase(context.defaultClientToken, "Own", 1);
        recordPurchase(context.secondClientToken, "Other", 1);

        ClientProtectedUiContext.PlantFixture ownPlant = context.plant("Own");
        String update = Payloads.load("plant_create.json", Map.of(
                "name", ownPlant.name(),
                "categoryId", context.subCategoryId,
                "price", "15.00",
                "quantity", String.valueOf(ownPlant.initialStock())));
        Response updated = ClientProtectedUiApi.updatePlant(context.setupToken, ownPlant.id(), update);
        if (updated.getStatusCode() != 200) {
            throw new IllegalStateException("Could not change current price for M6 purchase fixture: "
                    + updated.getStatusCode() + " " + updated.asString());
        }
    }

    @When("the second Client opens My Purchases and chooses Browse plants")
    public void theSecondClientOpensMyPurchasesAndBrowsesPlants() {
        String[] credentials = secondClientCredentials();
        context.secondClientToken = authenticateClient(credentials[0], credentials[1]);
        context.clientTokens.put("second", context.secondClientToken);
        Response purchases = ClientProtectedUiApi.getPurchases(context.secondClientToken, 1, 100);
        if (purchases.getStatusCode() != 200) {
            throw new IllegalStateException("Could not verify the empty-purchases precondition: "
                    + purchases.getStatusCode() + " " + purchases.asString());
        }
        if (purchases.jsonPath().getInt("data.totalElements") != 0) {
            throw new IllegalStateException("The configured second Client must have no existing purchases "
                    + "for TC_M6_UI_013");
        }

        clientPage().signInClient(credentials[0], credentials[1]);
        ClientProtectedUiPage page = clientPage();
        page.openPurchases();
        emptyMessageShown = page.emptyPurchasesDisplayed();
        browsePlantsShown = page.browsePlantsDisplayed();
        page.browsePlants();
    }

    @And("the second Client has these M6 UI purchases:")
    public void theSecondClientHasTheseM6UiPurchases(DataTable table) {
        String[] credentials = secondClientCredentials();
        if (context.secondClientToken == null) {
            context.secondClientToken = authenticateClient(credentials[0], credentials[1]);
            context.clientTokens.put("second", context.secondClientToken);
        }
        for (Map<String, String> row : table.asMaps()) {
            recordPurchase(context.secondClientToken, row.get("alias"), Integer.parseInt(row.get("quantity")));
        }
    }

    @When("the Admin deletes the M6 sale for {string} and the Client refreshes My Purchases")
    public void adminDeletesM6SaleAndClientRefreshes(String alias) {
        ClientProtectedUiContext.PlantFixture plant = context.plant(alias);
        ClientProtectedUiPage page = clientPage();
        page.deleteAdminSale(plant.name());
        page.clearSession();
        clientPage().signInClient(Config.clientUsername(), Config.clientPassword());
        page.openPurchases();
        context.purchaseIds.removeIf(id -> purchaseBelongsToAlias(context.defaultClientToken, id, alias));
    }

    @Then("the M6 Buy Plant page identifies {string} at unit price {string} with stock {int}")
    public void theBuyPlantPageIdentifiesPlant(String alias, String price, int stock) {
        ClientProtectedUiPage page = clientPage();
        assertEquals(context.plant(alias).name(), page.plantName());
        assertMoney(price, page.unitPrice(), "unit price");
        assertEquals(stock, numberFromText(page.availableStock()), "available stock");
    }

    @Then("the initial quantity was {string} and initial total was {string}")
    public void theInitialPurchaseQuantityAndTotalWere(String quantity, String total) {
        assertEquals(quantity, context.initialQuantity);
        assertMoney(total, context.initialTotal, "initial total");
    }

    @And("the purchase quantity is {string}")
    public void thePurchaseQuantityIs(String quantity) {
        assertEquals(quantity, clientPage().quantityValue());
    }

    @And("the purchase quantity is {string} and total price is {string}")
    public void thePurchaseQuantityAndTotalAre(String quantity, String total) {
        assertEquals(quantity, clientPage().quantityValue());
        assertMoney(total, clientPage().totalPrice(), "total price");
    }

    @And("Confirm Purchase is enabled")
    public void confirmPurchaseIsEnabled() {
        assertTrue(clientPage().confirmPurchaseEnabled());
    }

    @And("exactly one M6 Client purchase exists for plant {string} with quantity {int} and total {string}")
    public void exactlyOnePurchaseExists(String alias, int quantity, String total) {
        List<Map<String, Object>> rows = purchasesForPlant(context.defaultClientToken, alias);
        assertEquals(1, rows.size(), "Expected exactly one purchase for " + alias);
        Map<String, Object> row = rows.get(0);
        assertEquals(quantity, ((Number) row.get("quantity")).intValue());
        assertMoney(total, String.valueOf(row.get("totalPrice")), "purchase total");
    }

    @And("M6 plant {string} has available stock {int}")
    public void m6PlantHasAvailableStock(String alias, int stock) {
        Response response = ClientProtectedUiApi.getBuyInfo(context.defaultClientToken, context.plant(alias).id());
        assertEquals(200, response.getStatusCode(), "Could not read the M6 plant stock");
        assertEquals(stock, response.jsonPath().getInt("data.availableStock"));
    }

    @Then("the purchase quantity error is {string}")
    public void purchaseQuantityErrorIs(String message) {
        assertEquals(message, clientPage().settle(clientPage()::quantityError, value -> !value.isBlank()));
    }

    @And("the Client remains on the M6 Buy Plant page for {string}")
    public void clientRemainsOnBuyPage(String alias) {
        assertEquals("/client/plants/" + context.plant(alias).id() + "/buy", clientPage().currentPath());
    }

    @And("the invalid purchase total placeholder is displayed")
    public void invalidPurchaseTotalPlaceholderIsDisplayed() {
        String value = clientPage().totalPrice().trim();
        assertTrue(value.equals("-") || value.equals("\u2013") || value.equals("\u2014"),
                "Expected a dash for an invalid purchase total, but found: " + value);
    }

    @And("no M6 Client purchase exists for plant {string}")
    public void noClientPurchaseExists(String alias) {
        assertTrue(purchasesForPlant(context.defaultClientToken, alias).isEmpty(),
                "A purchase was recorded for " + context.plant(alias).name());
    }

    @Then("Client A's purchase is rejected and M6 plant {string} shows stock {int}")
    public void clientAPurchaseIsRejectedAndStockIsRefreshed(String alias, int stock) {
        ClientProtectedUiPage page = clientPage();
        assertEquals("/client/plants/" + context.plant(alias).id() + "/buy", page.currentPath());
        assertEquals(stock, numberFromText(page.availableStock()));
        assertEquals(stock, apiStock(context.plant(alias).id()));
        assertTrue(purchasesForPlant(context.defaultClientToken, alias).isEmpty(),
                "Client A's stale purchase was unexpectedly recorded");
    }

    @And("the out-of-stock banner is displayed and Confirm Purchase is disabled")
    public void outOfStockBannerAndDisabledConfirmation() {
        assertTrue(clientPage().outOfStockBannerDisplayed());
        assertFalse(clientPage().confirmPurchaseEnabled());
    }

    @And("no M6 Client purchase exists for plant {string} for Client A")
    public void noClientAPurchaseExists(String alias) {
        assertTrue(purchasesForPlant(context.defaultClientToken, alias).isEmpty());
    }

    @Then("the out-of-stock banner is displayed")
    public void outOfStockBannerIsDisplayed() {
        assertTrue(clientPage().outOfStockBannerDisplayed());
        assertTrue(clientPage().pageText().contains("This plant is out of stock"));
    }

    @And("Confirm Purchase is disabled")
    public void confirmPurchaseIsDisabled() {
        assertFalse(clientPage().confirmPurchaseEnabled());
    }

    @Then("both M6 Buy Plant pages show {string} and Back to Catalog")
    public void bothBuyPlantPagesShowNotFound(String message) {
        assertTrue(numericPlantNotFound, "Numeric unknown-ID page did not show the not-found state: "
                + numericPlantPageText);
        assertTrue(numericBackToCatalog, "Numeric unknown-ID page omitted Back to Catalog: " + numericPlantPageText);
        assertTrue(numericPlantPageText.contains(message), "Unexpected numeric-ID page: " + numericPlantPageText);
        assertTrue(nonNumericPlantNotFound, "Non-numeric-ID page did not show the not-found state: "
                + nonNumericPlantPageText);
        assertTrue(nonNumericBackToCatalog, "Non-numeric-ID page omitted Back to Catalog: "
                + nonNumericPlantPageText);
        assertTrue(nonNumericPlantPageText.contains(message), "Unexpected non-numeric-ID page: " + nonNumericPlantPageText);
    }

    @Then("the Client returns to M6 Plant Details for {string}")
    public void clientReturnsToPlantDetails(String alias) {
        ClientProtectedUiPage page = clientPage();
        assertEquals("/client/plants/" + context.plant(alias).id(), page.currentPath());
        assertEquals(context.plant(alias).name(), page.plantName());
    }

    @Then("My Purchases shows only the current Client's records and the required columns")
    public void myPurchasesShowsOwnRecordsAndColumns() {
        ClientProtectedUiPage page = clientPage();
        assertEquals(List.of("Plant", "Quantity", "Unit Price", "Total Price", "Purchase Date"),
                page.purchaseColumnNames());
        List<ClientProtectedUiPage.PurchaseRow> rows = page.purchaseRows();
        assertTrue(rows.stream().anyMatch(row -> row.plantName().equals(context.plant("Own").name())));
        assertFalse(rows.stream().anyMatch(row -> row.plantName().equals(context.plant("Other").name())),
                "My Purchases included the other Client's purchase");
        assertTrue(page.headerText().contains(Config.clientUsername()));
        assertTrue(page.myPurchasesNavIsActive());
    }

    @And("the M6 purchase row shows its purchase-time price, total, Sri Lanka date and Plant Details link")
    public void m6PurchaseRowShowsExpectedFields() {
        ClientProtectedUiPage page = clientPage();
        ClientProtectedUiPage.PurchaseRow row = page.purchaseRow(context.plant("Own").name());
        assertMoney("12.50", row.unitPrice(), "purchase-time unit price");
        assertMoney("12.50", row.totalPrice(), "purchase total");
        String timestamp = context.purchaseDatesByPlant.get("Own");
        assertTrue(timestamp != null && !timestamp.isBlank(), "Purchase setup returned no timestamp");
        assertEquals(LOCAL_PURCHASE_DATE.format(Instant.parse(timestamp)), row.purchaseDate(),
                "Purchase date should be displayed in Sri Lanka time");
        assertEquals("/client/plants/" + context.plant("Own").id(), row.plantHref());
        page.clickPurchasePlant(context.plant("Own").name());
        assertEquals("/client/plants/" + context.plant("Own").id(), page.currentPath());
        page.browserBackToPurchases();
    }

    @Then("the empty-purchases message and Browse plants action were shown before navigation")
    public void emptyPurchasesWereDisplayedBeforeBrowsing() {
        assertTrue(emptyMessageShown);
        assertTrue(browsePlantsShown);
    }

    @Then("page 1 shows 10 of the 11 M6 UI purchases and the default order is newest first")
    public void firstPurchasePageShowsLatestTen() {
        ClientProtectedUiPage page = clientPage();
        List<ClientProtectedUiPage.PurchaseRow> rows = page.purchaseRows();
        assertEquals(10, rows.size());
        assertEquals("Showing 1–10 of 11 purchases", page.purchasesSummary());
        List<String> expected = expectedPlantOrder("Purchase Date", false).subList(0, 10);
        assertEquals(expected, rows.stream().map(ClientProtectedUiPage.PurchaseRow::plantName).toList());
    }

    @And("My Purchases sorting, page 2 and refresh preserve the required state")
    public void purchasesSortingAndPagingPreserveState() {
        ClientProtectedUiPage page = clientPage();
        assertEquals(List.of("Plant", "Quantity", "Unit Price", "Total Price", "Purchase Date"),
                page.purchaseColumnNames());
        assertFalse(page.unitPriceIsSortable(), "Unit Price must not be sortable");
        assertFalse(page.hasSearchOrFilterControls(), "My Purchases must not show search or filters");

        verifySortOrder(page, "Plant");
        verifySortOrder(page, "Quantity");
        verifySortOrder(page, "Total Price");
        verifySortOrder(page, "Purchase Date");

        page.sortPurchasesBy("Purchase Date");
        List<String> firstPage = page.purchaseRows().stream()
                .map(ClientProtectedUiPage.PurchaseRow::plantName).toList();
        page.openNextPurchasesPage();
        assertEquals("2", page.queryParameter("page"));
        assertEquals(1, page.purchaseRows().size());
        assertEquals("Showing 11–11 of 11 purchases", page.purchasesSummary());
        String pageTwoUrl = page.currentUrl();
        List<String> pageTwoRows = page.purchaseRows().stream()
                .map(ClientProtectedUiPage.PurchaseRow::plantName).toList();
        page.refresh();
        assertEquals(pageTwoUrl, page.currentUrl());
        assertEquals(pageTwoRows, page.purchaseRows().stream()
                .map(ClientProtectedUiPage.PurchaseRow::plantName).toList());
        assertFalse(firstPage.containsAll(pageTwoRows), "Page 2 repeated every first-page purchase");
    }

    @Then("the purchase for {string} is absent")
    public void deletedPurchaseIsAbsent(String alias) {
        assertFalse(clientPage().purchaseIsListed(context.plant(alias).name()));
    }

    @And("the purchase for {string} remains visible")
    public void retainedPurchaseRemainsVisible(String alias) {
        assertTrue(clientPage().purchaseIsListed(context.plant(alias).name()));
    }

    @And("the Client has M6 UI purchases for {string} and {string}")
    public void theClientHasM6UiPurchases(String firstAlias, String secondAlias) {
        recordPurchase(context.defaultClientToken, firstAlias, 1);
        recordPurchase(context.defaultClientToken, secondAlias, 1);
    }

    private ClientProtectedUiPage clientPage() {
        return new ClientProtectedUiPage(testContext.driver);
    }

    private void ensureCategories() {
        if (context.mainCategoryId != null) {
            return;
        }
        String suffix = context.runId.substring(0, 5);
        context.mainCategoryName = "M6M" + suffix;
        context.subCategoryName = "M6S" + suffix;
        context.mainCategoryId = createCategory(context.mainCategoryName, null);
        context.subCategoryId = createCategory(context.subCategoryName, context.mainCategoryId);
    }

    private String createCategory(String name, String parentId) {
        Response response = CategoryApi.createCategory(context.setupToken, CategoryApi.categoryPayload(name, parentId));
        if (response.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create M6 UI category " + name + ": "
                    + response.getStatusCode() + " " + response.asString());
        }
        String id = response.jsonPath().getString("data.id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Category creation returned no ID for " + name);
        }
        context.categoryIds.add(id);
        return id;
    }

    private String authenticateClient(String username, String password) {
        Response login = ClientProtectedUiApi.loginClient(username, password);
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("Could not authenticate M6 Client " + username + ": "
                    + login.getStatusCode() + " " + login.asString());
        }
        String token = login.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("M6 Client login returned no token for " + username);
        }
        return token;
    }

    private String[] secondClientCredentials() {
        if (context.secondClientUsername != null && context.secondClientPassword != null) {
            return new String[]{context.secondClientUsername, context.secondClientPassword};
        }
        String username = "m6b_" + context.runId;
        String password = Config.clientPassword();
        String payload = DashboardUsersApi.registerPayload(
                "M6 Second " + context.runId,
                username + "@m6.test",
                username,
                password);
        Response registered = DashboardUsersApi.registerClient(payload);
        if (registered.getStatusCode() != 201) {
            throw new IllegalStateException("Could not register unique second Client " + username + ": "
                    + registered.getStatusCode() + " " + registered.asString());
        }
        context.secondClientUsername = username;
        context.secondClientPassword = password;
        return new String[]{username, password};
    }

    private void requireCredentials(String username, String password, String label) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("The " + label + " credentials are not configured. "
                    + "Provide them with the matching Maven system properties or environment variables.");
        }
    }

    private void recordPurchase(String token, String alias, int quantity) {
        ClientProtectedUiContext.PlantFixture plant = context.plant(alias);
        Response created = ClientProtectedUiApi.purchase(token, plant.id(), quantity);
        if (created.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create M6 UI purchase for " + plant.name() + ": "
                    + created.getStatusCode() + " " + created.asString());
        }
        String id = created.jsonPath().getString("data.id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("M6 UI purchase response returned no ID");
        }
        context.purchaseIds.add(id);
        context.purchaseQuantitiesByPlant.put(alias, quantity);
        String purchaseDate = created.jsonPath().getString("data.purchaseDate");
        if (purchaseDate == null || purchaseDate.isBlank()) {
            Response purchases = ClientProtectedUiApi.getPurchases(token, 1, 100);
            if (purchases.getStatusCode() != 200) {
                throw new IllegalStateException("Could not retrieve M6 UI purchase date: "
                        + purchases.getStatusCode() + " " + purchases.asString());
            }
            List<Map<String, Object>> rows = purchases.jsonPath().getList("data.content");
            purchaseDate = rows.stream()
                    .filter(row -> plant.id().equals(String.valueOf(row.get("plantId"))))
                    .map(row -> String.valueOf(row.get("purchaseDate")))
                    .findFirst().orElse("");
        }
        if (purchaseDate.isBlank()) {
            throw new IllegalStateException("Could not determine the M6 UI purchase timestamp for " + plant.name());
        }
        context.purchaseDatesByPlant.put(alias, purchaseDate);
    }

    private void collectPurchasesForPlant(String token, String alias) {
        List<Map<String, Object>> rows = purchasesForPlant(token, alias);
        for (Map<String, Object> row : rows) {
            context.purchaseIds.add(String.valueOf(row.get("id")));
        }
    }

    private List<Map<String, Object>> purchasesForPlant(String token, String alias) {
        Response response = ClientProtectedUiApi.getPurchases(token, 1, 100);
        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("Could not read Client purchase history: "
                    + response.getStatusCode() + " " + response.asString());
        }
        List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
        if (rows == null) {
            throw new IllegalStateException("Client purchase history omitted data.content");
        }
        String plantId = context.plant(alias).id();
        return rows.stream().filter(row -> plantId.equals(String.valueOf(row.get("plantId")))).toList();
    }

    private boolean purchaseBelongsToAlias(String token, String purchaseId, String alias) {
        Response response = ClientProtectedUiApi.getPurchases(token, 1, 100);
        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("Could not check M6 purchase cleanup state: "
                    + response.getStatusCode() + " " + response.asString());
        }
        List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
        return rows.stream().anyMatch(row -> purchaseId.equals(String.valueOf(row.get("id")))
                && context.plant(alias).id().equals(String.valueOf(row.get("plantId"))));
    }

    private int apiStock(String plantId) {
        Response response = ClientProtectedUiApi.getBuyInfo(context.defaultClientToken, plantId);
        assertEquals(200, response.getStatusCode(), "Could not read current plant stock");
        return response.jsonPath().getInt("data.availableStock");
    }

    private void waitForQuantityError(ClientProtectedUiPage page) {
        page.settle(page::quantityError, value -> !value.isBlank());
    }

    private int numberFromText(String value) {
        Matcher matcher = Pattern.compile("\\d+").matcher(value);
        if (!matcher.find()) {
            throw new IllegalStateException("Could not read an integer value from: " + value);
        }
        return Integer.parseInt(matcher.group());
    }

    private void assertMoney(String expected, String actual, String label) {
        Matcher matcher = Pattern.compile("-?\\d+(?:\\.\\d{1,2})?").matcher(actual);
        if (!matcher.find()) {
            throw new IllegalStateException("Could not read " + label + " from: " + actual);
        }
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(matcher.group())),
                label + " expected " + expected + " but was " + actual);
    }

    private List<String> expectedPlantOrder(String column, boolean ascending) {
        List<String> aliases = new ArrayList<>(context.purchaseQuantitiesByPlant.keySet());
        Comparator<String> comparator = switch (column) {
            case "Plant" -> Comparator.comparing(alias -> context.plant(alias).name());
            case "Quantity" -> Comparator.comparingInt(context.purchaseQuantitiesByPlant::get);
            case "Total Price" -> Comparator.comparing(alias ->
                    new BigDecimal(context.plant(alias).price())
                            .multiply(BigDecimal.valueOf(context.purchaseQuantitiesByPlant.get(alias))));
            case "Purchase Date" -> Comparator.comparing(alias ->
                    Instant.parse(context.purchaseDatesByPlant.get(alias)));
            default -> throw new IllegalArgumentException("Unsupported M6 UI sort column: " + column);
        };
        if (!ascending) {
            comparator = comparator.reversed();
        }
        return aliases.stream().sorted(comparator)
                .map(alias -> context.plant(alias).name()).toList();
    }

    private void verifySortOrder(ClientProtectedUiPage page, String column) {
        page.sortPurchasesBy(column);
        assertEquals(expectedPlantOrder(column, true).subList(0, 10),
                page.purchaseRows().stream().map(ClientProtectedUiPage.PurchaseRow::plantName).toList(),
                column + " did not sort ascending");
        page.sortPurchasesBy(column);
        assertEquals(expectedPlantOrder(column, false).subList(0, 10),
                page.purchaseRows().stream().map(ClientProtectedUiPage.PurchaseRow::plantName).toList(),
                column + " did not sort descending");
    }
}

package steps;

import api.PlantApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.openqa.selenium.support.Color;
import pages.PlantPage;
import pages.SalesPage;
import support.Payloads;
import support.PlantContext;
import support.TestContext;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SalesUiSteps {
    private final TestContext ctx;
    private final PlantContext plants;
    private List<String> firstPageRows = List.of();
    private int firstPageRowCount;
    private String firstPageSummary = "";
    private String capturedDialogText = "";
    private String capturedQuantityError = "";
    private boolean capturedQuantityErrorIsRed;
    private String capturedClearedError = "";
    private boolean capturedClearedInvalidStyle;
    private String capturedTotalSummary = "";
    private String salesRedirectUrl = "";
    private String newSaleRedirectUrl = "";
    private boolean capturedSalesTableDisplayed;
    private boolean capturedFormDisplayed;

    public SalesUiSteps(TestContext ctx, PlantContext plants) {
        this.ctx = ctx;
        this.plants = plants;
    }

    private SalesPage page() {
        return new SalesPage(ctx.driver);
    }

    @When("the visitor opens both Sales pages")
    public void visitorOpensBothSalesPages() {
        page().open("/admin/sales");
        salesRedirectUrl = page().currentUrl();
        capturedSalesTableDisplayed = page().salesTableDisplayed();
        page().open("/admin/sales/new");
        newSaleRedirectUrl = page().currentUrl();
        capturedFormDisplayed = page().formDisplayed();
    }

    @When("the {word} opens the {string} page")
    public void openSalesAppPage(String actor, String pageName) {
        String path = switch (pageName) {
            case "Sales" -> "/admin/sales";
            case "Sell Plant" -> "/admin/sales/new";
            default -> throw new IllegalArgumentException("Unknown sales page: " + pageName);
        };
        page().open(path);
    }

    @When("the admin chooses Sell Plant")
    public void adminChoosesSellPlant() {
        page().clickSellPlant();
    }

    @When("the admin opens the next sales page")
    public void adminOpensNextSalesPage() {
        firstPageRowCount = page().settle(page()::rowCount, count -> count == 10);
        firstPageSummary = page().settle(page()::summaryText, text -> text.startsWith("Showing 1–10 of "));
        firstPageRows = page().rowSignatures();
        page().openNextPage();
    }

    @When("the admin submits a sale for {string} with quantity {string}")
    public void adminSubmitsSale(String plantName, String quantity) {
        page().submitSale(plantName, quantity);
    }

    @When("the admin submits an empty sale form")
    public void adminSubmitsEmptySaleForm() {
        page().clickSell();
    }

    @When("the admin cancels a new sale for {string} with quantity {string}")
    public void adminCancelsNewSale(String plantName, String quantity) {
        page().selectPlant(plantName);
        page().enterQuantity(quantity);
        page().clickCancel();
    }

    @When("the admin cancels deleting the sale of plant {string}")
    public void adminCancelsDeletingSale(String plantName) {
        page().clickDeleteSaleFor(plantName);
        capturedDialogText = captureDeleteDialogText(plantName);
        page().cancelDeletion();
    }

    @When("the admin confirms deleting the sale of plant {string}")
    public void adminConfirmsDeletingSale(String plantName) {
        page().clickDeleteSaleFor(plantName);
        capturedDialogText = captureDeleteDialogText(plantName);
        page().confirmDeletion();
    }

    @When("the admin submits an over-stock sale of {string} with quantity {string} and corrects it to {string} with quantity {string}")
    public void adminCorrectsOverStockSale(String badPlant, String badQty, String goodPlant, String goodQty) {
        page().submitSale(badPlant, badQty);
        capturedQuantityError = page().settle(() -> page().fieldError("Quantity"), value -> !value.isEmpty());
        capturedQuantityErrorIsRed = page().quantityErrorIsRed();
        page().selectPlant(goodPlant);
        page().enterQuantity(goodQty);
        capturedClearedError = page().settle(() -> page().fieldError("Quantity"), String::isEmpty);
        capturedClearedInvalidStyle = page().quantityHasInvalidStyle();
        capturedTotalSummary = page().settle(page()::totalSummary, value -> !value.isEmpty());
        page().clickSell();
    }

    @And("the plant {string} has an Admin sale of quantity {int}")
    public void plantHasAdminSale(String plantName, int quantity) {
        seedAdminSale(plantName, quantity);
    }

    @And("{int} uniquely named paging plants each have one Admin sale")
    public void pagingPlantsHaveOneSaleEach(int count) {
        String categoryId = plants.resolve("[category M4Ferns]");
        for (int i = 1; i <= count; i++) {
            String name = i == 1 ? "M4 Paging" : String.format("M4 Paging %02d", i);
            String plantBody = Payloads.load("plant_create.json", Map.of(
                    "name", name,
                    "categoryId", categoryId,
                    "price", "5.00",
                    "quantity", "50"));
            Response created = PlantApi.createPlant(plants.setupToken, plantBody);
            assertEquals(201, created.getStatusCode(),
                    "Precondition failed: could not create paging plant " + name + ". " + created.asString());
            plants.plantIds.put(name, created.jsonPath().getString("data.id"));
            seedAdminSale(name, 1);
        }
    }

    @Then("the sales page has columns {string}")
    public void salesPageHasColumns(String columns) {
        List<String> expected = List.of(columns.split(", ")).stream().map(String::trim).toList();
        assertEquals(expected, page().settle(page()::tableColumns, expected::equals));
    }

    @Then("both Sales pages redirect to {string}")
    public void bothSalesPagesRedirectTo(String path) {
        assertEquals(Config.baseUrl() + path, salesRedirectUrl);
        assertEquals(Config.baseUrl() + path, newSaleRedirectUrl);
    }

    @And("neither the sales list nor the Sell Plant form is displayed")
    public void neitherSalesListNorFormIsDisplayed() {
        assertFalse(capturedSalesTableDisplayed, "Sales data should not be displayed to a visitor");
        assertFalse(capturedFormDisplayed, "Sell Plant form should not be displayed");
    }

    @And("the sales list shows {string} with quantity {string} and total {string}")
    public void salesListShowsRow(String plantName, String quantity, String total) {
        assertEquals(quantity, page().settle(() -> page().saleRowQuantity(plantName), quantity::equals));
        assertEquals(total, page().settle(() -> page().saleRowTotal(plantName), total::equals));
    }

    @And("the sale for {string} shows a Sri Lanka date and the Admin badge")
    public void saleShowsLocalDateAndAdminBadge(String plantName) {
        String date = page().settle(() -> page().saleRowDate(plantName), value -> !value.isEmpty());
        Response response = PlantApi.getSales(plants.setupToken);
        assertEquals(200, response.getStatusCode(), "Could not read the recorded sale timestamp");
        List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
        Optional<Map<String, Object>> sale = rows.stream()
                .filter(row -> plantName.equals(String.valueOf(row.get("plantName"))))
                .findFirst();
        assertTrue(sale.isPresent(), "Could not find sale data for " + plantName);
        String utcDate = String.valueOf(sale.orElseThrow().get("soldDate"));
        String expectedDate = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm", Locale.ENGLISH)
                .withZone(ZoneId.of("Asia/Colombo"))
                .format(Instant.parse(utcDate));
        assertEquals(expectedDate, date, "Sold date should be rendered in Sri Lanka time");
        assertEquals("Admin", page().saleRowCustomerBadge(plantName));
        assertTrue(page().saleRowCustomerBadgeClass(plantName).contains("badge"),
                "Expected the Admin customer label to use a badge");
        assertEquals("rgb(108, 117, 125)", Color.fromString(page().saleRowCustomerBadgeBackground(plantName)).asRgb(),
                "The Admin badge should have the standard gray background");
    }

    @Then("page one of sales showed 10 rows with a summary for at least 11 sales")
    public void pageOneShowedTenRowsAndSummary() {
        assertEquals(10, firstPageRowCount);
        assertTrue(firstPageSummary.matches("Showing 1–10 of \\d+ sales"), "Unexpected summary: " + firstPageSummary);
        int total = Integer.parseInt(firstPageSummary.replaceAll("^Showing 1–10 of (\\d+) sales$", "$1"));
        assertTrue(total >= 11, "Expected at least 11 sales, got " + total);
    }

    @And("the next sales page has rows without repeating page one")
    public void nextSalesPageHasNoRepeatedRows() {
        List<String> nextRows = page().settle(page()::rowSignatures,
                rows -> !rows.isEmpty() && !rows.equals(firstPageRows));
        assertFalse(nextRows.stream().anyMatch(firstPageRows::contains),
                "A sale row was repeated across pages: " + nextRows);
    }

    @And("the Sell Plant form is displayed with its Sales breadcrumb and controls")
    public void sellPlantFormIsDisplayedWithControls() {
        assertTrue(page().formDisplayed(), "Sell Plant form was not displayed");
        assertTrue(page().buttonDisplayed("Sell"), "Sell button was not displayed");
        assertTrue(page().buttonDisplayed("Cancel"), "Cancel button was not displayed");
        assertEquals(List.of("Sales"), page().settle(page()::breadcrumbs, List.of("Sales")::equals));
        assertEquals("Select a plant", page().settle(() -> page().plantOptions().get(0), "Select a plant"::equals));
        assertEquals("", page().settle(page()::quantityValue, String::isEmpty));
    }

    @And("the Plant dropdown includes {string} and excludes {string}")
    public void plantDropdownIncludesAndExcludes(String included, String excluded) {
        List<String> options = page().settle(page()::plantOptions, values -> values.stream().anyMatch(v -> v.startsWith(included + " (Stock: ")));
        assertTrue(options.stream().anyMatch(value -> value.startsWith(included + " (Stock: ")), "Missing " + included + " in " + options);
        assertFalse(options.stream().anyMatch(value -> value.startsWith(excluded + " (Stock: ")), "Unexpected " + excluded + " in " + options);
    }

    @And("the Sell Plant options list {string} before {string}")
    public void sellPlantOptionsListOrder(String first, String second) {
        List<String> options = page().plantOptions();
        int firstIndex = optionIndex(options, first);
        int secondIndex = optionIndex(options, second);
        assertTrue(firstIndex >= 0 && secondIndex >= 0 && firstIndex < secondIndex,
                "Expected " + first + " before " + second + " in " + options);
    }

    @And("the sales list does not include {string}")
    public void salesListDoesNotInclude(String plantName) {
        if (!"/admin/sales".equals(page().currentPath())) {
            page().open("/admin/sales");
        }
        assertFalse(page().settle(() -> page().saleIsListed(plantName), listed -> !listed),
                "Unexpected sale row for " + plantName);
    }

    @And("no new sale was created")
    public void noNewSaleWasCreated() {
        Response response = PlantApi.getSales(plants.setupToken);
        assertEquals(200, response.getStatusCode(), "Could not verify sales after rejected form submission");
        List<Map<String, Object>> rows = response.jsonPath().getList("data.content");
        assertTrue(rows.stream().allMatch(row -> plants.existingSales.contains(String.valueOf(row.get("id")))),
                "A new sale was created after the form submission");
    }

    @Then("the sale delete dialog asked about {string} and promised stock restoration")
    public void saleDeleteDialogAskedAboutAndPromisedRestoration(String plantName) {
        assertTrue(capturedDialogText.contains("Are you sure you want to delete the sale of")
                        && capturedDialogText.contains(plantName)
                        && capturedDialogText.contains("The quantity will be returned to stock.")
                        && capturedDialogText.contains("Cancel") && capturedDialogText.contains("Delete"),
                "Unexpected confirmation dialog: " + capturedDialogText);
    }

    @And("the sale delete dialog is closed")
    public void saleDeleteDialogIsClosed() {
        assertFalse(page().settle(page()::dialogVisible, visible -> !visible), "Sale delete dialog is still open");
    }

    @Then("the captured quantity field showed red error {string}")
    public void capturedQuantityFieldShowedRedError(String expected) {
        assertEquals(expected, capturedQuantityError);
        assertTrue(capturedQuantityErrorIsRed, "The Quantity error should be red");
    }

    @And("the quantity validation message was cleared")
    public void quantityValidationMessageWasCleared() {
        assertEquals("", capturedClearedError);
        assertFalse(capturedClearedInvalidStyle, "Quantity field still has invalid styling");
    }

    @And("the captured sale total summary was {string}")
    public void capturedSaleTotalSummaryWas(String expected) {
        assertEquals(expected, capturedTotalSummary);
    }

    @Then("the sales form shows these errors:")
    public void salesFormShowsErrors(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String field = row.get("field");
            String expected = row.get("message");
            assertEquals(expected, page().settle(() -> page().fieldError(field), expected::equals), "Error below " + field);
            if (field.equals("Quantity")) {
                assertTrue(page().quantityErrorIsRed(), "The Quantity error should be red");
            }
        }
    }

    @And("the quantity field shows red error {string}")
    public void quantityFieldShowsRedError(String expected) {
        assertEquals(expected, page().settle(() -> page().fieldError("Quantity"), expected::equals));
        assertTrue(page().quantityErrorIsRed(), "The Quantity error should be red");
    }

    @And("the admin checks plant {string} stock is {int}")
    public void adminChecksPlantStock(String plantName, int quantity) {
        PlantPage plantPage = new PlantPage(ctx.driver);
        plantPage.open("/admin/plants");
        plantPage.searchFor(plantName);
        assertEquals(String.valueOf(quantity), plantPage.settle(() -> plantPage.rowQuantity(plantName),
                value -> value.equals(String.valueOf(quantity))));
    }

    @And("no success alert is displayed")
    public void noSuccessAlertIsDisplayed() {
        assertEquals("", page().alertMessage());
    }

    @And("the Plant dropdown no longer includes {string}")
    public void plantDropdownNoLongerIncludes(String plantName) {
        if (!"/admin/sales/new".equals(page().currentPath())) {
            page().open("/admin/sales/new");
        }
        List<String> options = page().settle(page()::plantOptions, values -> !values.isEmpty());
        assertFalse(options.stream().anyMatch(value -> value.startsWith(plantName + " (Stock: ")),
                plantName + " should not be available in the Sell Plant dropdown: " + options);
    }

    private String captureDeleteDialogText(String plantName) {
        return page().settle(page()::dialogText,
                value -> value.contains("Are you sure you want to delete the sale of")
                        && value.contains(plantName) && value.contains("The quantity will be returned to stock."));
    }

    private void seedAdminSale(String plantName, int quantity) {
        String plantId = plants.resolve("[plant " + plantName + "]");
        String body = Payloads.load("sale_create.json",
                Map.of("plantId", plantId, "quantity", String.valueOf(quantity)));
        Response sale = PlantApi.createSale(plants.setupToken, body);
        assertEquals(201, sale.getStatusCode(),
                "Precondition failed: could not record sale for " + plantName + ". " + sale.asString());
    }

    private int optionIndex(List<String> options, String plantName) {
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).startsWith(plantName + " (Stock: ")) {
                return i;
            }
        }
        return -1;
    }
}

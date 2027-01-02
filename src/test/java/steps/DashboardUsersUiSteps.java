package steps;

import api.CategoryApi;
import api.DashboardUsersApi;
import api.PlantApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import pages.AdminDashboardPage;
import pages.AdminUsersPage;
import pages.LoginPage;
import support.DashboardUsersContext;
import support.Payloads;
import support.PlantContext;
import support.TestContext;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UI step definitions for Admin Dashboard and User Management (SRS v2.2 sections 6.2 and 6.6).
 * Locators and waits live inside Page Objects; this class only invokes Page Objects and asserts with JUnit 5.
 * Shared steps from UiSteps, PlantUiSteps and CategoryUiSteps are reused without duplication.
 */
public class DashboardUsersUiSteps {

    private final TestContext ctx;
    private final DashboardUsersContext users;
    private final PlantContext plants;

    private static final Map<String, String> SUMMARY_JSON_PATHS = Map.of(
            "Main categories", "data.categories.mainCategories",
            "Sub-categories", "data.categories.subCategories",
            "Total plants", "data.plants.total",
            "Low stock", "data.plants.lowStock",
            "Total sales", "data.sales.total",
            "Total users", "data.users.total",
            "Active users", "data.users.active",
            "Inactive users", "data.users.inactive"
    );

    public DashboardUsersUiSteps(TestContext ctx, DashboardUsersContext users, PlantContext plants) {
        this.ctx = ctx;
        this.users = users;
        this.plants = plants;
    }

    private AdminDashboardPage dashboardPage() {
        return new AdminDashboardPage(ctx.driver);
    }

    private AdminUsersPage usersPage() {
        return new AdminUsersPage(ctx.driver);
    }

    // ------------------------------------------------------------------ Given / And: API setup for UI tests

    @And("the client user {string} has purchased {int} of the plant {string}")
    public void theClientUserHasPurchasedPlant(String alias, int quantity, String plantName) {
        users.ensureClient(alias);
        String username = DashboardUsersContext.usernameOf(alias);
        Response login = CategoryApi.loginAsClient(username, Config.clientPassword());
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: client login failed for " + username
                    + " (" + login.getStatusCode() + "): " + login.asString());
        }
        String clientToken = login.jsonPath().getString("data.token");
        String body = Payloads.load("sale_create.json", Map.of(
                "plantId", plants.resolve("[plant " + plantName + "]"),
                "quantity", String.valueOf(quantity)
        ));
        Response purchase = PlantApi.send(clientToken, "POST", "/api/client/purchases", body);
        if (purchase.getStatusCode() != 201) {
            throw new IllegalStateException("Precondition failed: client purchase failed ("
                    + purchase.getStatusCode() + "): " + purchase.asString());
        }
    }

    // ------------------------------------------------------------------ When / And: browser navigation & actions

    @When("the admin signs in through the Admin Login page")
    public void theAdminSignsInThroughAdminLoginPage() {
        LoginPage loginPage = new LoginPage(ctx.driver);
        String adminUser = Config.adminUsername();
        String adminPass = Config.adminPassword();
        loginPage.loginAs(adminUser, adminPass);
    }

    @When("the {word} opens the Dashboard page")
    public void theRoleOpensTheDashboardPage(String role) {
        dashboardPage().open();
    }

    @And("the {word} opens the Users page")
    public void theRoleOpensTheUsersPage(String role) {
        usersPage().open();
    }

    @And("the admin clicks View users on the Client Users card")
    public void theAdminClicksViewUsersOnClientUsersCard() {
        dashboardPage().clickViewUsers();
    }

    // ------------------------------------------------------------------ Then / And: Dashboard checks

    @And("the dashboard displays the summary cards {string}")
    public void theDashboardDisplaysTheSummaryCards(String expectedCards) {
        List<String> expected = Arrays.stream(expectedCards.split(",")).map(String::trim).toList();
        AdminDashboardPage page = dashboardPage();
        assertEquals(expected, page.settle(page::summaryCardTitles, expected::equals), "Dashboard summary cards");
    }

    @Then("the dashboard card counts have increased by:")
    public void theDashboardCardCountsHaveIncreasedBy(DataTable table) {
        AdminDashboardPage page = dashboardPage();
        for (Map<String, String> row : table.asMaps()) {
            String stat = row.get("stat");
            long before = users.baselineSummary.jsonPath().getLong(SUMMARY_JSON_PATHS.get(stat));
            long expectedIncrease = Long.parseLong(row.get("increase"));
            String expectedFormatted = formatCount(before + expectedIncrease);
            String actualText = page.settle(() -> page.statValue(stat), expectedFormatted::equals);
            assertEquals(expectedFormatted, actualText, "Dashboard stat '" + stat + "'");
        }
    }

    @And("the dashboard Categories and Plants card values match the live Admin summary")
    public void theDashboardCategoriesAndPlantsMatchLiveSummary() {
        Response live = DashboardUsersApi.getDashboardSummary(users.setupToken);
        assertEquals(200, live.getStatusCode());
        AdminDashboardPage page = dashboardPage();
        for (String stat : List.of("Main categories", "Sub-categories", "Total plants", "Low stock")) {
            String expected = formatCount(live.jsonPath().getLong(SUMMARY_JSON_PATHS.get(stat)));
            assertEquals(expected, page.statValue(stat), "Formatted value for " + stat);
        }
    }

    @Then("the dashboard Sales card has increased by {int} sales and revenue {string}")
    public void theDashboardSalesCardHasIncreasedBy(int expectedSalesDelta, String expectedRevenueDelta) {
        AdminDashboardPage page = dashboardPage();
        long salesBefore = users.baselineSummary.jsonPath().getLong("data.sales.total");
        BigDecimal revBefore = new BigDecimal(users.baselineSummary.jsonPath().getString("data.sales.revenue"));

        String expectedSalesText = formatCount(salesBefore + expectedSalesDelta);
        BigDecimal expectedRevenueTotal = revBefore.add(new BigDecimal(expectedRevenueDelta));
        String expectedRevenueText = formatMoney(expectedRevenueTotal);

        assertEquals(expectedSalesText, page.settle(() -> page.statValue("Total sales"), expectedSalesText::equals),
                "Dashboard Total sales");
        assertEquals(expectedRevenueText, page.settle(() -> page.statValue("Total revenue"), expectedRevenueText::equals),
                "Dashboard Total revenue");
        assertTrue(expectedRevenueText.contains(",") && expectedRevenueText.matches(".*\\.\\d{2}"),
                "Total revenue should display thousands separator and two decimal places: " + expectedRevenueText);
    }

    @Then("the dashboard Client Users card counts match the Admin users list excluding Admins")
    public void theDashboardClientUsersCardCountsMatchUsersList() {
        AdminDashboardPage page = dashboardPage();
        long totalClients = DashboardUsersApi.getUsers(users.setupToken, "size=1").jsonPath().getLong("data.totalElements");
        long activeClients = DashboardUsersApi.getUsers(users.setupToken, "size=1&status=ACTIVE").jsonPath().getLong("data.totalElements");
        long inactiveClients = DashboardUsersApi.getUsers(users.setupToken, "size=1&status=INACTIVE").jsonPath().getLong("data.totalElements");

        assertEquals(activeClients + inactiveClients, totalClients, "Total client users must equal active + inactive (no Admins)");
        String expectedTotal = formatCount(totalClients);
        String expectedActive = formatCount(activeClients);
        String expectedInactive = formatCount(inactiveClients);

        assertEquals(expectedTotal, page.settle(() -> page.statValue("Total users"), expectedTotal::equals), "Client Users Total");
        assertEquals(expectedActive, page.settle(() -> page.statValue("Active users"), expectedActive::equals), "Client Users Active");
        assertEquals(expectedInactive, page.settle(() -> page.statValue("Inactive users"), expectedInactive::equals), "Client Users Inactive");
    }

    @And("the users table is not displayed")
    public void theUsersTableIsNotDisplayed() {
        assertFalse(usersPage().usersTableDisplayed(), "Users table must not be visible on login page");
    }

    // ------------------------------------------------------------------ formatting helpers

    private static String formatCount(long count) {
        return NumberFormat.getIntegerInstance(Locale.US).format(count);
    }

    private static String formatMoney(BigDecimal amount) {
        DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return df.format(amount);
    }
}

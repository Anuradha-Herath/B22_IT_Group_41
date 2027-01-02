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
import pages.ClientAppPage;
import pages.LoginPage;
import support.DashboardUsersContext;
import support.Payloads;
import support.PlantContext;
import support.TestContext;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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

    private ClientAppPage clientPage() {
        return new ClientAppPage(ctx.driver);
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

    @And("at least {int} client users exist including an inactive client")
    public void atLeastClientUsersExistIncludingInactive(int minTotal) {
        String inactiveId = users.ensureClient("pg_inact");
        Response deact = DashboardUsersApi.deactivateUser(users.setupToken, inactiveId);
        if (deact.getStatusCode() != 200 && deact.getStatusCode() != 409) {
            throw new IllegalStateException("Precondition failed: could not deactivate pg_inact");
        }
        int current = DashboardUsersApi.getUsers(users.setupToken, "size=1").jsonPath().getInt("data.totalElements");
        for (int i = 1; current < minTotal && i <= minTotal; i++) {
            users.ensureClient(String.format("pg_%02d", i));
            current = DashboardUsersApi.getUsers(users.setupToken, "size=1").jsonPath().getInt("data.totalElements");
        }
    }

    @And("the client user {string} is logged in to the Client App")
    public void theClientUserIsLoggedInToTheClientApp(String alias) {
        String username = DashboardUsersContext.usernameOf(alias);
        clientPage().loginAsClient(username, Config.clientPassword());
    }

    @And("the client user {string} is logged in to the Client App before being deactivated")
    public void theClientUserIsLoggedInBeforeBeingDeactivated(String alias) {
        String username = DashboardUsersContext.usernameOf(alias);
        clientPage().loginAsClient(username, Config.clientPassword());
        Response deact = DashboardUsersApi.deactivateUser(users.setupToken, users.userIds.get(alias));
        if (deact.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: could not deactivate " + username
                    + " (" + deact.getStatusCode() + ")");
        }
        users.baselineSummary = DashboardUsersApi.getDashboardSummary(users.setupToken);
        if (users.baselineSummary.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: could not record dashboard summary");
        }
    }

    @And("the admin has deactivated the client user {string} on the Users page")
    public void theAdminHasDeactivatedClientUserOnUsersPage(String alias) {
        String username = DashboardUsersContext.usernameOf(alias);
        AdminUsersPage page = usersPage();
        page.open();
        page.searchFor(username);
        page.clickDeactivateOn(username);
        page.confirmDeactivation();
        String alert = page.alertMessage();
        if (!"User deactivated successfully.".equals(alert)) {
            throw new IllegalStateException("Precondition failed: expected deactivation alert but saw '" + alert + "'");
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

    @When("the admin searches the users for {string}")
    public void theAdminSearchesTheUsersFor(String query) {
        usersPage().searchFor(query);
    }

    @And("the admin searches the users by pressing Enter for {string}")
    public void theAdminSearchesTheUsersByPressingEnter(String query) {
        usersPage().searchByPressingEnter(query);
    }

    @And("the admin resets the users filters")
    public void theAdminResetsTheUsersFilters() {
        usersPage().clickReset();
    }

    @When("the admin selects {string} in the users Status filter")
    public void theAdminSelectsInUsersStatusFilter(String optionText) {
        usersPage().selectStatusFilter(optionText);
    }

    @When("the admin clicks the {string} column header on the Users table")
    public void theAdminClicksColumnHeaderOnUsersTable(String columnLabel) {
        usersPage().clickColumnSort(columnLabel);
    }

    @When("the admin clicks Deactivate on the client user {string}")
    public void theAdminClicksDeactivateOnClientUser(String alias) {
        usersPage().clickDeactivateOn(DashboardUsersContext.usernameOf(alias));
    }

    @When("the admin clicks Activate on the client user {string}")
    public void theAdminClicksActivateOnClientUser(String alias) {
        usersPage().clickActivateOn(DashboardUsersContext.usernameOf(alias));
    }

    @And("the admin confirms deactivating the user")
    public void theAdminConfirmsDeactivatingTheUser() {
        usersPage().confirmDeactivation();
    }

    @And("the admin cancels deactivating the user")
    public void theAdminCancelsDeactivatingTheUser() {
        usersPage().cancelDeactivation();
    }

    @When("the client opens the My Purchases page")
    public void theClientOpensTheMyPurchasesPage() {
        clientPage().openPurchases();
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

    // ------------------------------------------------------------------ Then / And: Users list checks

    @Then("the users table has the columns {string}")
    public void theUsersTableHasTheColumns(String expectedColumns) {
        List<String> expected = Arrays.stream(expectedColumns.split(",")).map(String::trim).toList();
        AdminUsersPage page = usersPage();
        assertEquals(expected, page.settle(page::tableColumns, expected::equals), "Users table columns");
    }

    @And("the users table shows 10 client rows on page 1 without any Admin account")
    public void theUsersTableShowsTenClientRowsWithoutAdmin() {
        AdminUsersPage page = usersPage();
        assertEquals(10, page.settle(page::dataRowCount, count -> count == 10), "Rows shown on page 1");
        List<String> usernames = page.listedUsernames();
        assertFalse(usernames.stream().anyMatch("admin"::equalsIgnoreCase),
                "Admin account must not appear on /admin/users: " + usernames);
    }

    @And("the users list summary matches page 1 of total client users and pagination is shown")
    public void theUsersListSummaryMatchesPageOneAndPaginationShown() {
        AdminUsersPage page = usersPage();
        int total = DashboardUsersApi.getUsers(users.setupToken, "size=1").jsonPath().getInt("data.totalElements");
        assertTrue(total > 10, "Expected more than 10 client users for pagination test, got " + total);
        String expectedSummary = "Showing 1–10 of " + formatCount(total) + " users";
        assertEquals(expectedSummary, page.settle(page::summaryText, expectedSummary::equals), "Users list summary");
        assertTrue(page.settle(page::paginationVisible, shown -> shown), "Pagination controls should be visible");
    }

    @And("every listed user shows a Sri Lanka registered date, a colored status badge, and no edit or delete actions")
    public void everyListedUserShowsSriLankaDateColoredBadgeAndNoEditDelete() {
        AdminUsersPage page = usersPage();
        ZoneId colombo = ZoneId.of("Asia/Colombo");
        List<String> usernames = page.listedUsernames();
        assertFalse(usernames.isEmpty(), "Expected listed user rows");

        for (String username : usernames) {
            String displayedDate = page.rowRegisteredDateText(username);
            String isoInstant = page.rowRegisteredIsoInstant(username);
            assertTrue(displayedDate.matches("\\d{2} [A-Z][a-z]{2,3} \\d{4}"),
                    "Registered Date must match 'DD MMM YYYY', got: " + displayedDate);
            ZonedDateTime sriLankaDate = Instant.parse(isoInstant).atZone(colombo);
            String expectedDay = String.format("%02d", sriLankaDate.getDayOfMonth());
            String expectedYear = String.valueOf(sriLankaDate.getYear());
            assertTrue(displayedDate.startsWith(expectedDay + " ") && displayedDate.endsWith(" " + expectedYear),
                    "Displayed date '" + displayedDate + "' does not match Asia/Colombo date of " + isoInstant);
        }
        assertTrue(page.allBadgesUseExpectedColors(), "Active badges must be green and Inactive badges grey");
        assertFalse(page.anyRowHasEditOrDeleteAction(), "Admin must not see Edit or Delete buttons on /admin/users");
    }

    @Then("the users search box has placeholder {string}")
    public void theUsersSearchBoxHasPlaceholder(String expectedPlaceholder) {
        assertEquals(expectedPlaceholder, usersPage().searchPlaceholder(), "Users search placeholder");
    }

    @And("the users table lists the client {string} and excludes {string}")
    public void theUsersTableListsClientAndExcludes(String includedAlias, String excludedAlias) {
        String included = DashboardUsersContext.usernameOf(includedAlias);
        String excluded = DashboardUsersContext.usernameOf(excludedAlias);
        AdminUsersPage page = usersPage();
        List<String> actual = page.settle(page::listedUsernames,
                list -> list.contains(included) && !list.contains(excluded));
        assertTrue(actual.contains(included), "Expected " + included + " in " + actual);
        assertFalse(actual.contains(excluded), "Expected " + excluded + " to be excluded from " + actual);
    }

    @And("the users search box is empty and the status filter shows {string}")
    public void theUsersSearchBoxIsEmptyAndStatusFilterShows(String expectedStatus) {
        AdminUsersPage page = usersPage();
        assertEquals("", page.settle(page::searchInputValue, String::isEmpty), "Search box after Reset");
        assertEquals(expectedStatus, page.settle(page::selectedStatusFilter, expectedStatus::equals),
                "Status filter after Reset");
    }

    @Then("the users table shows the empty message {string} with zero user rows")
    public void theUsersTableShowsEmptyMessageWithZeroRows(String expectedMessage) {
        AdminUsersPage page = usersPage();
        assertEquals(expectedMessage, page.settle(page::emptyStateText, expectedMessage::equals), "Empty state message");
        assertEquals(0, page.dataRowCount(), "User data rows when empty");
    }

    @And("the users pagination is hidden")
    public void theUsersPaginationIsHidden() {
        AdminUsersPage page = usersPage();
        assertFalse(page.settle(page::paginationVisible, shown -> !shown), "Pagination should be hidden when <= 1 page");
    }

    @And("every listed user has a grey {string} badge and an {string} action")
    public void everyListedUserHasGreyBadgeAndAction(String expectedBadge, String expectedAction) {
        AdminUsersPage page = usersPage();
        List<String> usernames = page.settle(page::listedUsernames, list -> !list.isEmpty());
        for (String username : usernames) {
            assertEquals(expectedBadge, page.rowStatusBadgeText(username), "Badge text for " + username);
            assertEquals("grey", page.rowStatusBadgeColor(username), "Badge color for " + username);
            assertEquals(expectedAction, page.rowActionText(username), "Action button for " + username);
        }
    }

    @Then("the {string} column shows an {string} sort arrow and usernames are ordered {string}")
    public void theColumnShowsSortArrowAndUsernamesOrdered(String columnLabel, String direction, String order) {
        AdminUsersPage page = usersPage();
        assertTrue(page.settle(() -> page.columnShowsSortDirection(columnLabel, direction), ok -> ok),
                columnLabel + " header should indicate " + direction + " sort");
        List<String> actual = page.settle(page::listedUsernames, list -> list.size() >= 3);
        List<String> expected = new ArrayList<>(actual);
        Comparator<String> cmp = String.CASE_INSENSITIVE_ORDER;
        expected.sort("descending".equalsIgnoreCase(order) ? cmp.reversed() : cmp);
        assertEquals(expected, actual, "Listed usernames should be ordered " + order);
    }

    @And("the {string} column shows an {string} sort arrow")
    public void theColumnShowsSortArrow(String columnLabel, String direction) {
        AdminUsersPage page = usersPage();
        assertTrue(page.settle(() -> page.columnShowsSortDirection(columnLabel, direction), ok -> ok),
                columnLabel + " header should indicate " + direction + " sort");
    }

    @And("the non-sortable user columns {string} are not clickable")
    public void theNonSortableUserColumnsAreNotClickable(String columns) {
        AdminUsersPage page = usersPage();
        for (String col : Arrays.stream(columns.split(",")).map(String::trim).toList()) {
            assertFalse(page.columnHasSortButton(col), "Column '" + col + "' must not be clickable for sorting");
        }
    }

    // ------------------------------------------------------------------ Then / And: Deactivate / Activate & Client session checks

    @Then("the deactivate user dialog is titled {string} and asks about the client {string}")
    public void theDeactivateUserDialogIsTitledAndAsksAbout(String expectedTitle, String alias) {
        String username = DashboardUsersContext.usernameOf(alias);
        String expectedPrompt = "Are you sure you want to deactivate " + username + "?";
        AdminUsersPage page = usersPage();
        assertTrue(page.settle(page::dialogVisible, shown -> shown), "Deactivate confirmation dialog should open");
        assertEquals(expectedTitle, page.dialogTitleText(), "Deactivate dialog title");
        assertEquals(expectedPrompt, page.dialogMessageText(), "Deactivate dialog prompt");
        assertTrue(page.dialogShowsCancelAndDeactivateButtons(), "Dialog must show Cancel and Deactivate buttons");
    }

    @And("the deactivate user dialog is closed")
    public void theDeactivateUserDialogIsClosed() {
        AdminUsersPage page = usersPage();
        assertFalse(page.settle(page::dialogVisible, shown -> !shown), "Deactivate user dialog should be closed");
    }

    @Then("no confirmation dialog is shown on the Users page")
    public void noConfirmationDialogIsShownOnUsersPage() {
        assertFalse(usersPage().dialogVisible(), "Activating a user must not open a confirmation dialog");
    }

    @And("the user row for {string} shows a {string} {string} badge and a(n) {string} button")
    public void theUserRowShowsBadgeAndButton(String alias, String expectedColor, String expectedBadge, String expectedAction) {
        String username = DashboardUsersContext.usernameOf(alias);
        AdminUsersPage page = usersPage();
        // Read stored backend state first so any post-dialog async PATCH + table reload has settled.
        Response list = DashboardUsersApi.getUsers(users.setupToken, "search=" + username + "&size=10");
        assertEquals(200, list.getStatusCode());
        String expectedApiStatus = "Active".equalsIgnoreCase(expectedBadge) ? "ACTIVE" : "INACTIVE";

        assertEquals(expectedBadge, page.settle(() -> page.rowStatusBadgeText(username), expectedBadge::equals),
                "Status badge text for " + username);
        assertEquals(expectedColor, page.rowStatusBadgeColor(username), "Status badge color for " + username);
        assertEquals(expectedAction, page.rowActionText(username), "Action button for " + username);

        List<Map<String, Object>> rows = DashboardUsersApi.getUsers(users.setupToken, "search=" + username + "&size=10")
                .jsonPath().getList("data.content");
        String actualApiStatus = rows.stream()
                .filter(r -> username.equals(r.get("username")))
                .map(r -> String.valueOf(r.get("status")))
                .findFirst()
                .orElse("");
        assertEquals(expectedApiStatus, actualApiStatus, "Backend status for " + username);
    }

    @Then("the client is redirected to {string} with the message {string}")
    public void theClientIsRedirectedWithMessage(String expectedPath, String expectedMessage) {
        ClientAppPage page = clientPage();
        assertEquals(expectedPath, page.settle(page::currentPath, expectedPath::equals), "Client redirect path");
        assertEquals(expectedMessage, page.alertMessage(), "Client login alert message");
    }

    @And("the pre-deactivation Client session is rejected when opening My Purchases")
    public void thePreDeactivationClientSessionIsRejected() {
        ClientAppPage page = clientPage();
        page.openPurchases();
        assertEquals("/client/login", page.settle(page::currentPath, "/client/login"::equals),
                "Pre-deactivation session must not be restored after reactivation");
    }

    @And("the client user {string} logs in with their existing password and sees {string} in My Purchases")
    public void theClientUserLogsInAndSeesPurchase(String alias, String expectedPlant) {
        String username = DashboardUsersContext.usernameOf(alias);
        ClientAppPage page = clientPage();
        page.submitLoginForm(username, Config.clientPassword());
        assertEquals("/client/purchases", page.settle(page::currentPath, "/client/purchases"::equals),
                "Reactivated client should reach My Purchases after fresh login");
        List<String> plantsShown = page.settle(page::listedPurchasedPlants, list -> list.contains(expectedPlant));
        assertTrue(plantsShown.contains(expectedPlant),
                "Retained purchase '" + expectedPlant + "' should be visible in My Purchases, saw: " + plantsShown);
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

package steps;

import api.CategoryApi;
import api.DashboardUsersApi;
import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.DashboardUsersContext;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Admin Dashboard and User Management API steps (SRS 6.2 and 6.6).
 * Login, status code, message and success-flag steps come from the shared ApiSteps and PlantApiSteps classes.
 * Every assertion is a JUnit 5 assertion on an extracted Response.
 */
public class DashboardUsersApiSteps {

    private final TestContext ctx;
    private final DashboardUsersContext users;

    public DashboardUsersApiSteps(TestContext ctx, DashboardUsersContext users) {
        this.ctx = ctx;
        this.users = users;
    }

    // ------------------------------------------------------------------ Given / And: test data

    @And("the current dashboard summary is recorded")
    public void theCurrentDashboardSummaryIsRecorded() {
        users.baselineSummary = DashboardUsersApi.getDashboardSummary(users.setupToken);
        if (users.baselineSummary.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: could not read dashboard summary ("
                    + users.baselineSummary.getStatusCode() + ")");
        }
    }

    @And("the client user {string} exists with status {string}")
    public void theClientUserExistsWithStatus(String alias, String status) {
        String id = users.ensureClient(alias);
        Response change = "INACTIVE".equals(status)
                ? DashboardUsersApi.deactivateUser(users.setupToken, id)
                : DashboardUsersApi.activateUser(users.setupToken, id);
        int code = change.getStatusCode();
        if (code != 200 && code != 409) {
            throw new IllegalStateException("Precondition failed: could not set " + alias + " to " + status
                    + ": " + change.asString());
        }
    }

    @And("the client user {string} logs in and stores a session token")
    public void theClientUserLogsInAndStoresToken(String alias) {
        String username = DashboardUsersContext.usernameOf(alias);
        Response login = CategoryApi.loginAsClient(username, Config.clientPassword());
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: client login failed for " + username
                    + " (" + login.getStatusCode() + "): " + login.asString());
        }
        String token = login.jsonPath().getString("data.token");
        users.clientTokens.put(alias, token);
        ctx.clientToken = token;
    }

    @And("the client user {string} has been deactivated by the admin")
    public void theClientUserHasBeenDeactivatedByAdmin(String alias) {
        String id = users.userIds.get(alias);
        Response res = DashboardUsersApi.deactivateUser(ctx.token, id);
        if (res.getStatusCode() != 200) {
            throw new IllegalStateException("Precondition failed: could not deactivate " + alias
                    + " (" + res.getStatusCode() + "): " + res.asString());
        }
    }

    // ------------------------------------------------------------------ When: the single request under test

    @When("the {word} requests the dashboard summary")
    public void theRoleRequestsTheDashboardSummary(String role) {
        ctx.response = DashboardUsersApi.getDashboardSummary(tokenFor(role));
    }

    @When("the admin requests the users list")
    public void theAdminRequestsTheUsersList() {
        ctx.response = DashboardUsersApi.getUsers(ctx.token, "");
    }

    @When("the admin requests the users list with query {string}")
    public void theAdminRequestsTheUsersListWithQuery(String query) {
        ctx.response = DashboardUsersApi.getUsers(ctx.token, query);
    }

    @When("the admin deactivates the client user {string}")
    public void theAdminDeactivatesTheClientUser(String alias) {
        ctx.response = DashboardUsersApi.deactivateUser(ctx.token, users.userIds.get(alias));
    }

    @When("the admin deactivates user id {string}")
    public void theAdminDeactivatesUserId(String userId) {
        ctx.response = DashboardUsersApi.deactivateUser(ctx.token, userId);
    }

    @When("the admin activates the client user {string}")
    public void theAdminActivatesTheClientUser(String alias) {
        ctx.response = DashboardUsersApi.activateUser(ctx.token, users.userIds.get(alias));
    }

    // ------------------------------------------------------------------ Then / And: response checks

    @And("the dashboard summary has increased by:")
    public void theDashboardSummaryHasIncreasedBy(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String path = "data." + row.get("field");
            BigDecimal before = number(users.baselineSummary, path);
            BigDecimal after = number(ctx.response, path);
            BigDecimal expected = new BigDecimal(row.get("increase"));
            assertEquals(0, expected.compareTo(after.subtract(before)),
                    row.get("field") + " should increase by " + expected + " (before " + before + ", after " + after + ")");
        }
    }

    @And("the dashboard client user counts match the Admin users list")
    public void theDashboardClientUserCountsMatchTheUsersList() {
        assertEquals(totalUsers(""), ctx.response.jsonPath().getInt("data.users.total"), "users.total");
        assertEquals(totalUsers("&status=ACTIVE"), ctx.response.jsonPath().getInt("data.users.active"), "users.active");
        assertEquals(totalUsers("&status=INACTIVE"), ctx.response.jsonPath().getInt("data.users.inactive"), "users.inactive");
    }

    @And("the users list is on page {int} with page size {int}")
    public void theUsersListIsOnPageWithSize(int expectedPage, int expectedSize) {
        assertEquals(expectedPage, ctx.response.jsonPath().getInt("data.page"), "data.page");
        assertEquals(expectedSize, ctx.response.jsonPath().getInt("data.size"), "data.size");
    }

    @And("the users list contains only CLIENT accounts with UTC timestamps sorted newest first")
    public void theUsersListContainsOnlyClientsWithUtcTimestampsDesc() {
        List<Map<String, Object>> rows = ctx.response.jsonPath().getList("data.content");
        assertNotNull(rows, "data.content should not be null");
        assertFalse(rows.isEmpty(), "Expected at least one Client account in data.content");
        assertTrue(rows.size() <= 10, "Default page should return at most 10 rows");

        Instant previous = null;
        for (Map<String, Object> row : rows) {
            assertEquals("CLIENT", String.valueOf(row.get("role")), "Admin accounts must not appear in /api/admin/users");
            assertFalse("admin".equalsIgnoreCase(String.valueOf(row.get("username"))), "Default admin must be excluded");

            String registeredAt = String.valueOf(row.get("registeredAt"));
            assertTrue(registeredAt.endsWith("Z"), "registeredAt must be UTC ISO-8601 ending with Z: " + registeredAt);
            Instant current = Instant.parse(registeredAt);
            if (previous != null) {
                assertFalse(current.isAfter(previous),
                        "Users must be sorted by registeredAt descending: " + previous + " followed by " + current);
            }
            previous = current;
        }
    }

    @And("the users list contains the client {string} with status {string}")
    public void theUsersListContainsClientWithStatus(String alias, String expectedStatus) {
        String expectedUsername = DashboardUsersContext.usernameOf(alias);
        List<Map<String, Object>> rows = ctx.response.jsonPath().getList("data.content");
        assertNotNull(rows, "data.content should not be null");

        Map<String, Object> match = null;
        for (Map<String, Object> row : rows) {
            assertEquals(expectedStatus, String.valueOf(row.get("status")),
                    "Every returned user must match filtered status " + expectedStatus);
            if (expectedUsername.equals(row.get("username"))) {
                match = row;
            }
        }
        assertNotNull(match, "Expected user " + expectedUsername + " in filtered results");
        assertEquals("CLIENT", String.valueOf(match.get("role")));
    }

    @And("the users list does not contain the client {string}")
    public void theUsersListDoesNotContainClient(String alias) {
        String unexpectedUsername = DashboardUsersContext.usernameOf(alias);
        List<String> usernames = ctx.response.jsonPath().getList("data.content.username", String.class);
        assertFalse(usernames.contains(unexpectedUsername),
                "Filtered users list must not contain " + unexpectedUsername + ": " + usernames);
    }

    @And("the users list is sorted by username ascending")
    public void theUsersListIsSortedByUsernameAscending() {
        List<String> usernames = ctx.response.jsonPath().getList("data.content.username", String.class);
        assertTrue(usernames.size() >= 3, "Expected at least 3 client users to verify sorting, got: " + usernames);
        List<String> expectedOrder = new ArrayList<>(usernames);
        expectedOrder.sort(String.CASE_INSENSITIVE_ORDER);
        assertEquals(expectedOrder, usernames, "Usernames must be sorted alphabetically ascending");
    }

    @And("the returned user data matches the client {string} with status {string}")
    public void theReturnedUserDataMatchesClientWithStatus(String alias, String expectedStatus) {
        String expectedUsername = DashboardUsersContext.usernameOf(alias);
        assertEquals(users.userIds.get(alias), ctx.response.jsonPath().getString("data.id"), "data.id");
        assertEquals(expectedUsername, ctx.response.jsonPath().getString("data.username"), "data.username");
        assertEquals("CLIENT", ctx.response.jsonPath().getString("data.role"), "data.role");
        assertEquals(expectedStatus, ctx.response.jsonPath().getString("data.status"), "data.status");
    }

    @And("the stored client user {string} has status {string}")
    public void theStoredClientUserHasStatus(String alias, String expectedStatus) {
        String username = DashboardUsersContext.usernameOf(alias);
        Response list = DashboardUsersApi.getUsers(users.setupToken, "search=" + username + "&size=100");
        assertEquals(200, list.getStatusCode(), "Could not verify stored user status");
        List<Map<String, Object>> rows = list.jsonPath().getList("data.content");
        Map<String, Object> found = null;
        for (Map<String, Object> row : rows) {
            if (username.equals(row.get("username"))) {
                found = row;
                break;
            }
        }
        assertNotNull(found, "Stored user " + username + " should exist in /api/admin/users");
        assertEquals(expectedStatus, String.valueOf(found.get("status")), "Stored status for " + username);
    }

    // ------------------------------------------------------------------ helpers (not step definitions)

    private String tokenFor(String role) {
        switch (role) {
            case "client":
                return ctx.clientToken;
            case "visitor":
                return null;
            default:
                return ctx.token;
        }
    }

    private int totalUsers(String filter) {
        Response list = DashboardUsersApi.getUsers(users.setupToken, "size=1" + filter);
        assertEquals(200, list.getStatusCode(), "Could not read the Admin users list. " + list.asString());
        return list.jsonPath().getInt("data.totalElements");
    }

    private BigDecimal number(Response response, String path) {
        return new BigDecimal(response.jsonPath().getString(path));
    }
}

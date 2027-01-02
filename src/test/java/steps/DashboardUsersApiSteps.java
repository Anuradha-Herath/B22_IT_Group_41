package steps;

import api.DashboardUsersApi;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.DashboardUsersContext;
import support.TestContext;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

    // ------------------------------------------------------------------ When: the single request under test

    @When("the {word} requests the dashboard summary")
    public void theRoleRequestsTheDashboardSummary(String role) {
        ctx.response = DashboardUsersApi.getDashboardSummary(tokenFor(role));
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

package support;

import api.DashboardUsersApi;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-scenario state of the Admin Dashboard and User Management module (PicoContainer creates one per scenario).
 * Test users use the fixed prefix "m1du_" so they never collide with seeded data (admin, user) or other members.
 * Users cannot be deleted through the API (SRS 6.6), so the same fixture users are reused on every run
 * and their status is restored by DashboardUsersHooks after each scenario.
 */
public class DashboardUsersContext {

    public static final String USERNAME_PREFIX = "m1du_";
    public static final String TEST_PASSWORD = "M1du@Pass1";

    /** Admin token used for setup and cleanup, independent of the token the scenario itself tests with. */
    public String setupToken;

    /** Alias (e.g. "active") to database id of the fixture users used in this scenario. */
    public final Map<String, String> userIds = new HashMap<>();

    /** Alias to a Client token captured during the scenario (e.g. before deactivation). */
    public final Map<String, String> clientTokens = new HashMap<>();

    /** Dashboard summary read before the scenario created its own data, used to check the increase. */
    public Response baselineSummary;

    /** Every user whose status the scenario may change; restored to ACTIVE in the @After hook. */
    public final Set<String> touchedUserIds = new LinkedHashSet<>();

    public static String usernameOf(String alias) {
        return USERNAME_PREFIX + alias;
    }

    /**
     * Returns the id of the fixture Client user for the alias, registering it first if it does not exist yet.
     * Registration answers 409 when the user is already there, which is expected on repeated runs.
     */
    public String ensureClient(String alias) {
        String username = usernameOf(alias);
        DashboardUsersApi.registerClient(DashboardUsersApi.registerPayload(
                "M1DU " + alias, username + "@m1du.test", username, TEST_PASSWORD));
        String id = findUserId(username);
        if (id == null) {
            throw new IllegalStateException("Fixture user could not be created or found: " + username);
        }
        userIds.put(alias, id);
        touchedUserIds.add(id);
        return id;
    }

    /** Looks up a Client user id by exact username through the Admin users endpoint, or null if absent. */
    public String findUserId(String username) {
        Response res = DashboardUsersApi.getUsers(setupToken, "search=" + username + "&size=100");
        List<Map<String, Object>> rows = res.jsonPath().getList("data.content");
        if (rows == null) {
            return null;
        }
        for (Map<String, Object> row : rows) {
            if (username.equalsIgnoreCase(String.valueOf(row.get("username")))) {
                return String.valueOf(row.get("id"));
            }
        }
        return null;
    }
}

package hooks;

import api.CategoryApi;
import api.DashboardUsersApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import support.DashboardUsersContext;

/**
 * Setup token and guaranteed cleanup for the @dashboard-users scenarios.
 * Browser start/stop stays in the shared Hooks class.
 */
public class DashboardUsersHooks {

    private final DashboardUsersContext users;

    public DashboardUsersHooks(DashboardUsersContext users) {
        this.users = users;
    }

    @Before(value = "@dashboard-users", order = 0)
    public void loginForSetup() {
        users.setupToken = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword())
                .jsonPath().getString("data.token");
    }

    /**
     * Runs like finally: every user the scenario touched is set back to ACTIVE, so the next run
     * starts from the same state. A 409 "User is already active" answer is expected and ignored.
     */
    @After(value = "@dashboard-users", order = 19000)
    public void restoreTouchedUsers() {
        if (users.setupToken == null) return;
        for (String id : users.touchedUserIds) {
            DashboardUsersApi.activateUser(users.setupToken, id);
        }
    }
}

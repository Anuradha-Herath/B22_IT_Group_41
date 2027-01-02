package hooks;

import api.CategoryApi;
import api.PlantApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.restassured.response.Response;
import support.ClientProtectedContext;
import support.PlantContext;

import java.util.ArrayList;
import java.util.List;

public class ClientProtectedHooks {
    private final ClientProtectedContext clientProtected;
    private final PlantContext plants;

    public ClientProtectedHooks(ClientProtectedContext clientProtected, PlantContext plants) {
        this.clientProtected = clientProtected;
        this.plants = plants;
    }

    @Before(value = "@m6", order = 0)
    public void prepareAdminToken() {
        Response login = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        if (login.getStatusCode() != 200) {
            throw new IllegalStateException("M6 test setup could not authenticate as Admin: " + login.asString());
        }
        clientProtected.setupToken = login.jsonPath().getString("data.token");
        if (clientProtected.setupToken == null || clientProtected.setupToken.isBlank()) {
            throw new IllegalStateException("M6 test setup Admin login returned no token");
        }
        plants.setupToken = clientProtected.setupToken;
    }

    @After(value = "@m6", order = 30000)
    public void cleanM6TestData() {
        if (clientProtected.setupToken == null || clientProtected.setupToken.isBlank()) {
            return;
        }

        List<String> failures = new ArrayList<>();
        for (String id : clientProtected.saleIds) {
            Response deleted = PlantApi.deleteSale(clientProtected.setupToken, id);
            if (deleted.getStatusCode() != 200) {
                failures.add("sales record " + id + " returned " + deleted.getStatusCode()
                        + ": " + deleted.asString());
            }
        }
        for (String id : clientProtected.plantIds.values()) {
            Response deleted = PlantApi.deletePlant(clientProtected.setupToken, id);
            if (deleted.getStatusCode() != 200) {
                failures.add("plants record " + id + " returned " + deleted.getStatusCode()
                        + ": " + deleted.asString());
            }
        }

        if (!failures.isEmpty()) {
            throw new IllegalStateException("M6 test cleanup failed: " + String.join("; ", failures));
        }
    }
}

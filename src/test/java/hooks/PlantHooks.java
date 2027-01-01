package hooks;

import api.CategoryApi;
import api.PlantApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import support.PlantContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data snapshot and guaranteed cleanup for the @plants scenarios.
 * Browser start/stop and the category clean-up stay in the shared Hooks class.
 */
public class PlantHooks {

    private final PlantContext plants;

    public PlantHooks(PlantContext plants) {
        this.plants = plants;
    }

    /** Remembers which plants and sales already exist so @After removes only what the scenario created. */
    @Before(value = "@plants", order = 0)
    public void snapshotExistingData() {
        plants.setupToken = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword())
                .jsonPath().getString("data.token");
        collectIds(PlantApi.getSales(plants.setupToken).jsonPath().getList("data.content"), plants.existingSales);
        collectIds(PlantApi.getPlants(plants.setupToken, "size=100").jsonPath().getList("data.content"), plants.existingPlants);
    }

    /**
     * Guaranteed cleanup (like finally). A higher order runs first, so sales and plants are removed
     * before the shared Hooks delete the categories those plants belong to.
     */
    @After(value = "@plants", order = 20000)
    public void removeCreatedPlantsAndSales() {
        for (String id : newIds(PlantApi.getSales(plants.setupToken).jsonPath().getList("data.content"), plants.existingSales)) {
            PlantApi.deleteSale(plants.setupToken, id);
        }
        for (String id : newIds(PlantApi.getPlants(plants.setupToken, "size=100").jsonPath().getList("data.content"), plants.existingPlants)) {
            PlantApi.deletePlant(plants.setupToken, id);
        }
    }

    private void collectIds(List<Map<String, Object>> rows, Set<String> target) {
        for (Map<String, Object> row : rows) {
            target.add(String.valueOf(row.get("id")));
        }
    }

    private List<String> newIds(List<Map<String, Object>> rows, Set<String> existing) {
        List<String> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String id = String.valueOf(row.get("id"));
            if (!existing.contains(id)) {
                result.add(id);
            }
        }
        return result;
    }
}

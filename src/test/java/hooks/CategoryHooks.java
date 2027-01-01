package hooks;

import api.CategoryApi;
import api.PlantApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import support.TestContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Snapshot-and-diff cleanup for @categories-ui scenarios so categories/plants created
 * through the browser UI (or renamed during Edit tests) are always removed in @After.
 */
public class CategoryHooks {
    private final TestContext ctx;

    public CategoryHooks(TestContext ctx) {
        this.ctx = ctx;
    }

    @Before(value = "@categories-ui", order = 0)
    public void snapshotExistingData() {
        ctx.cleanupToken = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword())
                .jsonPath().getString("data.token");
        List<Map<String, Object>> plants = PlantApi.getPlants(ctx.cleanupToken, "size=100").jsonPath().getList("data.content");
        for (Map<String, Object> row : plants) {
            ctx.existingPlantIds.add(String.valueOf(row.get("id")));
        }
        List<Map<String, Object>> categories = CategoryApi.getCategories(ctx.cleanupToken, "size=100").jsonPath().getList("data.content");
        for (Map<String, Object> row : categories) {
            ctx.existingCategoryIds.add(String.valueOf(row.get("id")));
        }
    }

    @After(value = "@categories-ui", order = 18000)
    public void removeCreatedPlantsAndCategories() {
        if (ctx.cleanupToken == null) return;
        List<Map<String, Object>> plants = PlantApi.getPlants(ctx.cleanupToken, "size=100").jsonPath().getList("data.content");
        for (Map<String, Object> row : plants) {
            String id = String.valueOf(row.get("id"));
            if (!ctx.existingPlantIds.contains(id)) {
                PlantApi.deletePlant(ctx.cleanupToken, id);
            }
        }
        List<Map<String, Object>> categories = CategoryApi.getCategories(ctx.cleanupToken, "size=100").jsonPath().getList("data.content");
        List<String> subIds = new ArrayList<>();
        List<String> mainIds = new ArrayList<>();
        for (Map<String, Object> row : categories) {
            String id = String.valueOf(row.get("id"));
            if (!ctx.existingCategoryIds.contains(id)) {
                if (row.get("parentId") != null) {
                    subIds.add(id);
                } else {
                    mainIds.add(id);
                }
            }
        }
        for (String id : subIds) {
            CategoryApi.deleteCategory(ctx.cleanupToken, id);
        }
        for (String id : mainIds) {
            CategoryApi.deleteCategory(ctx.cleanupToken, id);
        }
    }
}

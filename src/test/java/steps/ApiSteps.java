package steps;

import api.CategoryApi;
import config.Config;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.TestContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class ApiSteps {
    private final TestContext ctx;

    public ApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @Given("an admin is authenticated")
    public void adminIsAuthenticated() {
        Response res = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        if (res.getStatusCode() != 200) {
            throw new IllegalStateException("Admin login failed with status " + res.getStatusCode());
        }
        ctx.token = res.jsonPath().getString("data.token");
    }

    @Given("a client is authenticated")
    public void clientIsAuthenticated() {
        Response res = CategoryApi.loginAsClient(Config.clientUsername(), Config.clientPassword());
        if (res.getStatusCode() != 200) {
            throw new IllegalStateException("Client login failed with status " + res.getStatusCode());
        }
        ctx.clientToken = res.jsonPath().getString("data.token");
    }

    @Given("no authentication token is provided")
    public void noAuthenticationToken() {
        ctx.token = null;
    }

    @And("a main category named {string} exists")
    public void mainCategoryExists(String name) {
        createSetupCategory(name, null);
    }

    @And("a sub-category named {string} exists under {string}")
    public void subCategoryExistsUnder(String name, String parentName) {
        String parentId = ctx.namedCategoryIds.get(parentName);
        if (parentId == null) {
            throw new IllegalStateException("Parent category not found in scenario context: " + parentName);
        }
        createSetupCategory(name, parentId);
    }

    private void createSetupCategory(String name, String parentId) {
        Response res = CategoryApi.createCategory(ctx.token, CategoryApi.categoryPayload(name, parentId));
        if (res.getStatusCode() != 201) {
            throw new IllegalStateException("Setup category creation failed for " + name + ": " + res.getStatusCode());
        }
        String id = res.jsonPath().getString("data.id");
        ctx.createdCategoryIds.push(id);
        ctx.namedCategoryIds.put(name, id);
    }

    @When("the admin requests the category list")
    public void requestCategoryList() {
        ctx.response = CategoryApi.getCategories(ctx.token, "");
    }

    @When("the client requests the category list")
    public void clientRequestsCategoryList() {
        ctx.response = CategoryApi.getCategories(ctx.clientToken, "");
    }

    @When("the admin requests the category list with query {string}")
    public void requestCategoryListWithQuery(String query) {
        ctx.response = CategoryApi.getCategories(ctx.token, query);
    }

    @When("the admin creates a category with body {string}")
    public void createCategoryWithBody(String body) {
        ctx.response = CategoryApi.createCategory(ctx.token, body);
        recordCreatedCategory(null);
    }

    @When("the admin creates a main category named {string}")
    public void createMainCategory(String name) {
        ctx.response = CategoryApi.createCategory(ctx.token, CategoryApi.categoryPayload(name, null));
        recordCreatedCategory(name.trim());
    }

    @When("the admin creates a sub-category named {string} under {string}")
    public void createSubCategoryUnder(String name, String parentRef) {
        String parentId = ctx.namedCategoryIds.getOrDefault(parentRef, parentRef);
        ctx.response = CategoryApi.createCategory(ctx.token, CategoryApi.categoryPayload(name, parentId));
        recordCreatedCategory(name.trim());
    }

    private void recordCreatedCategory(String nameKey) {
        if (ctx.response.getStatusCode() == 201) {
            String id = ctx.response.jsonPath().getString("data.id");
            if (id != null) {
                ctx.createdCategoryIds.push(id);
                if (nameKey != null && !nameKey.isEmpty()) {
                    ctx.namedCategoryIds.put(nameKey, id);
                }
            }
        }
    }

    @When("the admin requests category with id {string}")
    public void requestCategoryById(String id) {
        ctx.response = CategoryApi.getCategoryById(ctx.token, id);
    }

    @When("the admin updates category {string} with name {string} and parent {string}")
    public void updateCategory(String targetName, String newName, String parentRef) {
        String id = ctx.namedCategoryIds.getOrDefault(targetName, targetName);
        String parentId = ctx.namedCategoryIds.getOrDefault(parentRef, parentRef);
        ctx.response = CategoryApi.updateCategory(ctx.token, id, CategoryApi.categoryPayload(newName, parentId));
    }

    @When("the admin deletes category {string}")
    public void deleteCategory(String name) {
        String id = ctx.namedCategoryIds.getOrDefault(name, name);
        ctx.response = CategoryApi.deleteCategory(ctx.token, id);
        if (ctx.response.getStatusCode() == 200) {
            ctx.createdCategoryIds.remove(id);
        }
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expected) {
        assertEquals(expected, ctx.response.getStatusCode(), () -> "Response: " + ctx.response.asString());
    }

    @And("the response message is {string}")
    public void responseMessageIs(String expected) {
        assertEquals(expected, ctx.response.jsonPath().getString("message"), () -> "Response: " + ctx.response.asString());
    }

    @And("the error for field {string} is {string}")
    public void errorForFieldIs(String field, String expected) {
        assertEquals(expected, ctx.response.jsonPath().getString("errors." + field), () -> "Response: " + ctx.response.asString());
    }

    @And("the saved category name is {string}")
    public void savedCategoryNameIs(String expected) {
        assertEquals(expected, ctx.response.jsonPath().getString("data.name"), () -> "Response: " + ctx.response.asString());
    }

    @And("the saved category has no parent")
    public void savedCategoryHasNoParent() {
        assertNull(ctx.response.jsonPath().get("data.parentId"), () -> "Response: " + ctx.response.asString());
    }

    @And("the saved category parent matches {string}")
    public void savedCategoryParentMatches(String parentName) {
        assertEquals(ctx.namedCategoryIds.get(parentName), ctx.response.jsonPath().getString("data.parentId"),
                () -> "Response: " + ctx.response.asString());
    }

    @And("the saved category can be retrieved with name {string}")
    public void savedCategoryCanBeRetrievedWithName(String expectedName) {
        String id = ctx.response.jsonPath().getString("data.id");
        Response fetched = CategoryApi.getCategoryById(ctx.token, id);
        assertEquals(200, fetched.getStatusCode(), () -> "Follow-up GET failed: " + fetched.asString());
        assertEquals(expectedName, fetched.jsonPath().getString("data.name"), () -> "Response: " + fetched.asString());
    }

    @And("the category {string} no longer exists")
    public void categoryNoLongerExists(String name) {
        String id = ctx.namedCategoryIds.getOrDefault(name, name);
        Response fetched = CategoryApi.getCategoryById(ctx.token, id);
        assertEquals(404, fetched.getStatusCode(), () -> "Expected 404 after delete: " + fetched.asString());
        assertEquals("Category not found", fetched.jsonPath().getString("message"), () -> "Response: " + fetched.asString());
    }

    @And("the returned category names are {string} followed by {string}")
    public void returnedCategoryNamesAre(String first, String second) {
        List<String> names = ctx.response.jsonPath().getList("data.content.name", String.class);
        assertEquals(List.of(first, second), names, () -> "Response: " + ctx.response.asString());
    }
}

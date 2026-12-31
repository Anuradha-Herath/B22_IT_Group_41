package steps;

import api.CategoryApi;
import config.Config;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.TestContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ApiSteps {
    private final TestContext ctx;

    public ApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @Given("an admin is authenticated")
    public void adminIsAuthenticated() {
        Response res = CategoryApi.loginAsAdmin(Config.adminUsername(), Config.adminPassword());
        assertEquals(200, res.getStatusCode(), "Admin login failed");
        ctx.token = res.jsonPath().getString("data.token");
    }

    @When("the admin requests the category list")
    public void requestCategoryList() {
        ctx.response = CategoryApi.getCategories(ctx.token, "");
    }

    @When("the admin requests the category list with query {string}")
    public void requestCategoryListWithQuery(String query) {
        ctx.response = CategoryApi.getCategories(ctx.token, query);
    }

    @When("the admin creates a category with body {string}")
    public void createCategoryWithBody(String body) {
        ctx.response = CategoryApi.createCategory(ctx.token, body);
        if (ctx.response.getStatusCode() == 201) {
            String id = ctx.response.jsonPath().getString("data.id");
            if (id != null) {
                ctx.createdCategoryIds.push(id);
            }
        }
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expected) {
        assertEquals(expected, ctx.response.getStatusCode());
    }

    @And("the response message is {string}")
    public void responseMessageIs(String expected) {
        assertEquals(expected, ctx.response.jsonPath().getString("message"));
    }

    @And("the error for field {string} is {string}")
    public void errorForFieldIs(String field, String expected) {
        assertEquals(expected, ctx.response.jsonPath().getString("errors." + field));
    }
}

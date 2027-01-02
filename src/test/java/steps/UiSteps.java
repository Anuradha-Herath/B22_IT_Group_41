package steps;

import config.Config;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.CategoryPage;
import pages.ConfirmModal;
import pages.LoginPage;
import support.TestContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class UiSteps {
    private final TestContext ctx;

    public UiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @Given("the app is running")
    public void appIsRunning() {
        // Precondition marker for unauthenticated UI scenarios.
    }

    @Given("the admin is logged in to the Admin App")
    public void adminIsLoggedIn() {
        new LoginPage(ctx.driver).loginAs(Config.adminUsername(), Config.adminPassword());
    }

    @When("the visitor opens the Admin Categories page")
    public void visitorOpensAdminCategoriesPage() {
        new CategoryPage(ctx.driver).open();
    }

    @Then("the page address is {string}")
    public void pageAddressIs(String path) {
        String expected = Config.baseUrl() + path;
        CategoryPage page = new CategoryPage(ctx.driver);
        assertEquals(expected, page.settle(page::getCurrentUrl, expected::equals));
    }

    @Then("the alert message {string} is displayed")
    public void alertMessageIsDisplayed(String expected) {
        assertEquals(expected, new CategoryPage(ctx.driver).getAlertMessage());
    }

    @And("the admin confirms the deletion")
    public void theAdminConfirmsTheDeletion() {
        new ConfirmModal(ctx.driver).confirmDeletion();
    }
}

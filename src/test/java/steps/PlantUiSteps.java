package steps;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.PlantPage;
import support.PlantContext;
import support.TestContext;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plant Management UI steps. Selenium work lives in PlantPage; this class only calls the page and asserts with JUnit 5.
 * Login ("the admin is logged in to the Admin App") and "the app is running" come from the shared UiSteps class.
 */
public class PlantUiSteps {

    private final TestContext ctx;
    private final PlantContext plants;

    public PlantUiSteps(TestContext ctx, PlantContext plants) {
        this.ctx = ctx;
        this.plants = plants;
    }

    private PlantPage page() {
        return new PlantPage(ctx.driver);
    }

    // ------------------------------------------------------------------ When / And: navigation and actions

    @When("the {word} opens the Plants page")
    public void theUserOpensThePlantsPage(String role) {
        page().open("/admin/plants");
    }

    @And("the admin opens the Add Plant page")
    public void theAdminOpensTheAddPlantPage() {
        page().open("/admin/plants/add");
    }

    @When("the admin opens the Edit Plant page for the plant id {string}")
    public void theAdminOpensTheEditPlantPage(String plantId) {
        page().open("/admin/plants/edit/" + plantId);
    }

    @When("the admin searches the plants for {string}")
    public void theAdminSearchesThePlantsFor(String text) {
        page().searchFor(text);
    }

    @When("the admin searches the plants for {string} by pressing Enter")
    public void theAdminSearchesByPressingEnter(String text) {
        page().searchByPressingEnter(text);
    }

    @When("the admin filters the plants by the category {string}")
    public void theAdminFiltersThePlantsByTheCategory(String option) {
        page().filterByCategory(option);
    }

    @And("the admin opens the next page of plants")
    public void theAdminOpensTheNextPageOfPlants() {
        page().openNextPage();
    }

    @When("the admin chooses to add a plant")
    public void theAdminChoosesToAddAPlant() {
        page().clickAddPlant();
    }

    @When("the admin chooses to delete the plant {string}")
    public void theAdminChoosesToDeleteThePlant(String plantName) {
        page().clickDeleteOn(plantName);
    }

    @And("the admin confirms the deletion")
    public void theAdminConfirmsTheDeletion() {
        page().confirmDeletion();
    }

    @When("the admin chooses to edit the plant {string}")
    public void theAdminChoosesToEditThePlant(String plantName) {
        page().clickEditOn(plantName);
    }

    @When("the admin submits the plant form with name {string}, category {string}, price {string} and quantity {string}")
    public void theAdminSubmitsThePlantForm(String name, String category, String price, String quantity) {
        page().enterPlantDetails(name, category, price, quantity);
        page().save();
    }

    @When("the admin submits the empty plant form")
    public void theAdminSubmitsTheEmptyPlantForm() {
        page().save();
    }

    @And("the admin saves the plant with the new price {string}")
    public void theAdminSavesThePlantWithTheNewPrice(String price) {
        page().changePrice(price);
        page().save();
    }

    // ------------------------------------------------------------------ Then / And: page checks

    @Then("the Edit Plant page of the plant {string} is shown")
    public void theEditPlantPageIsShown(String plantName) {
        String expected = "/admin/plants/edit/" + plants.resolve("[plant " + plantName + "]");
        assertEquals(expected, page().settle(page()::currentPath, expected::equals));
    }

    @And("the browser tab title is {string}")
    public void theBrowserTabTitleIs(String expected) {
        assertEquals(expected, page().settle(page()::title, expected::equals));
    }

    @And("the page shows the text {string}")
    public void thePageShowsTheText(String text) {
        String shown = page().settle(page()::pageText, t -> t.contains(text));
        assertTrue(shown.contains(text), "Expected the page to show \"" + text + "\" but it shows: " + shown);
    }

    @And("the page heading is {string}")
    public void thePageHeadingIs(String expected) {
        assertEquals(expected, page().settle(page()::headingText, expected::equals));
    }

    @And("the breadcrumb link {string} is shown")
    public void theBreadcrumbLinkIsShown(String expected) {
        assertEquals(List.of(expected), page().settle(page()::breadcrumbs, List.of(expected)::equals));
    }

    @And("the plant form shows these errors:")
    public void thePlantFormShowsTheseErrors(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String field = row.get("field");
            String message = row.get("message");
            assertEquals(message, page().settle(() -> page().fieldError(field), message::equals), "Error below " + field);
            assertTrue(page().fieldErrorIsRed(field), "The error below " + field + " is not red");
        }
    }

    @And("these fields contain:")
    public void theseFieldsContain(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String field = row.get("field");
            String value = row.get("value");
            assertEquals(value, page().settle(() -> page().fieldValue(field), value::equals), "Value of " + field);
        }
    }

    @And("the category dropdown shows the selected option {string}")
    public void theCategoryDropdownShowsTheSelectedOption(String expected) {
        assertEquals(expected, page().settle(page()::selectedCategory, expected::equals));
    }

    @And("the category dropdown starts with the option {string}")
    public void theCategoryDropdownStartsWithTheOption(String expected) {
        assertEquals(expected, page().settle(page()::firstCategoryOption, expected::equals));
    }

    @And("the category dropdown groups include {string} in that order")
    public void theCategoryDropdownGroupsInclude(String groups) {
        // the app's own seeded categories may also be listed, so only the expected groups are compared, in their order
        List<String> expected = split(groups);
        List<String> actual = page().settle(() -> ownGroups(expected), expected::equals);
        assertEquals(expected, actual, "Groups in the category dropdown");
    }

    @And("the plant form lists the mandatory fields {string}")
    public void thePlantFormListsTheMandatoryFields(String fields) {
        List<String> expected = split(fields);
        List<String> labels = page().settle(page()::formLabelTexts, l -> l.size() == expected.size());
        assertEquals(expected, labels.stream().map(l -> l.replace("*", "").trim()).toList());
        assertTrue(labels.stream().allMatch(l -> l.contains("*")), "Not every field is marked with *: " + labels);
    }

    @And("the plant form is not displayed")
    public void thePlantFormIsNotDisplayed() {
        assertFalse(page().settle(page()::plantFormDisplayed, displayed -> !displayed), "The plant form should not be displayed");
    }

    @And("the plant table is not displayed")
    public void thePlantTableIsNotDisplayed() {
        assertFalse(page().plantTableDisplayed(), "The plant table should not be on this page");
    }

    @And("the button {string} is displayed")
    public void theButtonIsDisplayed(String text) {
        assertTrue(page().settle(() -> page().buttonDisplayed(text), shown -> shown), "Button " + text + " is not displayed");
    }

    @And("the plant table has the columns {string}")
    public void thePlantTableHasTheColumns(String columns) {
        List<String> expected = split(columns);
        assertEquals(expected, page().settle(page()::tableColumns, expected::equals));
    }

    @And("the plant list shows exactly the plants {string}")
    public void thePlantListShowsExactlyThePlants(String names) {
        List<String> expected = split(names);
        assertEquals(expected, page().settle(page()::listedPlantNames, expected::equals));
    }

    @And("the plant list shows the plants {string}")
    public void thePlantListShowsThePlants(String names) {
        List<String> expected = split(names);
        List<String> actual = page().settle(page()::listedPlantNames, list -> list.containsAll(expected));
        assertTrue(actual.containsAll(expected), "Expected " + expected + " in " + actual);
    }

    @And("the plant list does not show the plants {string}")
    public void thePlantListDoesNotShowThePlants(String names) {
        List<String> unexpected = split(names);
        List<String> actual = page().settle(page()::listedPlantNames, list -> unexpected.stream().noneMatch(list::contains));
        assertTrue(unexpected.stream().noneMatch(actual::contains), unexpected + " must not be in " + actual);
    }

    @And("the plant list shows no rows")
    public void thePlantListShowsNoRows() {
        assertTrue(page().settle(page()::listedPlantNames, List::isEmpty).isEmpty(), "The plant list should have no rows");
    }

    @And("the plant list rows are:")
    public void thePlantListRowsAre(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String plant = row.get("name");
            String expected = row.get("category") + " | " + row.get("main category") + " | " + row.get("price") + " | "
                    + row.get("quantity") + " | Low badge " + row.get("low badge");
            String actual = page().settle(() -> describeRow(plant), expected::equals);
            assertEquals(expected, actual, "Row of the plant " + plant);
        }
    }

    @And("the delete dialog asks about the plant {string}")
    public void theDeleteDialogAsksAboutThePlant(String plantName) {
        String question = "Are you sure you want to delete the plant \"" + plantName + "\"?";
        String text = page().settle(page()::dialogText, t -> t.contains(question));
        assertTrue(text.contains(question), "Dialog text was: " + text);
    }

    // ------------------------------------------------------------------ helpers (not step definitions)

    private String describeRow(String plant) {
        PlantPage p = page();
        return p.rowSubCategory(plant) + " | " + p.rowMainCategory(plant) + " | " + p.rowPrice(plant) + " | "
                + p.rowQuantity(plant) + " | Low badge " + (p.rowHasLowBadge(plant) ? "shown" : "hidden");
    }

    private List<String> ownGroups(List<String> expected) {
        return page().categoryGroupLabels().stream().filter(expected::contains).toList();
    }

    private List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}

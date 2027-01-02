package steps;

import api.CategoryApi;
import api.PlantApi;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import pages.CategoryPage;
import support.Payloads;
import support.TestContext;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CategoryUiSteps {
    private final TestContext ctx;

    public CategoryUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private CategoryPage page() {
        return new CategoryPage(ctx.driver);
    }

    // ------------------------------------------------------------------ Given / And: setup

    @And("{int} plants exist under category {string}")
    public void plantsExistUnderCategory(int count, String categoryName) {
        String categoryId = ctx.namedCategoryIds.get(categoryName);
        if (categoryId == null) {
            throw new IllegalStateException("Category not found in scenario context: " + categoryName);
        }
        for (int i = 1; i <= count; i++) {
            String body = Payloads.load("plant_create.json", Map.of(
                    "name", "M1 Plant " + i,
                    "categoryId", categoryId,
                    "price", "10.00",
                    "quantity", "5"));
            Response res = PlantApi.createPlant(ctx.token, body);
            if (res.getStatusCode() != 201) {
                throw new IllegalStateException("Failed to create setup plant: " + res.getStatusCode());
            }
        }
    }

    @And("enough categories exist so the last page has 1 unused category named {string}")
    public void enoughCategoriesExistForLastPage(String lastName) {
        Response res = CategoryApi.getCategories(ctx.token, "size=1");
        int current = res.jsonPath().getInt("data.totalElements");
        int target = Math.max(11, ((current / 10) + 1) * 10 + 1);
        int needed = target - current;
        for (int i = 1; i < needed; i++) {
            String filler = "M1Pg" + i;
            Response created = CategoryApi.createCategory(ctx.token, CategoryApi.categoryPayload(filler, null));
            if (created.getStatusCode() != 201) {
                throw new IllegalStateException("Failed to create filler category " + filler + ": " + created.getStatusCode());
            }
            ctx.createdCategoryIds.push(created.jsonPath().getString("data.id"));
        }
        Response last = CategoryApi.createCategory(ctx.token, CategoryApi.categoryPayload(lastName, null));
        if (last.getStatusCode() != 201) {
            throw new IllegalStateException("Failed to create last category " + lastName + ": " + last.getStatusCode());
        }
        String lastId = last.jsonPath().getString("data.id");
        ctx.createdCategoryIds.push(lastId);
        ctx.namedCategoryIds.put(lastName, lastId);
        ctx.namedCategoryIds.put("TOTAL_COUNT", String.valueOf(target));
    }

    // ------------------------------------------------------------------ When / And: navigation & actions

    @When("the admin opens the Categories page")
    public void adminOpensCategoriesPage() {
        page().open();
    }

    @And("the admin opens the Add Category page")
    public void adminOpensAddCategoryPage() {
        page().openPath("/admin/categories/add");
    }

    @When("the admin opens the Edit Category page for {string}")
    public void adminOpensEditCategoryPageFor(String ref) {
        String id = ctx.namedCategoryIds.getOrDefault(ref, ref);
        page().openPath("/admin/categories/edit/" + id);
    }

    @When("the admin searches categories for {string}")
    public void adminSearchesCategoriesFor(String text) {
        page().searchFor(text);
    }

    @When("the admin filters categories by parent {string}")
    public void adminFiltersCategoriesByParent(String parent) {
        page().filterByParent(parent);
    }

    @When("the admin sorts categories by {string}")
    public void adminSortsCategoriesBy(String column) {
        page().sortByColumn(column);
    }

    @And("the admin resets the category filters")
    public void adminResetsCategoryFilters() {
        page().clickReset();
    }

    @And("the admin reloads the page")
    public void adminReloadsPage() {
        page().reload();
    }

    @And("the admin opens the last category page")
    public void adminOpensLastCategoryPage() {
        page().openLastPage();
    }

    @When("the admin opens Add Category from the list and submits name {string} with parent {string}")
    public void adminOpensAddCategoryAndSubmits(String name, String parent) {
        page().clickAddCategory();
        page().enterCategoryName(name);
        page().selectParent(parent);
        page().save();
    }

    @When("the admin submits the category form with name {string} and parent {string}")
    public void adminSubmitsCategoryForm(String name, String parent) {
        page().enterCategoryName(name);
        page().selectParent(parent);
        page().save();
    }

    @When("the admin changes the category name to {string} and cancels the edit")
    public void adminChangesNameAndClicksCancel(String name) {
        page().enterCategoryName(name);
        page().cancel();
    }

    @When("the admin chooses to delete the category {string}")
    public void adminChoosesToDeleteCategory(String name) {
        page().clickDeleteOn(name);
    }

    @And("the admin cancels the deletion")
    public void adminCancelsDeletion() {
        page().cancelDeletion();
    }

    @And("the admin dismisses the alert banner")
    public void adminDismissesAlertBanner() {
        page().dismissAlert();
    }

    // ------------------------------------------------------------------ Then / And: assertions

    @Then("the category table has columns {string} with at most 10 rows sorted by ID ascending")
    public void categoryTableColumnsAndSort(String cols) {
        List<String> expected = Arrays.stream(cols.split(",")).map(String::trim).toList();
        assertEquals(expected, page().settle(page()::tableColumns, expected::equals));
        List<Integer> ids = page().settle(page()::listedCategoryIds, l -> !l.isEmpty());
        assertTrue(ids.size() <= 10, "Expected at most 10 rows, got " + ids.size());
        List<Integer> sorted = ids.stream().sorted(Comparator.naturalOrder()).toList();
        assertEquals(sorted, ids, "Categories should be sorted by ID ascending");
    }

    @And("main category {string} shows {string} in the Parent column with Edit and Delete actions")
    public void mainCategoryRowDetails(String name, String expectedParent) {
        assertEquals(expectedParent, page().settle(() -> page().parentOfRow(name), expectedParent::equals));
        assertTrue(page().rowHasEditAndDelete(name), "Row for " + name + " should have Edit and Delete actions");
    }

    @Then("the category list includes {string}")
    public void categoryListIncludes(String name) {
        List<String> names = page().settle(page()::listedCategoryNames, l -> l.contains(name));
        assertTrue(names.contains(name), "Expected " + name + " in " + names);
    }

    @And("the category list does not include {string}")
    public void categoryListDoesNotInclude(String name) {
        List<String> names = page().settle(page()::listedCategoryNames, l -> !l.contains(name));
        assertFalse(names.contains(name), name + " should not be in " + names);
    }

    @Then("main categories appear first in the category list")
    public void mainCategoriesAppearFirst() {
        List<String> parents = page().settle(page()::listedCategoryParents, l -> !l.isEmpty() && "—".equals(l.get(0)));
        assertEquals("—", parents.get(0), "Main categories should appear first when sorted ascending");
    }

    @And("main categories appear last in the category list")
    public void mainCategoriesAppearLast() {
        List<String> parents = page().settle(page()::listedCategoryParents, l -> !l.isEmpty() && !"—".equals(l.get(0)));
        assertFalse("—".equals(parents.get(0)), "Main categories should not appear first when sorted descending");
    }

    @Then("the category name field shows red error {string}")
    public void categoryNameFieldShowsRedError(String expected) {
        assertEquals(expected, page().settle(page()::nameFieldError, expected::equals));
        assertTrue(page().nameFieldErrorIsRed(), "Category name error should be red");
    }

    @Then("the parent category dropdown includes {string} and excludes {string} and {string}")
    public void parentDropdownIncludesAndExcludes(String included, String excluded1, String excluded2) {
        List<String> options = page().settle(page()::parentDropdownOptions, o -> o.contains(included));
        assertTrue(options.contains(included), "Expected " + included + " in " + options);
        assertFalse(options.contains(excluded1), excluded1 + " should be excluded from " + options);
        assertFalse(options.contains(excluded2), excluded2 + " should be excluded from " + options);
    }

    @And("the parent category dropdown starts with {string}")
    public void parentDropdownStartsWith(String expected) {
        assertEquals(expected, page().settle(page()::firstParentOption, expected::equals));
    }

    @And("the category form is not displayed")
    public void categoryFormNotDisplayed() {
        assertFalse(page().settle(page()::categoryFormDisplayed, shown -> !shown), "Category form should not be displayed");
    }

    @And("the category delete dialog asks about {string}")
    public void categoryDeleteDialogAsksAbout(String name) {
        String expected = "Are you sure you want to delete the category \"" + name + "\"?";
        String actual = page().settle(page()::dialogText, t -> t.contains(expected));
        assertTrue(actual.contains(expected), "Dialog text was: " + actual);
    }

    @And("the delete dialog is closed")
    public void deleteDialogClosed() {
        assertFalse(page().settle(page()::dialogVisible, v -> !v), "Delete dialog should be closed");
    }

    @And("the alert banner is dismissed")
    public void alertBannerDismissed() {
        assertFalse(page().settle(page()::alertVisible, v -> !v), "Alert banner should be dismissed");
    }

    @Then("the top bar brand is {string}")
    public void topBarBrandIs(String expected) {
        assertEquals(expected, page().settle(page()::topbarBrandText, expected::equals));
    }

    @And("the active navigation item is {string}")
    public void activeNavItemIs(String expected) {
        assertEquals(expected, page().settle(page()::activeNavText, expected::equals));
    }

    @And("the category search input is empty")
    public void categorySearchInputIsEmpty() {
        assertEquals("", page().settle(page()::searchInputValue, String::isEmpty), "Search input should be cleared on Reset");
    }

    @And("the parent category filter shows {string}")
    public void parentCategoryFilterShows(String expected) {
        assertEquals(expected, page().settle(page()::selectedParentOption, expected::equals));
    }

    @Then("the parent category filter aligns with the search input and shows a single arrow")
    public void parentFilterAlignsWithSearchInput() {
        int searchH = page().settle(page()::searchInputHeight, h -> h > 0);
        int selectH = page().settle(page()::parentFilterHeight, h -> h > 0);
        assertTrue(Math.abs(selectH - searchH) <= 2,
                "Parent filter height (" + selectH + "px) should match search input height (" + searchH + "px)");
        assertFalse(page().selectedParentOption().contains("▼"),
                "Parent filter should not render an extra arrow glyph");
    }

    @And("the list summary is empty")
    public void listSummaryIsEmpty() {
        assertEquals("", page().settle(page()::summaryText, String::isEmpty));
    }

    @Then("the list summary matches the first page of total categories")
    public void listSummaryMatchesFirstPage() {
        String total = ctx.namedCategoryIds.get("TOTAL_COUNT");
        String expected = "Showing 1–10 of " + total + " categories";
        assertEquals(expected, page().settle(page()::summaryText, expected::equals));
    }

    @And("the URL contains {string}")
    public void urlContains(String fragment) {
        String url = page().settle(page()::getCurrentUrl, u -> u.contains(fragment));
        assertTrue(url.contains(fragment), "Expected URL to contain " + fragment + " but was " + url);
    }

    @And("the list summary shows the single item on the last page")
    public void listSummaryShowsSingleItemOnLastPage() {
        String total = ctx.namedCategoryIds.get("TOTAL_COUNT");
        String expected = "Showing " + total + " of " + total + " categories";
        assertEquals(expected, page().settle(page()::summaryText, expected::equals));
    }

    @And("the page returns to the previous category page")
    public void pageReturnsToPreviousCategoryPage() {
        int total = Integer.parseInt(ctx.namedCategoryIds.get("TOTAL_COUNT"));
        int prevPage = (total - 1) / 10;
        String expected = "Showing " + ((prevPage - 1) * 10 + 1) + "–" + (total - 1) + " of " + (total - 1) + " categories";
        assertEquals(expected, page().settle(page()::summaryText, expected::equals));
    }

    @And("the category name input contains {string}")
    public void categoryNameInputContains(String expected) {
        assertEquals(expected, page().settle(page()::nameInputValue, expected::equals));
    }
}

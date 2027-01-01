package steps;

import config.Config;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.ClientPage;
import support.ClientUiContext;
import support.TestContext;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Client Public UI steps; Selenium actions/readers live in ClientPage and assertions use JUnit 5 here. */
public class ClientUiSteps {
    private static final String NOT_FOUND_HELPER = "The plant may have been removed or the link is incorrect.";

    private final TestContext ctx;

    public ClientUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private ClientPage page() {
        return new ClientPage(ctx.driver);
    }

    @Given("the Client application is available")
    public void theClientApplicationIsAvailable() {
        // The scenario's first navigation is the availability check.
    }

    @Given("a Guest opens the Client Plant Catalog")
    public void aGuestOpensTheClientPlantCatalog() {
        page().open("/client/plants");
        page().settle(page()::currentPath, "/client/plants"::equals);
    }

    @Given("a Guest opens the Client Registration page")
    public void aGuestOpensTheClientRegistrationPage() {
        page().open("/client/register");
        page().settle(page()::registrationFormDisplayed, displayed -> displayed);
    }

    @Given("the configured Client credentials are available")
    public void theConfiguredClientCredentialsAreAvailable() {
        assertFalse(Config.clientUsername().isBlank() || Config.clientPassword().isBlank(),
                "Client credentials are missing from config.properties");
    }

    @When("the Guest views the Client header")
    public void theGuestViewsTheClientHeader() {
        page().settle(page()::title, title -> !title.isEmpty());
    }

    @When("the Guest views the Client registration form")
    public void theGuestViewsTheClientRegistrationForm() {
        page().settle(page()::registrationFormDisplayed, displayed -> displayed);
    }

    @When("a Guest opens the Client root URL")
    public void aGuestOpensTheClientRootUrl() {
        page().openRootAndWaitForCatalog();
    }

    @When("the Guest submits an empty Client registration form")
    public void theGuestSubmitsAnEmptyClientRegistrationForm() {
        page().submitRegistration();
    }

    @When("the Guest submits a Client registration form with {string} set to {string}")
    public void theGuestSubmitsAClientRegistrationFormWithFieldSetTo(String field, String value) {
        Map<String, String> values = validRegistrationValues();
        values.put(field, value);
        if (field.equals("Password")) {
            values.put("Confirm Password", value);
        }
        page().submitRegistration(values);
    }

    @When("the Guest submits a Client registration form with an invalid email")
    public void theGuestSubmitsAClientRegistrationFormWithAnInvalidEmail() {
        submitRegistrationValue("Email", "not-an-email");
    }

    @When("the Guest submits a Client registration form with a 101-character email")
    public void theGuestSubmitsAClientRegistrationFormWithA101CharacterEmail() {
        submitRegistrationValue("Email", "a".repeat(89) + "@example.com");
    }

    @When("the Guest submits a Client registration form with a 21-character username")
    public void theGuestSubmitsAClientRegistrationFormWithA21CharacterUsername() {
        submitRegistrationValue("Username", "u".repeat(21));
    }

    @When("the Guest submits a Client registration form with a 21-character password")
    public void theGuestSubmitsAClientRegistrationFormWithA21CharacterPassword() {
        submitRegistrationValue("Password", "StrongPassword123456A");
    }

    @When("the Guest submits a Client registration with password {string} and confirmation {string}")
    public void theGuestSubmitsAClientRegistrationWithPasswordAndConfirmation(String password, String confirmation) {
        Map<String, String> values = validRegistrationValues();
        values.put("Password", password);
        values.put("Confirm Password", confirmation);
        page().submitRegistration(values);
    }

    @When("the Guest submits the approved M5-UI-004 workbook registration sample")
    public void theGuestSubmitsTheApprovedM5Ui004WorkbookRegistrationSample() {
        submitApprovedWorkbookSample(true);
    }

    @When("the Guest submits the approved M5-UI-012 workbook registration sample")
    public void theGuestSubmitsTheApprovedM5Ui012WorkbookRegistrationSample() {
        submitApprovedWorkbookSample(false);
    }

    private void submitApprovedWorkbookSample(boolean recordForDuplicateCheck) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 7);
        String username = "m5qa_v22_ui_" + suffix;
        String email = "m5qa_v22_ui+" + suffix + "@example.com";
        Map<String, String> values = new LinkedHashMap<>();
        values.put("Full Name", "  M5 UI Tester  ");
        values.put("Email", "  " + email + "  ");
        values.put("Username", "  " + username + "  ");
        values.put("Password", "StrongPass1");
        values.put("Confirm Password", "StrongPass1");
        page().submitRegistration(values);
        String path = page().settle(page()::currentPath, "/client/login"::equals);
        if (recordForDuplicateCheck && path.equals("/client/login")) {
            ClientUiContext.recordRegistrationFromUi004(username, email);
        }
    }

    @When("the Guest submits a duplicate username from M5-UI-004 in uppercase")
    public void theGuestSubmitsADuplicateUsernameFromUi004InUppercase() {
        ClientUiContext.RegistrationAccount account = requiredUi004Account();
        Map<String, String> values = validRegistrationValues();
        values.put("Username", account.username().toUpperCase());
        page().submitRegistration(values);
    }

    @When("the Guest submits a duplicate email from M5-UI-004 in uppercase")
    public void theGuestSubmitsADuplicateEmailFromUi004InUppercase() {
        ClientUiContext.RegistrationAccount account = requiredUi004Account();
        Map<String, String> values = validRegistrationValues();
        values.put("Email", account.email().toUpperCase());
        page().submitRegistration(values);
    }

    @When("an active configured Client opens the Client Registration page")
    public void anActiveConfiguredClientOpensTheClientRegistrationPage() {
        page().open("/client/login");
        page().loginAs(Config.clientUsername(), Config.clientPassword());
        page().open("/client/register");
        page().settle(page()::currentPath, "/client/plants"::equals);
    }

    @When("a Guest searches the Client catalog for {string} using Search")
    public void aGuestSearchesTheClientCatalogUsingSearch(String text) {
        page().searchCatalog(text);
    }

    @When("a Guest searches the Client catalog for {string} by pressing Enter")
    public void aGuestSearchesTheClientCatalogByPressingEnter(String text) {
        page().searchCatalogByEnter(text);
    }

    @When("a Guest filters the Client catalog by category {string}")
    public void aGuestFiltersTheClientCatalogByCategory(String category) {
        page().filterCatalogByCategory(category);
    }

    @When("a Guest sorts the Client catalog by {string}")
    public void aGuestSortsTheClientCatalogBy(String sort) {
        page().sortCatalog(sort);
    }

    @When("a Guest opens the next page of the Client catalog")
    public void aGuestOpensTheNextPageOfTheClientCatalog() {
        page().clickNextCatalogPage();
    }

    @When("a Guest resets the Client catalog filters")
    public void aGuestResetsTheClientCatalogFilters() {
        page().resetCatalogFilters();
    }

    @When("a Guest opens plant {string} from the Client catalog")
    public void aGuestOpensPlantFromTheClientCatalog(String plant) {
        page().openPlantFromCatalog(plant);
    }

    @When("a Guest opens Client plant details for ID {string}")
    public void aGuestOpensClientPlantDetailsForId(String id) {
        page().openPlant(id);
    }

    @Then("the Guest is redirected to Client Plant Catalog")
    public void theGuestIsRedirectedToClientPlantCatalog() {
        assertEquals("/client/plants", page().settle(page()::currentPath, "/client/plants"::equals));
    }

    @Then("the Client page address is {string}")
    public void theClientPageAddressIs(String path) {
        assertEquals(path, page().settle(page()::currentPath, path::equals));
    }

    @Then("the Client page title is {string}")
    public void theClientPageTitleIs(String expected) {
        assertEquals(expected, page().settle(page()::title, expected::equals));
    }

    @Then("the Client catalog heading is {string}")
    public void theClientCatalogHeadingIs(String expected) {
        assertEquals(expected, page().settle(page()::heading, expected::equals));
    }

    @Then("the Client header shows the Guest navigation")
    public void theClientHeaderShowsTheGuestNavigation() {
        assertTrue(page().navigationItemDisplayed("Plants"));
        assertTrue(page().navigationItemDisplayed("Login"));
        assertTrue(page().navigationItemDisplayed("Register"));
        assertFalse(page().navigationItemDisplayed("My Purchases"));
        assertFalse(page().navigationItemDisplayed("Logout"));
    }

    @Then("the Registration form shows the mandatory labels {string}")
    public void theRegistrationFormShowsTheMandatoryLabels(String labels) {
        assertTrue(page().registrationFormDisplayed(), "The Registration form is not displayed");
        assertEquals(split(labels), page().registrationLabelTexts());
    }

    @And("the Client registration password fields are masked")
    public void theClientRegistrationPasswordFieldsAreMasked() {
        assertEquals("password", page().registrationInputType("Password"));
        assertEquals("password", page().registrationInputType("Confirm Password"));
    }

    @Then("the Registration form is not displayed")
    public void theRegistrationFormIsNotDisplayed() {
        assertFalse(page().registrationFormDisplayed(), "The Registration form should not be displayed");
    }

    @And("the Client page alert is {string}")
    public void theClientPageAlertIs(String expected) {
        assertEquals(expected, page().settle(page()::pageAlert, expected::equals));
    }

    @And("the Guest is not logged in to the Client App")
    public void theGuestIsNotLoggedInToTheClientApp() {
        assertTrue(page().navigationItemDisplayed("Login"));
        assertTrue(page().navigationItemDisplayed("Register"));
        assertFalse(page().navigationItemDisplayed("My Purchases"));
        assertFalse(page().navigationItemDisplayed("Logout"));
    }

    @Then("the Client registration field errors are:")
    public void theClientRegistrationFieldErrorsAre(DataTable table) {
        for (Map<String, String> row : table.asMaps(String.class, String.class)) {
            assertRegistrationError(row.get("field"), row.get("message"));
        }
    }

    @And("the Client registration field {string} has red error {string}")
    public void theClientRegistrationFieldHasRedError(String field, String expected) {
        assertRegistrationError(field, expected);
    }

    @And("the Client catalog summary is {string}")
    public void theClientCatalogSummaryIs(String expected) {
        assertEquals(expected, page().settle(page()::summary, expected::equals));
    }

    @And("the Client catalog shows {int} cards")
    public void theClientCatalogShowsCards(int count) {
        int actual = page().settle(page()::catalogCardCount, found -> found == count);
        assertEquals(count, actual);
    }

    @And("the first Client catalog plant is {string}")
    public void theFirstClientCatalogPlantIs(String expected) {
        String actual = page().settle(() -> firstCatalogPlant(), expected::equals);
        assertEquals(expected, actual);
    }

    @And("the Client catalog card {string} shows its icon, link, category path, price and stock badge")
    public void theClientCatalogCardShowsItsDetails(String plant) {
        ClientPage.PlantCard card = page().settle(() -> page().catalogCard(plant), actual -> actual.iconDisplayed());
        assertAll("Catalog card " + plant,
                () -> assertTrue(card.iconDisplayed(), "Plant icon is missing"),
                () -> assertTrue(card.href().startsWith("/client/plants/"), "Plant name is not linked to details: " + card.href()),
                () -> assertEquals("M5Main > M5LeafA", card.category()),
                () -> assertEquals("13.00", card.price()),
                () -> assertEquals("In Stock", card.stockLabel()),
                () -> assertTrue(card.badgeClasses().contains("text-bg-success")));
    }

    @And("the Client catalog supports the next page")
    public void theClientCatalogSupportsTheNextPage() {
        assertTrue(page().nextPageDisplayedAndEnabled(), "Next page navigation should be enabled");
    }

    @And("the Client catalog shows page {int} and plant {string}")
    public void theClientCatalogShowsPageAndPlant(int expectedPage, String plant) {
        assertEquals(expectedPage, page().settle(page()::currentPageNumber, actual -> actual == expectedPage));
        assertEquals(List.of(plant), page().settle(page()::catalogPlantNames, names -> names.equals(List.of(plant))));
    }

    @And("the selected Client category is {string}")
    public void theSelectedClientCategoryIs(String expected) {
        assertEquals(expected, page().settle(page()::selectedCategory, expected::equals));
    }

    @And("the Guest sorts the Client catalog by {string} and the first plant is {string}")
    public void theGuestSortsClientCatalogAndChecksFirstPlant(String sort, String expectedFirst) {
        page().sortCatalog(sort);
        assertEquals(expectedFirst, page().settle(this::firstCatalogPlant, expectedFirst::equals));
        assertEquals(sort, page().selectedSort());
    }

    @And("reloading the Client catalog restores search {string}, category {string}, sort {string} and page {int}")
    public void reloadingTheClientCatalogRestoresState(String search, String category, String sort, int expectedPage) {
        String oldCategoryId = page().selectedCategoryId();
        page().refresh();
        assertAll("Catalog state after refresh",
                () -> assertEquals(search, page().searchValue()),
                () -> assertEquals(category, page().selectedCategory()),
                () -> assertEquals(sort, page().selectedSort()),
                () -> assertEquals(expectedPage, page().currentPageNumber()),
                () -> assertEquals(search, page().queryParameter("search")),
                () -> assertEquals(oldCategoryId, page().queryParameter("categoryId")),
                () -> assertEquals("2", page().queryParameter("page")),
                () -> assertEquals("price", page().queryParameter("sortBy")),
                () -> assertEquals("desc", page().queryParameter("sortDir")));
    }

    @And("opening {string} and using browser Back restores the current Client catalog state")
    public void openingPlantAndUsingBrowserBackRestoresClientCatalogState(String plant) {
        String catalogUrl = page().currentUrl();
        String category = page().selectedCategory();
        String sort = page().selectedSort();
        int number = page().currentPageNumber();
        page().openPlantFromCatalog(plant);
        page().browserBackToCatalog();
        assertAll("Catalog state after returning from Plant Details",
                () -> assertEquals(catalogUrl, page().currentUrl()),
                () -> assertEquals(category, page().selectedCategory()),
                () -> assertEquals(sort, page().selectedSort()),
                () -> assertEquals(number, page().currentPageNumber()));
    }

    @And("the Client catalog filters are reset to defaults")
    public void theClientCatalogFiltersAreResetToDefaults() {
        assertAll("Reset Client catalog filters",
                () -> assertEquals("", page().searchValue()),
                () -> assertEquals("All categories", page().selectedCategory()),
                () -> assertEquals("Name (A to Z)", page().selectedSort()),
                () -> assertEquals(1, page().currentPageNumber()),
                () -> assertTrue(URI.create(page().currentUrl()).getRawQuery() == null
                        || URI.create(page().currentUrl()).getRawQuery().isEmpty()));
    }

    @And("the Client catalog has {int} results on page {int} displaying {int} cards")
    public void theClientCatalogHasResultsOnPageDisplayingCards(int total, int currentPage, int size) {
        String summary = page().summary();
        assertAll("Client catalog paging",
                () -> assertTrue(summary.contains("of " + total + " plants"), "Unexpected summary: " + summary),
                () -> assertEquals(currentPage, page().currentPageNumber()),
                () -> assertEquals(size, page().catalogCardCount()));
    }

    @Then("Client stock states, Plant Details, catalog restoration and missing-plant states match the SRS")
    public void clientStockDetailsAndMissingStatesMatchTheSrs() {
        page().searchCatalog("M5 UI15 Stock");
        ClientPage.PlantCard outOfStock = page().settle(
                () -> page().catalogCard("M5 UI15 Stock 01"), card -> card.name().equals("M5 UI15 Stock 01"));
        ClientPage.PlantCard lowStock = page().settle(
                () -> page().catalogCard("M5 UI15 Stock 02"), card -> card.name().equals("M5 UI15 Stock 02"));
        ClientPage.PlantCard inStock = page().settle(
                () -> page().catalogCard("M5 UI15 Stock 03"), card -> card.name().equals("M5 UI15 Stock 03"));
        List<String> initialNames = page().catalogPlantNames();

        page().filterCatalogByCategory("All M5StMain");
        page().sortCatalog("Price (low to high)");
        page().clickNextCatalogPage();
        String catalogStateUrl = page().currentUrl();
        List<String> lastPageNames = page().catalogPlantNames();
        page().openPlantFromCatalog("M5 UI15 Stock 13");
        String detailTitle = page().title();
        String detailName = page().detailName();
        String detailCategory = page().detailCategory();
        String detailPrice = page().detailPrice();
        String detailAvailability = page().detailAvailability();
        String detailBadgeClasses = page().detailStockBadgeClasses();
        boolean detailBuyEnabled = page().detailBuyEnabled();
        page().clickPlantBackLink();
        String returnedUrl = page().currentUrl();
        String returnedSearch = page().searchValue();
        String returnedCategory = page().selectedCategory();
        String returnedSort = page().selectedSort();
        int returnedPage = page().currentPageNumber();

        page().openPlant("999999");
        String numericNotFoundTitle = page().title();
        String numericNotFoundHeading = page().notFoundMessage();
        String numericNotFoundHelper = page().notFoundHelper();
        page().openPlant("not-a-number");
        String nonNumericNotFoundTitle = page().title();
        String nonNumericNotFoundHeading = page().notFoundMessage();
        String nonNumericNotFoundHelper = page().notFoundHelper();

        assertAll("M5-UI-015 Client stock, detail and not-found behavior",
                () -> assertEquals(List.of("M5 UI15 Stock 01", "M5 UI15 Stock 02", "M5 UI15 Stock 03",
                                "M5 UI15 Stock 04", "M5 UI15 Stock 05", "M5 UI15 Stock 06", "M5 UI15 Stock 07",
                                "M5 UI15 Stock 08", "M5 UI15 Stock 09", "M5 UI15 Stock 10", "M5 UI15 Stock 11", "M5 UI15 Stock 12"),
                        initialNames),
                () -> assertStockCard(outOfStock, "OUT_OF_STOCK", "Out of Stock", "text-bg-danger", false),
                () -> assertStockCard(lowStock, "LOW_STOCK", "Only 3 left", "badge-orange", true),
                () -> assertStockCard(inStock, "IN_STOCK", "In Stock", "text-bg-success", true),
                () -> assertEquals(List.of("M5 UI15 Stock 13"), lastPageNames),
                () -> assertEquals("M5 UI15 Stock 13 | QA Training App", detailTitle),
                () -> assertEquals("M5 UI15 Stock 13", detailName),
                () -> assertEquals("M5StMain > M5StB", detailCategory),
                () -> assertEquals("13.00", detailPrice),
                () -> assertEquals("In Stock", detailAvailability),
                () -> assertTrue(detailBadgeClasses.contains("text-bg-success")),
                () -> assertTrue(detailBuyEnabled),
                () -> assertEquals(catalogStateUrl, returnedUrl),
                () -> assertEquals("M5 UI15 Stock", returnedSearch),
                () -> assertEquals("All M5StMain", returnedCategory),
                () -> assertEquals("Price (low to high)", returnedSort),
                () -> assertEquals(2, returnedPage),
                () -> assertEquals("Plant not found | QA Training App", numericNotFoundTitle),
                () -> assertEquals("Plant not found", numericNotFoundHeading),
                () -> assertEquals(NOT_FOUND_HELPER, numericNotFoundHelper),
                () -> assertEquals("Plant not found | QA Training App", nonNumericNotFoundTitle),
                () -> assertEquals("Plant not found", nonNumericNotFoundHeading),
                () -> assertEquals(NOT_FOUND_HELPER, nonNumericNotFoundHelper));
    }

    private void submitRegistrationValue(String field, String value) {
        Map<String, String> values = validRegistrationValues();
        values.put(field, value);
        if (field.equals("Password")) {
            values.put("Confirm Password", value);
        }
        page().submitRegistration(values);
    }

    private Map<String, String> validRegistrationValues() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        Map<String, String> values = new LinkedHashMap<>();
        values.put("Full Name", "M5 UI Validator");
        values.put("Email", "m5.ui.validator+" + suffix + "@example.com");
        values.put("Username", "m5valid_" + suffix);
        values.put("Password", "StrongPass1");
        values.put("Confirm Password", "StrongPass1");
        return values;
    }

    private ClientUiContext.RegistrationAccount requiredUi004Account() {
        ClientUiContext.RegistrationAccount account = ClientUiContext.registrationFromUi004();
        if (account == null) {
            throw new IllegalStateException(
                    "M5-UI-011 requires M5-UI-004 to run successfully first in this test run; no account was created by M5-UI-004.");
        }
        return account;
    }

    private void assertRegistrationError(String field, String expected) {
        String actual = page().settle(() -> page().registrationError(field), expected::equals);
        assertEquals(expected, actual, "Registration error below " + field);
        assertTrue(page().registrationErrorIsRed(field), "Registration error below " + field + " is not red");
    }

    private void assertStockCard(ClientPage.PlantCard card, String status, String label, String badgeClass,
                                 boolean buyEnabled) {
        assertAll(card.name(),
                () -> assertEquals(status, card.stockStatus()),
                () -> assertEquals(label, card.stockLabel()),
                () -> assertTrue(card.badgeClasses().contains(badgeClass), "Badge classes: " + card.badgeClasses()),
                () -> assertEquals(buyEnabled, card.buyEnabled()));
    }

    private String firstCatalogPlant() {
        List<String> names = page().catalogPlantNames();
        return names.isEmpty() ? "" : names.get(0);
    }

    private List<String> split(String commaSeparated) {
        return List.of(commaSeparated.split(",")).stream().map(String::trim).toList();
    }
}

package steps;

import api.ClientPublicApi;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.Payloads;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientPublicApiSteps {
    private final TestContext ctx;
    private String fullName;
    private String email;
    private String username;
    private List<Response> validationResponses = List.of();
    private final Map<String, Response> catalogResponses = new HashMap<>();

    public ClientPublicApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @When("a Guest submits valid registration data")
    public void guestSubmitsValidRegistrationData() {
        fullName = "M5 QA User";
        email = uniqueEmail();
        username = uniqueUsername();
        ctx.response = submitRegistration(fullName, email, username);
    }

    @When("a Guest submits registration payload {string}")
    public void guestSubmitsRegistrationPayload(String payloadFile) {
        ctx.response = ClientPublicApi.register(Payloads.load(payloadFile, Map.of()));
    }

    @When("a Guest submits registrations with short and long passwords")
    public void guestSubmitsRegistrationsWithPasswordBoundaries() {
        validationResponses = List.of(
                submitRegistration("M5 QA User", uniqueEmail(), uniqueUsername(), "Short1A", "Short1A"),
                submitRegistration("M5 QA User", uniqueEmail(), uniqueUsername(), "A".repeat(19) + "a1", "A".repeat(19) + "a1"));
        ctx.response = validationResponses.get(validationResponses.size() - 1);
    }

    @When("a Guest submits a registration with a password missing a lowercase letter")
    public void guestSubmitsRegistrationWithWeakPassword() {
        ctx.response = submitRegistration("M5 QA User", uniqueEmail(), uniqueUsername(), "PASSWORD1", "PASSWORD1");
    }

    @When("a Guest submits a registration with different password and confirmation values")
    public void guestSubmitsRegistrationWithMismatchedPasswords() {
        ctx.response = submitRegistration("M5 QA User", uniqueEmail(), uniqueUsername(),
                "Member5@123", "Different5@123");
    }

    @When("a Guest submits registration with username {string} and a unique email")
    public void guestSubmitsRegistrationWithUsername(String submittedUsername) {
        ctx.response = submitRegistration("M5 QA User", uniqueEmail(), submittedUsername);
    }

    @When("a Guest submits registration with email {string} and a unique username")
    public void guestSubmitsRegistrationWithEmail(String submittedEmail) {
        ctx.response = submitRegistration("M5 QA User", submittedEmail, uniqueUsername());
    }

    @When("a Guest submits registrations with full names of 1 and 51 characters")
    public void guestSubmitsRegistrationsWithFullNameBoundaries() {
        validationResponses = List.of(
                submitRegistration("A", uniqueEmail(), uniqueUsername()),
                submitRegistration("A".repeat(51), uniqueEmail(), uniqueUsername()));
        ctx.response = validationResponses.get(validationResponses.size() - 1);
    }

    @When("a Guest submits registration data with surrounding spaces")
    public void guestSubmitsRegistrationDataWithSurroundingSpaces() {
        String suffix = uniqueSuffix();
        String submittedFullName = "  M5 Trim " + suffix + "  ";
        String submittedEmail = "  m5trim_" + suffix + "@example.com  ";
        String submittedUsername = "  m5_trim_" + suffix + "  ";
        fullName = submittedFullName.trim();
        email = submittedEmail.trim();
        username = submittedUsername.trim();
        ctx.response = submitRegistration(submittedFullName, submittedEmail, submittedUsername);
    }

    @When("a Guest submits registration data with an extra ADMIN role field")
    public void guestSubmitsRegistrationWithExtraAdminRole() {
        fullName = "M5 Role Test";
        email = uniqueEmail();
        username = uniqueUsername();
        String payload = Payloads.load("client_register_with_role.json",
                registrationValues(fullName, email, username, "StrongPass1", "StrongPass1"));
        ctx.response = ClientPublicApi.register(payload);
    }

    @When("a Guest submits registrations with an invalid email and a 101-character email")
    public void guestSubmitsRegistrationsWithEmailBoundaries() {
        validationResponses = List.of(
                submitRegistration("M5 QA User", "naveenexample.com", uniqueUsername()),
                submitRegistration("M5 QA User", "a".repeat(89) + "@example.com", uniqueUsername()));
        ctx.response = validationResponses.get(validationResponses.size() - 1);
    }

    @When("a Guest submits registrations with short, long, and invalid-character usernames")
    public void guestSubmitsRegistrationsWithUsernameBoundaries() {
        validationResponses = List.of(
                submitRegistration("M5 QA User", uniqueEmail(), "abc"),
                submitRegistration("M5 QA User", uniqueEmail(), "a".repeat(21)),
                submitRegistration("M5 QA User", uniqueEmail(), "john!"));
        ctx.response = validationResponses.get(validationResponses.size() - 1);
    }

    @When("a Guest requests the public category hierarchy")
    public void guestRequestsPublicCategoryHierarchy() {
        ctx.response = ClientPublicApi.getCategories();
    }

    @When("a Guest requests the filtered public plant catalog for M5Main")
    public void guestRequestsFilteredPublicPlantCatalog() {
        Response categories = ClientPublicApi.getCategories();
        String mainCategoryId = categoryId(categories, "M5Main");
        ctx.response = ClientPublicApi.getPlants(Map.of(
                "search", "m5 plant",
                "categoryId", mainCategoryId,
                "page", "1",
                "size", "12",
                "sortBy", "price",
                "sortDir", "desc"));
    }

    @When("a Guest checks invalid catalog parameters and plant details")
    public void guestChecksInvalidCatalogParametersAndPlantDetails() {
        catalogResponses.clear();
        catalogResponses.put("page", ClientPublicApi.getPlants(Map.of("page", "0")));
        catalogResponses.put("size", ClientPublicApi.getPlants(Map.of("size", "101")));
        catalogResponses.put("sortBy", ClientPublicApi.getPlants(Map.of("sortBy", "quantity")));
        catalogResponses.put("sortDir", ClientPublicApi.getPlants(Map.of("sortDir", "up")));

        Response plants = ClientPublicApi.getPlants(Map.of("search", "M5 Plant 01", "size", "100"));
        String existingPlantId = findPlantId(plants, "M5 Plant 01");
        catalogResponses.put("existingPlant", ClientPublicApi.getPlant(existingPlantId));
        catalogResponses.put("unknownPlant", ClientPublicApi.getPlant("999999"));
        ctx.response = catalogResponses.get("unknownPlant");
    }

    @And("the registered account matches the submitted data as an active Client")
    public void registeredAccountMatchesSubmittedData() {
        assertTrue(ctx.response.jsonPath().getBoolean("success"));
        assertEquals(username, ctx.response.jsonPath().getString("data.username"));
        assertEquals(fullName, ctx.response.jsonPath().getString("data.fullName"));
        assertEquals(email, ctx.response.jsonPath().getString("data.email"));
        assertEquals("CLIENT", ctx.response.jsonPath().getString("data.role"));
        assertEquals("ACTIVE", ctx.response.jsonPath().getString("data.status"));

        String registeredAt = ctx.response.jsonPath().getString("data.registeredAt");
        assertNotNull(registeredAt, "Registration response must include registeredAt");
        assertTrue(registeredAt.endsWith("Z"), "registeredAt must be a UTC timestamp ending in Z");
        assertDoesNotThrow(() -> Instant.parse(registeredAt), "registeredAt must be ISO 8601");
    }

    @And("the public category hierarchy contains {string} with sub-categories {string} and {string}")
    public void publicCategoryHierarchyContainsSubCategories(String parentName, String firstChild, String secondChild) {
        assertEquals("Categories retrieved successfully", ctx.response.jsonPath().getString("message"));
        String parentPath = "data.find { it.name == '" + parentName + "' }.subCategories.name";
        List<String> childNames = ctx.response.jsonPath().getList(parentPath, String.class);
        assertNotNull(childNames, "Main category not found: " + parentName);
        assertTrue(childNames.contains(firstChild), firstChild + " not found under " + parentName);
        assertTrue(childNames.contains(secondChild), secondChild + " not found under " + parentName);
    }

    @And("the filtered plant catalog contains 13 M5 plant matches on page 1 of size 12")
    public void filteredPlantCatalogHasExpectedMatchesAndPaging() {
        assertEquals("Plants retrieved successfully", ctx.response.jsonPath().getString("message"));
        List<String> plantNames = ctx.response.jsonPath().getList("data.content.name", String.class);
        assertEquals(12, plantNames.size());
        assertEquals(1, ctx.response.jsonPath().getInt("data.page"));
        assertEquals(12, ctx.response.jsonPath().getInt("data.size"));
        assertEquals(13, ctx.response.jsonPath().getInt("data.totalElements"));

        List<?> returnedPrices = ctx.response.jsonPath().getList("data.content.price");
        List<BigDecimal> prices = returnedPrices.stream()
                .map(price -> new BigDecimal(String.valueOf(price)))
                .toList();
        List<BigDecimal> sortedPrices = new ArrayList<>(prices);
        sortedPrices.sort((first, second) -> second.compareTo(first));
        assertEquals(sortedPrices, prices, "Catalog prices should be sorted descending");

        List<String> categoryNames = ctx.response.jsonPath().getList("data.content.categoryName", String.class);
        assertTrue(categoryNames.stream().allMatch(name -> name.equals("M5LeafA") || name.equals("M5LeafB")),
                "Main-category filter returned plants outside its sub-categories: " + categoryNames);
        assertTrue(plantNames.stream().allMatch(name -> name.toLowerCase().contains("m5 plant")),
                "Catalog search returned a plant that does not match the partial name");
    }

    @And("catalog response {string} has status {int} and message {string}")
    public void catalogResponseHasStatusAndMessage(String responseName, int status, String message) {
        Response response = catalogResponses.get(responseName);
        assertNotNull(response, "No saved catalog response named " + responseName);
        assertEquals(status, response.getStatusCode(), responseName + " response status");
        assertEquals(message, response.jsonPath().getString("message"), responseName + " response message");
    }

    @And("registration response {int} has status 400 and error for field {string} is {string}")
    public void registrationResponseHasExpectedFieldError(int responseNumber, String field, String expected) {
        assertTrue(responseNumber > 0 && responseNumber <= validationResponses.size(),
                "Registration response number is outside the submitted response list");
        Response response = validationResponses.get(responseNumber - 1);
        assertEquals(400, response.getStatusCode());
        assertEquals(expected, response.jsonPath().getString("errors." + field));
    }

    @And("the registration error for field {string} is absent")
    public void registrationErrorForFieldIsAbsent(String field) {
        Map<String, Object> errors = ctx.response.jsonPath().getMap("errors");
        assertNotNull(errors, "Validation response must include errors");
        assertFalse(errors.containsKey(field), "Unexpected error for field " + field);
    }

    private Response submitRegistration(String submittedFullName, String submittedEmail, String submittedUsername) {
        return submitRegistration(submittedFullName, submittedEmail, submittedUsername, "StrongPass1", "StrongPass1");
    }

    private Response submitRegistration(String submittedFullName, String submittedEmail, String submittedUsername,
                                        String password, String confirmPassword) {
        String payload = Payloads.load("client_register_valid.json",
                registrationValues(submittedFullName, submittedEmail, submittedUsername, password, confirmPassword));
        return ClientPublicApi.register(payload);
    }

    private Map<String, String> registrationValues(String submittedFullName, String submittedEmail,
                                                   String submittedUsername, String password, String confirmPassword) {
        return Map.of("fullName", submittedFullName, "email", submittedEmail, "username", submittedUsername,
                "password", password, "confirmPassword", confirmPassword);
    }

    private String categoryId(Response categoriesResponse, String name) {
        String mainId = categoriesResponse.jsonPath().getString("data.find { it.name == '" + name + "' }.id");
        if (mainId != null && !mainId.equals("null")) {
            return mainId;
        }
        String subCategoryId = categoriesResponse.jsonPath()
                .getString("data.subCategories.flatten().find { it.name == '" + name + "' }.id");
        if (subCategoryId == null || subCategoryId.equals("null")) {
            throw new AssertionError("Public category not found: " + name);
        }
        return subCategoryId;
    }

    private String findPlantId(Response plantsResponse, String name) {
        String plantId = plantsResponse.jsonPath()
                .getString("data.content.find { it.name.equalsIgnoreCase('" + name + "') }.id");
        if (plantId == null || plantId.equals("null")) {
            throw new AssertionError("Existing test plant not found: " + name);
        }
        return plantId;
    }

    private String uniqueEmail() {
        return "m5qa_v22_" + uniqueSuffix() + "@example.com";
    }

    private String uniqueUsername() {
        return "m5_valid_" + uniqueSuffix();
    }

    private String uniqueSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}

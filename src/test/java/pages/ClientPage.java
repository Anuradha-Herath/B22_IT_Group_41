package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Page Object for the Client public pages. Locators are private; public methods are browser actions
 * and plain readers so the step definitions can make all assertions.
 */
public class ClientPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By clientNavigation = By.cssSelector("header.client-navbar");
    private final By pageTitle = By.cssSelector(".page-title");
    private final By pageAlert = By.id("page-alert");
    private final By registerSubmit = By.id("register-submit");
    private final By registrationForm = By.id("register-form");
    private final By registrationLabels = By.cssSelector("#register-form label");
    private final By catalogSearch = By.id("search");
    private final By catalogCategory = By.id("categoryId");
    private final By catalogSort = By.id("sort");
    private final By catalogSearchButton = By.cssSelector("[data-testid='catalog-search-button']");
    private final By catalogResetButton = By.id("reset-filters");
    private final By catalogSummary = By.id("list-summary");
    private final By catalogCards = By.cssSelector("#plant-grid .plant-card");
    private final By catalogNextPage = By.cssSelector("#pagination button[aria-label='Next page']");
    private final By detailPanel = By.id("plant-details");
    private final By notFoundPanel = By.id("plant-not-found");
    private final By detailBackLink = By.id("back-to-catalog");
    private final By notFoundHeading = By.cssSelector("#plant-not-found h1");
    private final By notFoundHelper = By.cssSelector("#plant-not-found p");
    private final By detailName = By.id("plant-name");
    private final By detailCategory = By.id("plant-category");
    private final By detailPrice = By.id("plant-price");
    private final By detailBadge = By.id("stock-badge");
    private final By detailBuyButton = By.id("buy-button");

    private final Map<String, By> registrationFields = Map.of(
            "Full Name", By.id("fullName"),
            "Email", By.id("email"),
            "Username", By.id("username"),
            "Password", By.id("password"),
            "Confirm Password", By.id("confirmPassword"));
    private final Map<String, By> registrationErrors = Map.of(
            "Full Name", By.id("fullName-error"),
            "Email", By.id("email-error"),
            "Username", By.id("username-error"),
            "Password", By.id("password-error"),
            "Confirm Password", By.id("confirmPassword-error"));

    private final By loginUsername = By.id("username");
    private final By loginPassword = By.id("password");
    private final By loginSubmit = By.id("login-submit");
    private final By plantCardName = By.cssSelector(".plant-name");
    private final By plantCardCategory = By.cssSelector(".plant-category");
    private final By plantCardPrice = By.cssSelector(".plant-price");
    private final By plantCardBadge = By.cssSelector(".stock-badge");
    private final By plantCardBuy = By.cssSelector(".btn-buy");
    private final By plantCardIcon = By.cssSelector(".plant-thumb i.bi-flower2");

    public ClientPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open(String path) {
        driver.get(Config.baseUrl() + path);
    }

    public void openRootAndWaitForCatalog() {
        open("/client");
        wait.until(d -> currentPath().equals("/client/plants"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(catalogSearch));
    }

    public void fillRegistration(Map<String, String> values) {
        for (Map.Entry<String, String> value : values.entrySet()) {
            type(registrationField(value.getKey()), value.getValue());
        }
    }

    public void submitRegistration() {
        clickWhenStable(() -> driver.findElement(registerSubmit));
    }

    public void submitRegistration(Map<String, String> values) {
        fillRegistration(values);
        submitRegistration();
    }

    public void loginAs(String username, String password) {
        type(loginUsername, username);
        type(loginPassword, password);
        clickWhenStable(() -> driver.findElement(loginSubmit));
        wait.until(d -> currentPath().equals("/client/plants"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(clientNavigation));
    }

    public void searchCatalog(String text) {
        type(catalogSearch, text);
        clickWhenStable(() -> driver.findElement(catalogSearchButton));
        wait.until(d -> searchValue().equals(text.trim()));
        wait.until(d -> catalogPlantNames().stream()
                .anyMatch(name -> name.toLowerCase().contains(text.trim().toLowerCase())));
    }

    public void searchCatalogByEnter(String text) {
        type(catalogSearch, text);
        driver.findElement(catalogSearch).sendKeys(Keys.ENTER);
        wait.until(d -> searchValue().equals(text.trim()));
        wait.until(d -> catalogPlantNames().stream()
                .anyMatch(name -> name.toLowerCase().contains(text.trim().toLowerCase())));
    }

    public void filterCatalogByCategory(String optionText) {
        selectOption(catalogCategory, optionText);
        wait.until(d -> selectedClientCategory().equals(optionText));
    }

    public void sortCatalog(String optionText) {
        selectOption(catalogSort, optionText);
        wait.until(d -> selectedSort().equals(optionText));
        wait.until(d -> stateParameter("sortBy", "name").equals(sortBy(optionText))
                && stateParameter("sortDir", "asc").equals(sortDirection(optionText)));
    }

    public void clickNextCatalogPage() {
        clickWhenStable(() -> driver.findElement(catalogNextPage));
        wait.until(d -> currentPageNumber() > 1);
    }

    public void resetCatalogFilters() {
        clickWhenStable(() -> driver.findElement(catalogResetButton));
        wait.until(d -> searchValue().isEmpty()
                && selectedSort().equals("Name (A to Z)")
                && selectedClientCategory().equals("All categories")
                && currentPageNumber() == 1);
    }

    public void refresh() {
        driver.navigate().refresh();
        wait.until(ExpectedConditions.visibilityOfElementLocated(catalogSearch));
        wait.until(d -> !summary().isEmpty());
    }

    public void openPlantFromCatalog(String name) {
        WebElement link = card(name).findElement(plantCardName);
        clickWhenStable(() -> link);
        wait.until(d -> currentPath().startsWith("/client/plants/") && !currentPath().equals("/client/plants"));
    }

    public void openPlant(String id) {
        open("/client/plants/" + id);
        wait.until(d -> detailsDisplayed() || notFoundDisplayed());
    }

    public void returnToCatalog() {
        clickWhenStable(() -> driver.findElement(detailBackLink));
        wait.until(d -> currentPath().equals("/client/plants"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(catalogSearch));
        wait.until(d -> !summary().isEmpty());
    }

    public void clickPlantBackLink() {
        clickWhenStable(() -> driver.findElement(detailBackLink));
        wait.until(d -> currentPath().equals("/client/plants"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(catalogSearch));
    }

    public void browserBackToCatalog() {
        driver.navigate().back();
        wait.until(d -> currentPath().equals("/client/plants"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(catalogSearch));
        wait.until(d -> !summary().isEmpty());
    }

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public String queryParameter(String name) {
        String query = URI.create(currentUrl()).getRawQuery();
        if (query == null || query.isEmpty()) {
            return "";
        }

        for (String part : query.split("&")) {
            String[] keyValue = part.split("=", 2);
            if (URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8).equals(name)) {
                return URLDecoder.decode(keyValue.length == 2 ? keyValue[1] : "", StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    public String stateParameter(String name, String defaultValue) {
        String value = queryParameter(name);
        return value.isEmpty() ? defaultValue : value;
    }

    public String title() {
        return driver.getTitle();
    }

    public String heading() {
        List<WebElement> headings = driver.findElements(pageTitle);
        if (!headings.isEmpty() && headings.get(0).isDisplayed()) {
            return headings.get(0).getText().trim();
        }
        if (notFoundDisplayed()) {
            return driver.findElement(notFoundHeading).getText().trim();
        }
        return driver.findElement(detailName).getText().trim();
    }

    public String pageText() {
        return driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ").trim();
    }

    public String pageAlert() {
        return driver.findElement(pageAlert).getText().replace("×", "").trim();
    }

    public boolean registrationFormDisplayed() {
        return isDisplayed(registrationForm);
    }

    public List<String> registrationLabelTexts() {
        return texts(registrationLabels).stream().map(text -> text.replace("*", "").trim()).toList();
    }

    public String registrationInputType(String field) {
        return driver.findElement(registrationField(field)).getDomAttribute("type");
    }

    public String registrationFieldValue(String field) {
        return driver.findElement(registrationField(field)).getDomProperty("value");
    }

    public String registrationError(String field) {
        return driver.findElement(registrationErrors.get(field)).getText().trim();
    }

    public boolean registrationErrorIsRed(String field) {
        Matcher matcher = Pattern.compile("(\\d+)[, ]+(\\d+)[, ]+(\\d+)")
                .matcher(driver.findElement(registrationErrors.get(field)).getCssValue("color"));
        return matcher.find()
                && Integer.parseInt(matcher.group(1)) > 150
                && Integer.parseInt(matcher.group(2)) < 100
                && Integer.parseInt(matcher.group(3)) < 100;
    }

    public boolean navigationItemDisplayed(String item) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(clientNavigation));
        By locator = switch (item) {
            case "Plants" -> By.cssSelector("header.client-navbar [data-testid='header-plants']");
            case "Login" -> By.cssSelector("header.client-navbar [data-testid='header-login']");
            case "Register" -> By.cssSelector("header.client-navbar [data-testid='header-register']");
            case "My Purchases" -> By.cssSelector("header.client-navbar [data-testid='header-my-purchases']");
            case "Logout" -> By.cssSelector("header.client-navbar [data-testid='header-logout']");
            default -> throw new IllegalArgumentException("Unknown Client navigation item: " + item);
        };
        return isDisplayed(locator);
    }

    public String searchValue() {
        return driver.findElement(catalogSearch).getDomProperty("value");
    }

    public String selectedClientCategory() {
        return new Select(driver.findElement(catalogCategory)).getFirstSelectedOption().getText().trim();
    }

    public String selectedCategoryId() {
        return new Select(driver.findElement(catalogCategory)).getFirstSelectedOption().getDomAttribute("value");
    }

    public String selectedSort() {
        return new Select(driver.findElement(catalogSort)).getFirstSelectedOption().getText().trim();
    }

    public String summary() {
        return driver.findElement(catalogSummary).getText().trim();
    }

    public List<String> catalogPlantNames() {
        return driver.findElements(catalogCards).stream()
                .map(card -> card.findElement(plantCardName).getText().trim())
                .toList();
    }

    public int catalogCardCount() {
        return driver.findElements(catalogCards).size();
    }

    public int currentPageNumber() {
        List<WebElement> current = driver.findElements(By.cssSelector("#pagination button[aria-current='page']"));
        return current.isEmpty() ? 1 : Integer.parseInt(current.get(0).getText().trim());
    }

    public boolean nextPageDisplayedAndEnabled() {
        List<WebElement> buttons = driver.findElements(catalogNextPage);
        return !buttons.isEmpty() && buttons.get(0).isDisplayed() && buttons.get(0).isEnabled();
    }

    public PlantCard catalogCard(String name) {
        WebElement element = card(name);
        WebElement badge = element.findElement(plantCardBadge);
        WebElement buy = element.findElement(plantCardBuy);
        return new PlantCard(
                element.findElement(plantCardName).getText().trim(),
                element.findElement(plantCardName).getDomAttribute("href"),
                element.findElement(plantCardCategory).getText().trim(),
                element.findElement(plantCardPrice).getText().trim(),
                badge.getText().trim(),
                badge.getDomAttribute("class"),
                element.getDomAttribute("data-stock-status"),
                buy.isEnabled(),
                !element.findElements(plantCardIcon).isEmpty());
    }

    public boolean detailsDisplayed() {
        return isDisplayed(detailPanel);
    }

    public String detailName() {
        return driver.findElement(detailName).getText().trim();
    }

    public String detailCategory() {
        return driver.findElement(detailCategory).getText().trim();
    }

    public String detailPrice() {
        return driver.findElement(detailPrice).getText().trim();
    }

    public String detailAvailability() {
        return driver.findElement(detailBadge).getText().trim();
    }

    public String detailStockBadgeClasses() {
        return driver.findElement(detailBadge).getDomAttribute("class");
    }

    public boolean detailBuyEnabled() {
        return driver.findElement(detailBuyButton).isEnabled();
    }

    public String backLinkHref() {
        return driver.findElement(detailBackLink).getDomAttribute("href");
    }

    public boolean notFoundDisplayed() {
        return isDisplayed(notFoundPanel);
    }

    public String notFoundMessage() {
        return driver.findElement(notFoundHeading).getText().trim();
    }

    public String notFoundHelper() {
        return driver.findElement(notFoundHelper).getText().trim();
    }

    public <T> T settle(Supplier<T> reader, Predicate<T> accepted) {
        AtomicReference<T> last = new AtomicReference<>();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()))
                    .pollingEvery(Duration.ofMillis(200))
                    .ignoring(WebDriverException.class)
                    .until(d -> {
                        last.set(reader.get());
                        return accepted.test(last.get());
                    });
        } catch (TimeoutException ignored) {
            // Assertions in the calling step report the last value read.
        }
        return last.get();
    }

    private WebElement card(String name) {
        return driver.findElements(catalogCards).stream()
                .filter(element -> element.findElement(plantCardName).getText().trim().equals(name))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Catalog card not found: " + name));
    }

    private By registrationField(String field) {
        By locator = registrationFields.get(field);
        if (locator == null) {
            throw new IllegalArgumentException("Unknown registration field: " + field);
        }
        return locator;
    }

    private void type(By locator, String value) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        input.sendKeys(value);
    }

    private void selectOption(By locator, String optionText) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        wait.until(d -> new Select(select).getOptions().stream().anyMatch(option -> option.getText().equals(optionText)));
        new Select(select).selectByVisibleText(optionText);
    }

    private void clickWhenStable(Supplier<WebElement> lookup) {
        wait.ignoring(StaleElementReferenceException.class, NoSuchElementException.class).until(d -> {
            WebElement element = lookup.get();
            ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
            try {
                element.click();
            } catch (ElementClickInterceptedException covered) {
                ((JavascriptExecutor) d).executeScript("arguments[0].click();", element);
            }
            return true;
        });
    }

    private boolean isDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return !elements.isEmpty() && elements.get(0).isDisplayed();
    }

    private List<String> texts(By locator) {
        return driver.findElements(locator).stream().map(element -> element.getText().trim()).toList();
    }

    private String sortBy(String optionText) {
        return optionText.startsWith("Price") ? "price" : "name";
    }

    private String sortDirection(String optionText) {
        return optionText.contains("Z to A") || optionText.contains("high to low") ? "desc" : "asc";
    }

    public record PlantCard(String name, String href, String category, String price, String stockLabel,
                            String badgeClasses, String stockStatus, boolean buyEnabled, boolean iconDisplayed) {
    }
}

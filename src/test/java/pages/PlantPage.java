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
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Page Object for the Admin plant pages: Plants list, Add Plant, Edit Plant and the delete dialog.
 * Locators are private, public methods are user actions or plain readers, and there are no assertions here.
 */
public class PlantPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By nameInput = By.id("name");
    private final By priceInput = By.id("price");
    private final By quantityInput = By.id("quantity");
    private final By searchInput = By.id("search");
    private final By categorySelect = By.id("categoryId");
    private final By saveButton = By.id("save-button");
    private final By addPlantButton = By.cssSelector("[data-testid='add-plant']");
    private final By searchButton = By.cssSelector("[data-testid='plant-search-button']");
    private final By nextButton = By.xpath("//ul[contains(@class,'pagination')]//button[normalize-space()='Next']");
    private final By tableRows = By.cssSelector("#plants-body tr");
    private final By plantNames = By.cssSelector("#plants-body .plant-name");
    private final By tableHeaders = By.cssSelector("#plants-table thead th");
    private final By plantTable = By.id("plants-table");
    private final By plantForm = By.id("plant-form");
    private final By formLabels = By.cssSelector("#plant-form label");
    private final By categoryGroups = By.cssSelector("#categoryId optgroup");
    private final By breadcrumbLinks = By.cssSelector(".breadcrumb a");
    private final By pageAlert = By.id("page-alert");
    private final By heading = By.tagName("h1");
    private final By openDialog = By.cssSelector(".modal.show");
    private final By openDialogBox = By.cssSelector(".modal.show .modal-dialog");

    private final Map<String, By> fields = Map.of(
            "Plant Name", nameInput, "Price", priceInput, "Quantity", quantityInput, "Search", searchInput);
    private final Map<String, By> errors = Map.of(
            "Plant Name", By.id("name-error"), "Category", By.id("categoryId-error"),
            "Price", By.id("price-error"), "Quantity", By.id("quantity-error"));

    public PlantPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    // ------------------------------------------------------------------ navigation

    public void open(String path) {
        driver.get(Config.baseUrl() + path);
    }

    public void openNextPage() {
        clickWhenStable(() -> driver.findElement(nextButton));
    }

    public void clickAddPlant() {
        clickWhenStable(() -> driver.findElement(addPlantButton));
    }

    // ------------------------------------------------------------------ list actions

    public void searchFor(String text) {
        type(searchInput, text);
        clickWhenStable(() -> driver.findElement(searchButton));
    }

    public void searchByPressingEnter(String text) {
        type(searchInput, text);
        driver.findElement(searchInput).sendKeys(Keys.ENTER);
    }

    public void filterByCategory(String optionText) {
        selectCategory(optionText);
    }

    public void clickEditOn(String plantName) {
        clickWhenStable(() -> driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".btn-edit")));
    }

    public void clickDeleteOn(String plantName) {
        clickWhenStable(() -> driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".btn-delete")));
    }

    /** Clicks Delete in the dialog once its open animation has finished (a click during the animation is ignored). */
    public void confirmDeletion() {
        By confirm = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Delete']");
        wait.until(d -> "1".equals(d.findElement(openDialog).getCssValue("opacity")));
        wait.until(d -> {
            String transform = d.findElement(openDialogBox).getCssValue("transform");
            return transform.equals("none") || transform.equals("matrix(1, 0, 0, 1, 0, 0)");
        });
        wait.until(ExpectedConditions.elementToBeClickable(confirm));
        WebElement button = wait.until(ExpectedConditions.presenceOfElementLocated(confirm));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
    }

    // ------------------------------------------------------------------ form actions

    /** Fills the plant form; an empty value leaves that field untouched. */
    public void enterPlantDetails(String name, String category, String price, String quantity) {
        if (!name.isEmpty()) {
            type(nameInput, name);
        }
        if (!category.isEmpty()) {
            selectCategory(category);
        }
        if (!price.isEmpty()) {
            type(priceInput, price);
        }
        if (!quantity.isEmpty()) {
            type(quantityInput, quantity);
        }
    }

    public void changePrice(String price) {
        type(priceInput, price);
    }

    public void save() {
        clickWhenStable(() -> driver.findElement(saveButton));
    }

    // ------------------------------------------------------------------ readers (the steps assert on what they return)

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public String title() {
        return driver.getTitle();
    }

    public String pageText() {
        return driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ");
    }

    public String headingText() {
        return driver.findElement(heading).getText().trim();
    }

    public List<String> breadcrumbs() {
        return texts(breadcrumbLinks);
    }

    public String alertMessage() {
        return driver.findElement(pageAlert).getText().replace("×", "").trim();
    }

    public String fieldError(String field) {
        return driver.findElement(errors.get(field)).getText().trim();
    }

    public boolean fieldErrorIsRed(String field) {
        Matcher m = Pattern.compile("(\\d+)[, ]+(\\d+)[, ]+(\\d+)")
                .matcher(driver.findElement(errors.get(field)).getCssValue("color"));
        return m.find() && Integer.parseInt(m.group(1)) > 150 && Integer.parseInt(m.group(2)) < 100 && Integer.parseInt(m.group(3)) < 100;
    }

    public String fieldValue(String field) {
        return driver.findElement(fields.get(field)).getDomProperty("value");
    }

    public String selectedCategory() {
        return new Select(driver.findElement(categorySelect)).getFirstSelectedOption().getText();
    }

    public String firstCategoryOption() {
        return new Select(driver.findElement(categorySelect)).getOptions().get(0).getText();
    }

    public List<String> categoryGroupLabels() {
        return driver.findElements(categoryGroups).stream().map(g -> g.getDomAttribute("label")).toList();
    }

    public List<String> formLabelTexts() {
        return texts(formLabels);
    }

    public boolean plantFormDisplayed() {
        List<WebElement> form = driver.findElements(plantForm);
        return !form.isEmpty() && form.get(0).isDisplayed();
    }

    public boolean plantTableDisplayed() {
        return !driver.findElements(plantTable).isEmpty();
    }

    public List<String> tableColumns() {
        return texts(tableHeaders);
    }

    public List<String> listedPlantNames() {
        return texts(plantNames);
    }

    public boolean buttonDisplayed(String text) {
        By button = By.xpath("//main//*[(self::a or self::button) and normalize-space()='" + text + "']");
        return !driver.findElements(button).isEmpty() && driver.findElement(button).isDisplayed();
    }

    public String dialogText() {
        return driver.findElement(openDialog).getText();
    }

    public boolean plantIsListed(String plantName) {
        return !driver.findElements(rowOf(plantName)).isEmpty();
    }

    public String rowSubCategory(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".category-sub")).getText().trim();
    }

    public String rowMainCategory(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".category-main")).getText().trim();
    }

    public String rowPrice(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".plant-price")).getText().trim();
    }

    public String rowQuantity(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".quantity-value")).getText().trim();
    }

    public boolean rowHasLowBadge(String plantName) {
        return !driver.findElement(rowOf(plantName)).findElements(By.cssSelector(".badge-low")).isEmpty();
    }

    public int rowCount() {
        return driver.findElements(tableRows).size();
    }

    // ------------------------------------------------------------------ waiting

    /**
     * Re-reads a value until it satisfies the check or the configured timeout passes, then returns the last value read,
     * so the calling step can assert it with a clear failure message. The page re-renders after searches and saves.
     */
    public <T> T settle(Supplier<T> reader, Predicate<T> accepted) {
        AtomicReference<T> last = new AtomicReference<>();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds())).pollingEvery(Duration.ofMillis(200))
                    .ignoring(WebDriverException.class)
                    .until(d -> {
                        last.set(reader.get());
                        return accepted.test(last.get());
                    });
        } catch (TimeoutException ignored) {
            // the step's assertion reports the mismatch together with the last value read
        }
        return last.get();
    }

    // ------------------------------------------------------------------ private helpers

    private void type(By locator, String value) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        input.sendKeys(value);
    }

    private void selectCategory(String optionText) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(categorySelect));
        wait.until(d -> new Select(select).getOptions().stream().anyMatch(o -> o.getText().equals(optionText)));
        new Select(select).selectByVisibleText(optionText);
    }

    /**
     * The list reloads after a search, so the element is looked up again on every attempt.
     * If another element covers it (layout shift in a small window), the click is sent with JavaScript.
     */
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

    private List<String> texts(By locator) {
        return driver.findElements(locator).stream().map(e -> e.getText().trim()).toList();
    }

    private By rowOf(String plantName) {
        return By.xpath("//tbody[@id='plants-body']//tr[td[contains(@class,'plant-name') and normalize-space()='" + plantName + "']]");
    }
}

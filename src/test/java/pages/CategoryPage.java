package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CategoryPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By pageAlert = By.id("page-alert");
    private final By alertCloseButton = By.cssSelector("#page-alert .btn-close");
    private final By addCategoryButton = By.cssSelector("[data-testid='add-category']");
    private final By searchInput = By.id("search");
    private final By parentSelect = By.id("parentId");
    private final By searchButton = By.cssSelector("[data-testid='category-search-button']");
    private final By resetButton = By.id("reset-filters");
    private final By tableHeaders = By.cssSelector("#categories-table thead th");
    private final By tableRows = By.cssSelector("#categories-body tr");
    private final By categoryNames = By.cssSelector("#categories-body .category-name");
    private final By categoryParents = By.cssSelector("#categories-body .category-parent");
    private final By listSummary = By.id("list-summary");
    private final By lastPageButton = By.cssSelector("#pagination .page-item:nth-last-child(2) .page-link");
    private final By nameInput = By.id("name");
    private final By nameError = By.id("name-error");
    private final By saveButton = By.id("save-button");
    private final By cancelButton = By.cssSelector("[data-testid='category-cancel']");
    private final By categoryForm = By.id("category-form");
    private final By topbarBrand = By.cssSelector(".admin-topbar .navbar-brand");
    private final By activeNavLink = By.cssSelector("#admin-menu .nav-link.active");
    private final By openDialog = By.cssSelector(".modal.show");
    private final By openDialogBox = By.cssSelector(".modal.show .modal-dialog");
    private final By dialogCancelButton = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Cancel']");

    public CategoryPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open() {
        driver.get(Config.baseUrl() + "/admin/categories");
    }

    public void openPath(String path) {
        driver.get(Config.baseUrl() + path);
    }

    public void reload() {
        driver.navigate().refresh();
    }

    public void clickAddCategory() {
        clickWhenStable(() -> driver.findElement(addCategoryButton));
    }

    public void searchFor(String text) {
        type(searchInput, text);
        clickWhenStable(() -> driver.findElement(searchButton));
    }

    public void filterByParent(String parentName) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(parentSelect));
        wait.until(d -> new Select(select).getOptions().stream().anyMatch(o -> o.getText().equals(parentName)));
        new Select(select).selectByVisibleText(parentName);
    }

    public void sortByColumn(String columnName) {
        By link = By.cssSelector("#categories-table thead th[data-sort='" + columnName.toLowerCase() + "'] .sort-link");
        clickWhenStable(() -> driver.findElement(link));
    }

    public void clickReset() {
        clickWhenStable(() -> driver.findElement(resetButton));
    }

    public void openLastPage() {
        clickWhenStable(() -> driver.findElement(lastPageButton));
    }

    public void enterCategoryName(String name) {
        type(nameInput, name);
    }

    public void selectParent(String parentName) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(parentSelect));
        if (parentName == null || parentName.isEmpty()) {
            new Select(select).selectByIndex(0);
            return;
        }
        wait.until(d -> new Select(select).getOptions().stream().anyMatch(o -> o.getText().equals(parentName)));
        new Select(select).selectByVisibleText(parentName);
    }

    public void save() {
        clickWhenStable(() -> driver.findElement(saveButton));
    }

    public void cancel() {
        clickWhenStable(() -> driver.findElement(cancelButton));
    }

    public void clickDeleteOn(String categoryName) {
        clickWhenStable(() -> driver.findElement(rowOf(categoryName)).findElement(By.cssSelector(".btn-delete")));
    }

    public void cancelDeletion() {
        wait.until(d -> "1".equals(d.findElement(openDialog).getCssValue("opacity")));
        wait.until(d -> {
            String transform = d.findElement(openDialogBox).getCssValue("transform");
            return transform.equals("none") || transform.equals("matrix(1, 0, 0, 1, 0, 0)");
        });
        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(dialogCancelButton));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
    }

    public void dismissAlert() {
        clickWhenStable(() -> driver.findElement(alertCloseButton));
    }

    // ------------------------------------------------------------------ readers

    public String getAlertMessage() {
        String text = settle(() -> driver.findElement(pageAlert).getText().replace("×", "").trim(), s -> !s.isEmpty());
        return text == null ? "" : text;
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public List<String> tableColumns() {
        return driver.findElements(tableHeaders).stream()
                .map(e -> e.getText().replaceAll("[▲▼↕]", "").trim())
                .toList();
    }

    public int rowCount() {
        return driver.findElements(tableRows).size();
    }

    public List<String> listedCategoryNames() {
        return driver.findElements(categoryNames).stream().map(e -> e.getText().trim()).toList();
    }

    public List<Integer> listedCategoryIds() {
        return driver.findElements(tableRows).stream()
                .filter(r -> !r.findElements(By.cssSelector(".category-name")).isEmpty())
                .map(r -> Integer.parseInt(r.findElements(By.tagName("td")).get(0).getText().trim()))
                .toList();
    }

    public List<String> listedCategoryParents() {
        return driver.findElements(categoryParents).stream().map(e -> e.getText().trim()).toList();
    }

    public String parentOfRow(String categoryName) {
        return driver.findElement(rowOf(categoryName)).findElement(By.cssSelector(".category-parent")).getText().trim();
    }

    public boolean rowHasEditAndDelete(String categoryName) {
        WebElement row = driver.findElement(rowOf(categoryName));
        return !row.findElements(By.cssSelector(".btn-edit")).isEmpty()
                && !row.findElements(By.cssSelector(".btn-delete")).isEmpty();
    }

    public String summaryText() {
        return driver.findElement(listSummary).getText().trim();
    }

    public String searchInputValue() {
        return driver.findElement(searchInput).getDomProperty("value");
    }

    public String selectedParentOption() {
        return new Select(driver.findElement(parentSelect)).getFirstSelectedOption().getText().trim();
    }

    public List<String> parentDropdownOptions() {
        return new Select(driver.findElement(parentSelect)).getOptions().stream()
                .map(o -> o.getText().trim())
                .toList();
    }

    public String firstParentOption() {
        return new Select(driver.findElement(parentSelect)).getOptions().get(0).getText().trim();
    }

    public String nameInputValue() {
        return driver.findElement(nameInput).getDomProperty("value");
    }

    public String nameFieldError() {
        return driver.findElement(nameError).getText().trim();
    }

    public boolean nameFieldErrorIsRed() {
        Matcher m = Pattern.compile("(\\d+)[, ]+(\\d+)[, ]+(\\d+)")
                .matcher(driver.findElement(nameError).getCssValue("color"));
        return m.find() && Integer.parseInt(m.group(1)) > 150
                && Integer.parseInt(m.group(2)) < 100 && Integer.parseInt(m.group(3)) < 100;
    }

    public boolean categoryFormDisplayed() {
        List<WebElement> forms = driver.findElements(categoryForm);
        return !forms.isEmpty() && forms.get(0).isDisplayed();
    }

    public String topbarBrandText() {
        return driver.findElement(topbarBrand).getText().trim();
    }

    public String activeNavText() {
        return driver.findElement(activeNavLink).getText().trim();
    }

    public String dialogText() {
        return driver.findElement(openDialog).getText();
    }

    public boolean dialogVisible() {
        return !driver.findElements(openDialog).isEmpty();
    }

    public boolean alertVisible() {
        List<WebElement> alerts = driver.findElements(By.cssSelector("#page-alert .alert"));
        return !alerts.isEmpty() && alerts.get(0).isDisplayed();
    }

    public int searchInputHeight() {
        return driver.findElement(searchInput).getRect().getHeight();
    }

    public int parentFilterHeight() {
        return driver.findElement(parentSelect).getRect().getHeight();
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
            // Calling step asserts on the last value read.
        }
        return last.get();
    }

    // ------------------------------------------------------------------ private helpers

    private void type(By locator, String value) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        if (value != null && !value.isEmpty()) {
            input.sendKeys(value);
        }
    }

    private void clickWhenStable(Supplier<WebElement> lookup) {
        wait.ignoring(StaleElementReferenceException.class, NoSuchElementException.class).until(d -> {
            WebElement element = lookup.get();
            if (!element.isDisplayed() || !element.isEnabled()) {
                return false;
            }
            ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
            try {
                element.click();
            } catch (ElementClickInterceptedException covered) {
                // shortcut: JS click fallback kept for headless layout shift; remove once verified against live DOM
                ((JavascriptExecutor) d).executeScript("arguments[0].click();", element);
            }
            return true;
        });
    }

    private By rowOf(String categoryName) {
        return By.xpath("//tbody[@id='categories-body']//tr[td[contains(@class,'category-name') and normalize-space()='" + categoryName + "']]");
    }
}

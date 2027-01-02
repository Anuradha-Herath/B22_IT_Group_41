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
import org.openqa.selenium.support.ui.WebDriverWait;
import support.ClientProtectedUiContext;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class ClientProtectedUiPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By plantName = By.id("plant-name");
    private final By plantNotFound = By.id("plant-not-found");
    private final By unitPrice = By.id("unit-price");
    private final By availableStock = By.id("available-stock");
    private final By quantity = By.id("quantity");
    private final By quantityError = By.id("quantity-error");
    private final By totalPrice = By.id("total-price");
    private final By purchaseButton = By.cssSelector("#confirm-purchase, button[type='submit']");
    private final By cancelPurchase = By.xpath("//main//*[self::a or self::button][normalize-space()='Cancel']");
    private final By purchaseAlert = By.cssSelector("#page-alert .alert-text");
    private final By outOfStockBanner = By.xpath("//*[normalize-space()='This plant is out of stock']");
    private final By purchasesTable = By.id("purchases-table");
    private final By listSummary = By.id("list-summary");
    private final By nextPageButton = By.cssSelector("#pagination button[aria-label='Next page']");

    public ClientProtectedUiPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void openBuyPlant(String plantId) {
        driver.get(Config.baseUrl() + "/client/plants/" + plantId + "/buy");
        wait.until(d -> buyPageDisplayed() || notFoundDisplayed());
    }

    public void openPurchases() {
        driver.get(Config.baseUrl() + "/client/purchases");
        wait.until(d -> purchasesTableDisplayed() || emptyPurchasesDisplayed());
    }

    public void openPlantDetails(String plantId) {
        driver.get(Config.baseUrl() + "/client/plants/" + plantId);
        wait.until(d -> driver.getCurrentUrl().contains("/client/plants/" + plantId));
    }

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String pageText() {
        return driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ").trim();
    }

    public String plantName() {
        return text(plantName);
    }

    public String unitPrice() {
        return text(unitPrice);
    }

    public String availableStock() {
        return text(availableStock);
    }

    public String quantityValue() {
        return driver.findElement(quantity).getDomProperty("value");
    }

    public void setQuantity(String value) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(quantity));
        input.clear();
        input.sendKeys(value);
        wait.until(d -> input.getDomProperty("value").equals(value));
    }

    public String quantityError() {
        List<WebElement> errors = driver.findElements(quantityError);
        return errors.isEmpty() ? "" : errors.get(0).getText().trim();
    }

    public String totalPrice() {
        return text(totalPrice);
    }

    public void clickConfirmPurchase() {
        clickWhenStable(() -> driver.findElement(purchaseButton));
    }

    public void doubleClickConfirmPurchase() {
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(purchaseButton));
        button.click();
        try {
            List<WebElement> buttons = driver.findElements(purchaseButton);
            if (!buttons.isEmpty() && buttons.get(0).isEnabled()) {
                buttons.get(0).click();
            }
        } catch (StaleElementReferenceException ignored) {
            // The first click already submitted and navigated away.
        }
    }

    public boolean confirmPurchaseEnabled() {
        List<WebElement> buttons = driver.findElements(purchaseButton);
        return !buttons.isEmpty() && buttons.get(0).isEnabled();
    }

    public void clickCancelPurchase() {
        clickWhenStable(() -> driver.findElement(cancelPurchase));
    }

    public String purchaseAlert() {
        List<WebElement> alerts = driver.findElements(purchaseAlert);
        return alerts.isEmpty() ? "" : alerts.get(0).getText().replace("×", "").trim();
    }

    public boolean outOfStockBannerDisplayed() {
        List<WebElement> banners = driver.findElements(outOfStockBanner);
        return !banners.isEmpty() && banners.get(0).isDisplayed();
    }

    public boolean buyPageDisplayed() {
        return isDisplayed(quantity);
    }

    public boolean notFoundDisplayed() {
        return isDisplayed(plantNotFound);
    }

    public boolean backToCatalogDisplayed() {
        return pageText().contains("Back to Catalog");
    }

    public boolean purchasesTableDisplayed() {
        return !driver.findElements(purchasesTable).isEmpty();
    }

    public boolean emptyPurchasesDisplayed() {
        return pageText().contains("You have not made any purchases yet.");
    }

    public boolean browsePlantsDisplayed() {
        return !driver.findElements(By.xpath("//a[normalize-space()='Browse plants' or .//span[normalize-space()='Browse plants']]")).isEmpty();
    }

    public void browsePlants() {
        clickWhenStable(() -> driver.findElement(By.xpath("//a[normalize-space()='Browse plants' or .//span[normalize-space()='Browse plants']]")));
        wait.until(d -> currentPath().equals("/client/plants"));
    }

    private void waitForPurchasesLoaded() {
        wait.until(d -> !d.findElements(By.cssSelector("#purchases-body tr td.purchase-plant a.plant-link")).isEmpty()
                || !d.findElements(By.cssSelector("[data-testid='purchases-empty']")).isEmpty());
    }

    public List<PurchaseRow> purchaseRows() {
        waitForPurchasesLoaded();
        return driver.findElements(By.cssSelector("#purchases-body tr")).stream().map(row -> {
            List<WebElement> cells = row.findElements(By.cssSelector("td"));
            if (cells.size() < 5) {
                throw new IllegalStateException("A My Purchases row has fewer than five columns: " + row.getText());
            }
            WebElement plantLink = cells.get(0).findElement(By.tagName("a"));
            return new PurchaseRow(
                    plantLink.getText().trim(),
                    cells.get(1).getText().trim(),
                    cells.get(2).getText().trim(),
                    cells.get(3).getText().trim(),
                    cells.get(4).getText().trim(),
                    plantLink.getDomAttribute("href"));
        }).toList();
    }

    public String purchasesSummary() {
        return text(listSummary);
    }

    public List<String> purchaseColumnNames() {
        return driver.findElements(By.cssSelector("#purchases-table thead th"))
                .stream().map(e -> e.getText().trim()).toList();
    }

    public void sortPurchasesBy(String column) {
        By sortButton = By.xpath("//table[@id='purchases-table']//thead//th[normalize-space()='" + column
                + "']//button[contains(@class,'sort-link')]");
        wait.until(ExpectedConditions.elementToBeClickable(sortButton));
        String previousUrl = driver.getCurrentUrl();
        clickWhenStable(() -> driver.findElement(sortButton));
        wait.until(d -> !d.getCurrentUrl().equals(previousUrl));
        waitForPurchasesLoaded();
    }

    public void openNextPurchasesPage() {
        clickWhenStable(() -> driver.findElement(nextPageButton));
        wait.until(d -> queryParameter("page").equals("2"));
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public void refresh() {
        driver.navigate().refresh();
        wait.until(d -> purchasesTableDisplayed() || emptyPurchasesDisplayed());
    }

    public void browserBackToPurchases() {
        driver.navigate().back();
        wait.until(d -> currentPath().equals("/client/purchases"));
        wait.until(d -> purchasesTableDisplayed() || emptyPurchasesDisplayed());
    }

    public String headerText() {
        return driver.findElement(By.cssSelector("header.client-navbar")).getText().replaceAll("\\s+", " ").trim();
    }

    public boolean myPurchasesNavIsActive() {
        WebElement link = driver.findElement(By.cssSelector("header.client-navbar [data-testid='header-my-purchases']"));
        String classes = link.getDomAttribute("class");
        return classes != null && classes.contains("active");
    }

    public boolean hasSearchOrFilterControls() {
        return !driver.findElements(By.cssSelector("main input[type='search'], main select")).isEmpty();
    }

    public boolean unitPriceIsSortable() {
        WebElement header = driver.findElement(By.xpath("//table[@id='purchases-table']//thead//th[normalize-space()='Unit Price']"));
        return !header.findElements(By.cssSelector("button, a")).isEmpty();
    }

    public boolean registrationFormDisplayed() {
        return !driver.findElements(By.id("register-form")).isEmpty();
    }

    public void deleteAdminSale(String plantName) {
        clearSession();
        new LoginPage(driver).loginAs(Config.adminUsername(), Config.adminPassword());
        SalesPage sales = new SalesPage(driver);
        sales.open("/admin/sales");
        sales.clickDeleteSaleFor(plantName);
        sales.confirmDeletion();
        wait.until(d -> !sales.saleIsListed(plantName));
    }

    public void clearSession() {
        ((JavascriptExecutor) driver).executeScript("window.localStorage.clear(); window.sessionStorage.clear();");
    }

    public void signInClient(String username, String password) {
        driver.get(Config.baseUrl() + "/client/login");
        new ClientPage(driver).loginAs(username, password);
        wait.until(d -> currentPath().equals("/client/plants"));
    }

    public void openRegistration() {
        driver.get(Config.baseUrl() + "/client/register");
        wait.until(d -> registrationFormDisplayed());
    }

    public void signInDefaultClient() {
        signInClient(Config.clientUsername(), Config.clientPassword());
    }

    public void backToCatalog() {
        clickWhenStable(() -> driver.findElement(By.xpath("//a[normalize-space()='Back to Catalog' or .//span[normalize-space()='Back to Catalog']] | //button[normalize-space()='Back to Catalog']")));
        wait.until(d -> currentPath().equals("/client/plants"));
    }

    public void clickPurchasePlant(String plantName) {
        By row = By.xpath("//tbody[@id='purchases-body']//tr[td[1][normalize-space()='" + plantName + "']]");
        clickWhenStable(() -> driver.findElement(row).findElement(By.tagName("a")));
        wait.until(d -> currentPath().startsWith("/client/plants/"));
    }

    public PurchaseRow purchaseRow(String plantName) {
        return purchaseRows().stream().filter(row -> row.plantName().equals(plantName)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("Purchase row was not found for " + plantName));
    }

    public boolean purchaseIsListed(String plantName) {
        return purchaseRows().stream().anyMatch(row -> row.plantName().equals(plantName));
    }

    public void setQuantityAndSubmit(String value) {
        setQuantity(value);
        clickConfirmPurchase();
    }

    public void settleOnPurchasePage() {
        wait.until(d -> currentPath().equals("/client/purchases"));
        wait.until(d -> purchasesTableDisplayed() || emptyPurchasesDisplayed());
    }

    public void settleOnBuyPage() {
        wait.until(d -> currentPath().matches("/client/plants/[^/]+/buy"));
    }

    public String queryParameter(String name) {
        String query = URI.create(driver.getCurrentUrl()).getRawQuery();
        if (query == null) {
            return "";
        }
        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair[0].equals(name)) {
                return pair.length == 2 ? pair[1] : "";
            }
        }
        return "";
    }

    private String text(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).getText().trim();
    }

    private boolean isDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return !elements.isEmpty() && elements.get(0).isDisplayed();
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
            // The calling step asserts on the last value read.
        }
        return last.get();
    }

    public record PurchaseRow(String plantName, String quantity, String unitPrice, String totalPrice,
                              String purchaseDate, String plantHref) {
    }
}

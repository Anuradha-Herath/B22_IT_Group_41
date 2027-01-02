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

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SalesPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By tableHeaders = By.cssSelector("#sales-table thead th");
    private final By tableRows = By.cssSelector("#sales-body tr");
    private final By listSummary = By.id("list-summary");
    private final By addSaleButton = By.xpath("//main//*[self::a or self::button][contains(normalize-space(),'Sell Plant')]");
    private final By plantSelect = By.id("plantId");
    private final By quantityInput = By.id("quantity");
    private final By plantError = By.id("plantId-error");
    private final By quantityError = By.id("quantity-error");
    private final By saleSummary = By.cssSelector("#sale-summary, #total-summary, .sale-summary");
    private final By breadcrumbLinks = By.cssSelector(".breadcrumb a");
    private final By pageAlert = By.id("page-alert");
    private final By openDialog = By.cssSelector(".modal.show");
    private final By openDialogBox = By.cssSelector(".modal.show .modal-dialog");
    private final By nextPageButton = By.xpath("//ul[contains(@class,'pagination')]//*[self::a or self::button][normalize-space()='Next']");
    private final By sellButton = By.cssSelector("button[type='submit']");
    private final By cancelButton = By.xpath("//main//*[self::a or self::button][normalize-space()='Cancel']");

    public SalesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open(String path) {
        driver.get(Config.baseUrl() + path);
    }

    public void clickSellPlant() {
        clickWhenStable(() -> driver.findElement(addSaleButton));
    }

    public void selectPlant(String plantName) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(plantSelect));
        wait.until(d -> new Select(select).getOptions().stream()
                .anyMatch(option -> option.getText().startsWith(plantName + " (Stock: ")));
        String option = new Select(select).getOptions().stream()
                .map(WebElement::getText)
                .filter(text -> text.startsWith(plantName + " (Stock: "))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Plant is not available in Sell Plant dropdown: " + plantName));
        new Select(select).selectByVisibleText(option);
    }

    public void enterQuantity(String quantity) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
        input.clear();
        input.sendKeys(quantity);
    }

    public void clickSell() {
        clickWhenStable(() -> driver.findElement(sellButton));
    }

    public void clickCancel() {
        clickWhenStable(() -> driver.findElement(cancelButton));
    }

    public void submitSale(String plantName, String quantity) {
        selectPlant(plantName);
        enterQuantity(quantity);
        clickSell();
    }

    public void clickDeleteSaleFor(String plantName) {
        clickWhenStable(() -> driver.findElement(rowOf(plantName)).findElement(By.cssSelector(".btn-delete")));
    }

    public void cancelDeletion() {
        waitForDialogAnimation();
        By cancel = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Cancel']");
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(cancel));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
    }

    public void confirmDeletion() {
        waitForDialogAnimation();
        By confirm = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Delete']");
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(confirm));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
    }

    public void openNextPage() {
        clickWhenStable(() -> driver.findElement(nextPageButton));
    }

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public String pageText() {
        return driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ");
    }

    public List<String> tableColumns() {
        return driver.findElements(tableHeaders).stream().map(e -> e.getText().trim()).toList();
    }

    public List<String> rowSignatures() {
        return driver.findElements(tableRows).stream()
                .map(row -> row.getText().replaceAll("\\s+", " ").trim())
                .toList();
    }

    public List<String> listedPlantNames() {
        return driver.findElements(tableRows).stream()
                .map(row -> row.findElement(By.cssSelector("td:first-child")).getText().trim())
                .toList();
    }

    public int rowCount() {
        return driver.findElements(tableRows).size();
    }

    public String summaryText() {
        return driver.findElement(listSummary).getText().trim();
    }

    public List<String> breadcrumbs() {
        return driver.findElements(breadcrumbLinks).stream().map(element -> element.getText().trim()).toList();
    }

    public String saleRowQuantity(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(2)")).getText().trim();
    }

    public String saleRowTotal(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(3)")).getText().trim();
    }

    public String saleRowDate(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(4)")).getText().trim();
    }

    public String saleRowCustomerBadge(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(5) .badge")).getText().trim();
    }

    public String saleRowCustomerBadgeClass(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(5) .badge")).getDomAttribute("class");
    }

    public String saleRowCustomerBadgeBackground(String plantName) {
        return driver.findElement(rowOf(plantName)).findElement(By.cssSelector("td:nth-child(5) .badge"))
                .getCssValue("background-color");
    }

    public boolean saleIsListed(String plantName) {
        return !driver.findElements(rowOf(plantName)).isEmpty();
    }

    public boolean salesTableDisplayed() {
        return !driver.findElements(By.id("sales-table")).isEmpty();
    }

    public List<String> plantOptions() {
        return new Select(driver.findElement(plantSelect)).getOptions().stream()
                .map(WebElement::getText).map(String::trim).toList();
    }

    public String selectedPlantOption() {
        return new Select(driver.findElement(plantSelect)).getFirstSelectedOption().getText().trim();
    }

    public String quantityValue() {
        return driver.findElement(quantityInput).getDomProperty("value");
    }

    public String fieldError(String field) {
        By locator = switch (field) {
            case "Plant" -> plantError;
            case "Quantity" -> quantityError;
            default -> throw new IllegalArgumentException("Unknown sales form field: " + field);
        };
        return driver.findElement(locator).getText().trim();
    }

    public boolean quantityErrorIsRed() {
        Matcher m = Pattern.compile("(\\d+)[, ]+(\\d+)[, ]+(\\d+)")
                .matcher(driver.findElement(quantityError).getCssValue("color"));
        return m.find() && Integer.parseInt(m.group(1)) > 150
                && Integer.parseInt(m.group(2)) < 100 && Integer.parseInt(m.group(3)) < 100;
    }

    public boolean quantityHasInvalidStyle() {
        WebElement input = driver.findElement(quantityInput);
        return "true".equalsIgnoreCase(input.getDomAttribute("aria-invalid"))
                || String.valueOf(input.getDomAttribute("class")).contains("is-invalid");
    }

    public String totalSummary() {
        return driver.findElement(saleSummary).getText().replaceAll("\\s+", " ").trim();
    }

    public String alertMessage() {
        List<WebElement> alerts = driver.findElements(pageAlert);
        return alerts.isEmpty() ? "" : alerts.get(0).getText().replace("×", "").trim();
    }

    public String dialogText() {
        return driver.findElement(openDialog).getText().replaceAll("\\s+", " ").trim();
    }

    public boolean dialogVisible() {
        return !driver.findElements(openDialog).isEmpty();
    }

    public boolean formDisplayed() {
        return !driver.findElements(plantSelect).isEmpty() && driver.findElement(plantSelect).isDisplayed();
    }

    public boolean buttonDisplayed(String text) {
        By button = By.xpath("//main//*[self::a or self::button][normalize-space()='" + text + "']");
        return !driver.findElements(button).isEmpty() && driver.findElement(button).isDisplayed();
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

    private void waitForDialogAnimation() {
        wait.until(d -> "1".equals(d.findElement(openDialog).getCssValue("opacity")));
        wait.until(d -> {
            String transform = d.findElement(openDialogBox).getCssValue("transform");
            return transform.equals("none") || transform.equals("matrix(1, 0, 0, 1, 0, 0)");
        });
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

    private By rowOf(String plantName) {
        return By.xpath("//tbody[@id='sales-body']//tr[td[1][normalize-space()='" + plantName + "']]");
    }
}

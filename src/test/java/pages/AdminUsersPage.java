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

/**
 * Page Object for the Admin User Management page (/admin/users, SRS v2.2 section 6.6).
 * Locators stay private, explicit waits live here, and zero assertions live in this class.
 */
public class AdminUsersPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By usersTable = By.id("users-table");
    private final By tableHeaders = By.cssSelector("#users-table thead th");
    private final By usernameCells = By.cssSelector("#users-body .user-username");
    private final By registeredCells = By.cssSelector("#users-body .user-registered");
    private final By statusBadges = By.cssSelector("#users-body .user-status .badge");
    private final By editOrDeleteButtons = By.cssSelector("#users-body .btn-edit, #users-body .btn-delete");
    private final By emptyCell = By.cssSelector("[data-testid='users-empty']");
    private final By searchInput = By.id("search");
    private final By statusSelect = By.id("status");
    private final By searchButton = By.cssSelector("[data-testid='user-search-button']");
    private final By resetButton = By.id("reset-filters");
    private final By listSummary = By.id("list-summary");
    private final By paginationBar = By.cssSelector("#pagination .pagination");
    private final By nextButton = By.xpath("//nav[@id='pagination']//button[normalize-space()='Next']");
    private final By pageAlertText = By.cssSelector("#page-alert .alert-text");

    private final By modalRoot = By.id("confirm-dialog");
    private final By openDialog = By.cssSelector("#confirm-dialog.show");
    private final By openDialogBox = By.cssSelector("#confirm-dialog.show .modal-dialog");
    private final By dialogTitle = By.cssSelector("#confirm-dialog.show #confirm-title");
    private final By dialogMessage = By.cssSelector("#confirm-dialog.show [data-testid='confirm-message']");
    private final By dialogConfirmButton = By.cssSelector("#confirm-dialog.show [data-testid='confirm-ok']");
    private final By dialogCancelButton = By.cssSelector("#confirm-dialog.show [data-testid='confirm-cancel']");

    private final Map<String, String> sortKeyByColumn = Map.of(
            "Username", "username",
            "Registered Date", "registeredDate"
    );

    public AdminUsersPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    // ------------------------------------------------------------------ navigation & filter actions

    public void open() {
        driver.get(Config.baseUrl() + "/admin/users");
    }

    public void searchFor(String query) {
        waitUntilTableLoaded();
        type(searchInput, query);
        clickWhenStable(() -> driver.findElement(searchButton));
    }

    public void searchByPressingEnter(String query) {
        waitUntilTableLoaded();
        type(searchInput, query);
        driver.findElement(searchInput).sendKeys(Keys.ENTER);
    }

    public void selectStatusFilter(String optionText) {
        waitUntilTableLoaded();
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(statusSelect));
        new Select(select).selectByVisibleText(optionText);
    }

    public void clickReset() {
        waitUntilTableLoaded();
        clickWhenStable(() -> driver.findElement(resetButton));
    }

    public void clickColumnSort(String columnLabel) {
        waitUntilTableLoaded();
        String sortKey = sortKeyByColumn.get(columnLabel);
        if (sortKey == null) {
            throw new IllegalArgumentException("Column is not configured as sortable: " + columnLabel);
        }
        By sortButton = By.cssSelector("#users-table thead th[data-sort='" + sortKey + "'] .sort-link");
        clickWhenStable(() -> driver.findElement(sortButton));
    }

    public void openNextPage() {
        clickWhenStable(() -> driver.findElement(nextButton));
    }

    // ------------------------------------------------------------------ user status actions & dialog

    public void clickDeactivateOn(String username) {
        waitUntilTableLoaded();
        clickWhenStable(() -> driver.findElement(rowOf(username)).findElement(By.cssSelector(".btn-deactivate")));
    }

    public void clickActivateOn(String username) {
        waitUntilTableLoaded();
        clickWhenStable(() -> driver.findElement(rowOf(username)).findElement(By.cssSelector(".btn-activate")));
    }

    public void confirmDeactivation() {
        waitForModalReady();
        installFetchTracker();
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(dialogConfirmButton));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
        waitForModalHiddenAndNetworkIdle();
    }

    public void cancelDeactivation() {
        waitForModalReady();
        installFetchTracker();
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(dialogCancelButton));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
        waitForModalHiddenAndNetworkIdle();
    }

    // ------------------------------------------------------------------ readers

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    public boolean usersTableDisplayed() {
        List<WebElement> tables = driver.findElements(usersTable);
        return !tables.isEmpty() && tables.get(0).isDisplayed();
    }

    public List<String> tableColumns() {
        return driver.findElements(tableHeaders).stream()
                .map(th -> th.getText().trim())
                .toList();
    }

    public List<String> listedUsernames() {
        return driver.findElements(usernameCells).stream()
                .map(e -> e.getText().trim())
                .toList();
    }

    public int dataRowCount() {
        return driver.findElements(usernameCells).size();
    }

    public String emptyStateText() {
        List<WebElement> cells = driver.findElements(emptyCell);
        return cells.isEmpty() ? "" : cells.get(0).getText().trim();
    }

    public String summaryText() {
        return driver.findElement(listSummary).getText().trim();
    }

    public boolean paginationVisible() {
        List<WebElement> bars = driver.findElements(paginationBar);
        return !bars.isEmpty() && bars.get(0).isDisplayed();
    }

    public String searchPlaceholder() {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        return input.getDomAttribute("placeholder");
    }

    public String searchInputValue() {
        return driver.findElement(searchInput).getDomProperty("value");
    }

    public String selectedStatusFilter() {
        return new Select(driver.findElement(statusSelect)).getFirstSelectedOption().getText().trim();
    }

    public List<String> listedRegisteredDates() {
        return driver.findElements(registeredCells).stream()
                .map(e -> e.getText().trim())
                .toList();
    }

    public String rowRegisteredDateText(String username) {
        return driver.findElement(rowOf(username)).findElement(By.cssSelector(".user-registered")).getText().trim();
    }

    public String rowRegisteredIsoInstant(String username) {
        return driver.findElement(rowOf(username)).findElement(By.cssSelector(".user-registered")).getDomAttribute("title");
    }

    public boolean allBadgesUseExpectedColors() {
        List<WebElement> badges = driver.findElements(statusBadges);
        if (badges.isEmpty()) {
            return false;
        }
        for (WebElement badge : badges) {
            String text = badge.getText().trim();
            String cls = String.valueOf(badge.getDomAttribute("class"));
            boolean validActive = "Active".equals(text) && cls.contains("text-bg-success");
            boolean validInactive = "Inactive".equals(text) && cls.contains("text-bg-secondary");
            if (!validActive && !validInactive) {
                return false;
            }
        }
        return true;
    }

    public boolean anyRowHasEditOrDeleteAction() {
        return !driver.findElements(editOrDeleteButtons).isEmpty();
    }

    public String rowStatusBadgeText(String username) {
        return driver.findElement(rowOf(username)).findElement(By.cssSelector(".user-status .badge")).getText().trim();
    }

    public String rowStatusBadgeColor(String username) {
        String cls = String.valueOf(driver.findElement(rowOf(username))
                .findElement(By.cssSelector(".user-status .badge")).getDomAttribute("class"));
        if (cls.contains("text-bg-success")) {
            return "green";
        }
        if (cls.contains("text-bg-secondary")) {
            return "grey";
        }
        return cls;
    }

    public String rowActionText(String username) {
        return driver.findElement(rowOf(username)).findElement(By.cssSelector("td:last-child button")).getText().trim();
    }

    public boolean columnHasSortButton(String columnLabel) {
        for (WebElement th : driver.findElements(tableHeaders)) {
            if (columnLabel.equals(th.getText().trim())) {
                return !th.findElements(By.cssSelector(".sort-link")).isEmpty();
            }
        }
        return false;
    }

    public boolean columnShowsSortDirection(String columnLabel, String direction) {
        String sortKey = sortKeyByColumn.get(columnLabel);
        if (sortKey == null) {
            return false;
        }
        WebElement th = driver.findElement(By.cssSelector("#users-table thead th[data-sort='" + sortKey + "']"));
        String ariaSort = String.valueOf(th.getDomAttribute("aria-sort"));
        String iconClass = String.valueOf(th.findElement(By.cssSelector(".sort-icon")).getDomAttribute("class"));
        if ("ascending".equalsIgnoreCase(direction) || "asc".equalsIgnoreCase(direction)) {
            return "ascending".equals(ariaSort) && iconClass.contains("bi-arrow-up");
        }
        return "descending".equals(ariaSort) && iconClass.contains("bi-arrow-down");
    }

    public boolean dialogVisible() {
        List<WebElement> dialogs = driver.findElements(modalRoot);
        return !dialogs.isEmpty() && dialogs.get(0).isDisplayed();
    }

    public String dialogTitleText() {
        return driver.findElement(dialogTitle).getText().trim();
    }

    public String dialogMessageText() {
        return driver.findElement(dialogMessage).getText().trim();
    }

    public boolean dialogShowsCancelAndDeactivateButtons() {
        List<WebElement> cancel = driver.findElements(dialogCancelButton);
        List<WebElement> ok = driver.findElements(dialogConfirmButton);
        return !cancel.isEmpty() && "Cancel".equals(cancel.get(0).getText().trim())
                && !ok.isEmpty() && "Deactivate".equals(ok.get(0).getText().trim());
    }

    public String alertMessage() {
        String msg = settle(() -> {
            List<WebElement> els = driver.findElements(pageAlertText);
            return els.isEmpty() ? "" : els.get(0).getText().trim();
        }, s -> !s.isEmpty());
        return msg == null ? "" : msg;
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

    private void waitUntilTableLoaded() {
        By tbody = By.id("users-body");
        wait.until(d -> {
            List<WebElement> body = d.findElements(tbody);
            return !body.isEmpty() && !"Loading…".equals(body.get(0).getText().trim());
        });
    }

    private void waitForModalReady() {
        wait.until(d -> "1".equals(d.findElement(openDialog).getCssValue("opacity")));
        wait.until(d -> {
            String transform = d.findElement(openDialogBox).getCssValue("transform");
            return "none".equals(transform) || "matrix(1, 0, 0, 1, 0, 0)".equals(transform);
        });
    }

    private void installFetchTracker() {
        ((JavascriptExecutor) driver).executeScript(
                "if (!window.__qaFetchTracked) {"
                + "  window.__qaFetchTracked = true;"
                + "  window.__qaPendingFetches = 0;"
                + "  const orig = window.fetch.bind(window);"
                + "  window.fetch = (...args) => {"
                + "    window.__qaPendingFetches++;"
                + "    return orig(...args).finally(() => { window.__qaPendingFetches--; });"
                + "  };"
                + "}"
        );
    }

    private void waitForModalHiddenAndNetworkIdle() {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(modalRoot));
        ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];"
                + "requestAnimationFrame(() => requestAnimationFrame(done));"
        );
        wait.until(d -> Long.valueOf(0L).equals(
                ((JavascriptExecutor) d).executeScript("return window.__qaPendingFetches || 0;")));
    }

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
            ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
            try {
                element.click();
            } catch (ElementClickInterceptedException covered) {
                ((JavascriptExecutor) d).executeScript("arguments[0].click();", element);
            }
            return true;
        });
    }

    private By rowOf(String username) {
        return By.xpath("//tbody[@id='users-body']//tr[td[contains(@class,'user-username') and normalize-space()='" + username + "']]");
    }
}

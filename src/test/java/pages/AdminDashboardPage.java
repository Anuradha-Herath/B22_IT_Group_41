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
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Page Object for the Admin Dashboard (/admin/dashboard, SRS v2.2 section 6.2).
 * Locators stay private, explicit waits live here, and zero assertions live in this class.
 */
public class AdminDashboardPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By cardTitles = By.cssSelector("#dashboard-cards .card-title");
    private final By viewUsersLink = By.cssSelector("[data-testid='dashboard-link-users']");

    private final Map<String, By> statLocators = Map.of(
            "Main categories", By.cssSelector("[data-testid='dashboard-main-categories']"),
            "Sub-categories", By.cssSelector("[data-testid='dashboard-sub-categories']"),
            "Total plants", By.cssSelector("[data-testid='dashboard-total-plants']"),
            "Low stock", By.cssSelector("[data-testid='dashboard-low-stock']"),
            "Total sales", By.cssSelector("[data-testid='dashboard-total-sales']"),
            "Total revenue", By.cssSelector("[data-testid='dashboard-total-revenue']"),
            "Total users", By.cssSelector("[data-testid='dashboard-total-users']"),
            "Active users", By.cssSelector("[data-testid='dashboard-active-users']"),
            "Inactive users", By.cssSelector("[data-testid='dashboard-inactive-users']")
    );

    public AdminDashboardPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open() {
        driver.get(Config.baseUrl() + "/admin/dashboard");
    }

    public void clickViewUsers() {
        clickWhenStable(() -> driver.findElement(viewUsersLink));
    }

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public List<String> summaryCardTitles() {
        return driver.findElements(cardTitles).stream()
                .map(e -> e.getText().trim())
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /** Reads a summary stat once it finishes loading (no longer showing the placeholder ellipsis). */
    public String statValue(String statLabel) {
        By locator = statLocators.get(statLabel);
        if (locator == null) {
            throw new IllegalArgumentException("Unknown dashboard stat label: " + statLabel);
        }
        return settle(
                () -> driver.findElement(locator).getText().trim(),
                val -> !val.isEmpty() && !"…".equals(val)
        );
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
}

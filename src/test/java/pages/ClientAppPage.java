package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Page Object for Client App login (/client/login) and My Purchases (/client/purchases)
 * used to verify cross-application session invalidation and reactivation effects (SRS 3.5 and 6.6.4).
 * Locators stay private, explicit waits live here, and zero assertions live in this class.
 */
public class ClientAppPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By usernameInput = By.id("username");
    private final By passwordInput = By.id("password");
    private final By loginSubmit = By.id("login-submit");
    private final By pageAlertText = By.cssSelector("#page-alert .alert-text");
    private final By purchasedPlantLinks = By.cssSelector("#purchases-body .purchase-plant .plant-link");

    public ClientAppPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void openLogin() {
        driver.get(Config.baseUrl() + "/client/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(usernameInput));
    }

    public void loginAsClient(String username, String password) {
        openLogin();
        submitLoginForm(username, password);
        wait.until(d -> !currentPath().equals("/client/login"));
    }

    public void submitLoginForm(String username, String password) {
        WebElement userField = wait.until(ExpectedConditions.visibilityOfElementLocated(usernameInput));
        userField.clear();
        userField.sendKeys(username);
        WebElement passField = driver.findElement(passwordInput);
        passField.clear();
        passField.sendKeys(password);
        driver.findElement(loginSubmit).click();
    }

    public void openPurchases() {
        driver.get(Config.baseUrl() + "/client/purchases");
    }

    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String alertMessage() {
        String text = settle(() -> {
            List<WebElement> els = driver.findElements(pageAlertText);
            return els.isEmpty() ? "" : els.get(0).getText().trim();
        }, s -> !s.isEmpty());
        return text == null ? "" : text;
    }

    public List<String> listedPurchasedPlants() {
        return driver.findElements(purchasedPlantLinks).stream()
                .map(e -> e.getText().trim())
                .toList();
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
}

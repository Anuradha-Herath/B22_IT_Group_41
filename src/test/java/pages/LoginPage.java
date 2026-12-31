package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class LoginPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    // shortcut: login selectors are placeholders, verify against the live Admin login DOM before writing full UI tests
    private final By usernameInput = By.cssSelector("input[type=text]");
    private final By passwordInput = By.cssSelector("input[type=password]");
    private final By submitButton = By.cssSelector("button[type=submit]");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open() {
        driver.get(Config.baseUrl() + "/admin/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(usernameInput));
    }

    public void loginAs(String username, String password) {
        open();
        driver.findElement(usernameInput).sendKeys(username);
        driver.findElement(passwordInput).sendKeys(password);
        driver.findElement(submitButton).click();
        wait.until(ExpectedConditions.urlContains("/admin/dashboard"));
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}

package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class CategoryPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    // shortcut: page-alert locator is a placeholder, verify against the live Categories DOM before writing full UI tests
    private final By pageAlert = By.cssSelector("[data-testid='page-alert']");

    public CategoryPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    public void open() {
        driver.get(Config.baseUrl() + "/admin/categories");
    }

    public String getAlertMessage() {
        String text = wait.until(ExpectedConditions.visibilityOfElementLocated(pageAlert)).getText();
        return text.replace("×", "").trim();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}

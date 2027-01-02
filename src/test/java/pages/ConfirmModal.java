package pages;

import config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Shared Page Object for the Admin App's Bootstrap delete confirmation modal. */
public class ConfirmModal {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By openDialog = By.cssSelector(".modal.show");
    private final By openDialogBox = By.cssSelector(".modal.show .modal-dialog");
    private final By deleteButton = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Delete']");

    public ConfirmModal(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.timeoutSeconds()));
    }

    /** Clicks Delete once the modal open animation has finished (a click during the animation is ignored). */
    public void confirmDeletion() {
        wait.until(d -> "1".equals(d.findElement(openDialog).getCssValue("opacity")));
        wait.until(d -> {
            String transform = d.findElement(openDialogBox).getCssValue("transform");
            return transform.equals("none") || transform.equals("matrix(1, 0, 0, 1, 0, 0)");
        });
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(deleteButton));
        // shortcut: JS click used to avoid Bootstrap modal backdrop race; replace with button.click() once verified against live DOM
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
    }
}

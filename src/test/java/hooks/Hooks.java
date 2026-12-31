package hooks;

import api.CategoryApi;
import config.Config;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import support.TestContext;

public class Hooks {
    private final TestContext ctx;

    public Hooks(TestContext ctx) {
        this.ctx = ctx;
    }

    @Before("@ui")
    public void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        if (Config.isHeadless()) {
            options.addArguments("--headless=new", "--window-size=1280,800");
        }
        ctx.driver = new ChromeDriver(options);
        if (!Config.isHeadless()) {
            ctx.driver.manage().window().maximize();
        }
    }

    @After
    public void cleanCreatedCategories() {
        if (ctx.token == null) return;
        // LIFO order ensures sub-categories are deleted before their parent categories.
        while (!ctx.createdCategoryIds.isEmpty()) {
            CategoryApi.deleteCategory(ctx.token, ctx.createdCategoryIds.pop());
        }
    }

    @After("@ui")
    public void closeBrowser(Scenario scenario) {
        if (ctx.driver == null) return;
        if (scenario.isFailed()) {
            byte[] screenshot = ((TakesScreenshot) ctx.driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "failure");
        }
        ctx.driver.quit();
    }
}

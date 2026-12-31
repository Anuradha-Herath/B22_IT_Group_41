package support;

import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.ArrayDeque;
import java.util.Deque;

public class TestContext {
    public String token;
    public Response response;
    public WebDriver driver;
    public final Deque<String> createdCategoryIds = new ArrayDeque<>();
}

package support;

import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public class TestContext {
    public String token;
    public String clientToken;
    public Response response;
    public WebDriver driver;
    public final Deque<String> createdCategoryIds = new ArrayDeque<>();
    public final Map<String, String> namedCategoryIds = new HashMap<>();
}

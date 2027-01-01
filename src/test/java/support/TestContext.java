package support;

import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class TestContext {
    public String token;
    public String clientToken;
    public String cleanupToken;
    public Response response;
    public WebDriver driver;
    public final Deque<String> createdCategoryIds = new ArrayDeque<>();
    public final Map<String, String> namedCategoryIds = new HashMap<>();
    public final Set<String> existingCategoryIds = new HashSet<>();
    public final Set<String> existingPlantIds = new HashSet<>();
}

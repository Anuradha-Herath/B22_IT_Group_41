package support;

import api.CategoryApi;
import api.PlantApi;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Per-scenario state of the Plant Management module (PicoContainer creates one instance per scenario).
 * The shared TestContext keeps the admin token, the response, the driver and the created categories.
 */
public class PlantContext {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\[(plant|category) ([^\\]]+)\\]");

    /** Admin token used by hooks and look-ups, so cleanup works even when a scenario never logs in. */
    public String setupToken;
    public String clientToken;

    public final Map<String, String> plantIds = new HashMap<>();
    public final Map<String, String> categoryIds = new HashMap<>();

    /** Records that existed before the scenario started; everything else is removed in the @After hook. */
    public final Set<String> existingPlants = new HashSet<>();
    public final Set<String> existingSales = new HashSet<>();

    /** Replaces [plant NAME] and [category NAME] by the record id, so feature files never contain database ids. */
    public String resolve(String text) {
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String id = m.group(1).equals("plant") ? plantId(m.group(2)) : categoryId(m.group(2));
            m.appendReplacement(out, Matcher.quoteReplacement(id));
        }
        m.appendTail(out);
        return out.toString();
    }

    private String plantId(String name) {
        if (plantIds.containsKey(name)) {
            return plantIds.get(name);
        }
        return findId(PlantApi.getPlants(setupToken, "size=100&search=" + name).jsonPath().getList("data.content"), name);
    }

    private String categoryId(String name) {
        if (categoryIds.containsKey(name)) {
            return categoryIds.get(name);
        }
        return findId(CategoryApi.getCategories(setupToken, "size=100&search=" + name).jsonPath().getList("data.content"), name);
    }

    private String findId(List<Map<String, Object>> rows, String name) {
        for (Map<String, Object> row : rows) {
            if (name.equalsIgnoreCase(String.valueOf(row.get("name")))) {
                return String.valueOf(row.get("id"));
            }
        }
        return "0";
    }
}

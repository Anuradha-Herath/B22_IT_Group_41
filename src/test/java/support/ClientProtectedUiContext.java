package support;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ClientProtectedUiContext {
    public final String runId = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    public final Map<String, PlantFixture> plants = new LinkedHashMap<>();
    public final List<String> categoryIds = new ArrayList<>();
    public final Set<String> purchaseIds = new LinkedHashSet<>();
    public final Map<String, String> clientTokens = new LinkedHashMap<>();
    public final Map<String, String> purchaseDatesByPlant = new LinkedHashMap<>();
    public final Map<String, Integer> purchaseQuantitiesByPlant = new LinkedHashMap<>();

    public String setupToken;
    public String mainCategoryId;
    public String subCategoryId;
    public String mainCategoryName;
    public String subCategoryName;
    public String defaultClientToken;
    public String secondClientUsername;
    public String secondClientPassword;
    public String secondClientToken;
    public String initialQuantity;
    public String initialTotal;

    public PlantFixture plant(String alias) {
        PlantFixture fixture = plants.get(alias);
        if (fixture == null) {
            throw new IllegalStateException("No M6 UI plant was registered for alias: " + alias);
        }
        return fixture;
    }

    public record PlantFixture(String id, String name, String price, int initialStock) {
    }
}

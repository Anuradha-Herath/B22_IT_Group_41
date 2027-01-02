package support;

import api.PlantApi;
import api.SalesApi;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SalesApiContext {
    public String setupToken;
    public final Map<String, String> plantIds = new HashMap<>();
    public final Map<String, String> categoryIds = new HashMap<>();
    public final Map<String, String> saleIds = new HashMap<>();
    public final Set<String> existingPlantIds = new HashSet<>();
    public final Set<String> existingSaleIds = new HashSet<>();

    public String plantId(String name) {
        String id = plantIds.get(name);
        if (id == null) {
            throw new IllegalStateException("Plant fixture is not available in this scenario: " + name);
        }
        return id;
    }

    public String saleId(String plantName) {
        String id = saleIds.get(plantName);
        if (id == null) {
            throw new IllegalStateException("Sale fixture is not available in this scenario: " + plantName);
        }
        return id;
    }
}

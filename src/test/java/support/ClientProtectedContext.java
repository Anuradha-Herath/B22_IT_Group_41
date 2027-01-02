package support;

import io.restassured.response.Response;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ClientProtectedContext {
    public final String runId = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    public final Map<String, String> plantIds = new HashMap<>();
    public final Map<String, String> plantNames = new HashMap<>();
    public final Set<String> saleIds = new HashSet<>();

    public String setupToken;
    public String secondClientToken;
    public Response buyInfoResponse;
    public Response purchaseListResponse;
    public Response accountResponse;

    public String plantId(String alias) {
        String id = plantIds.get(alias);
        if (id == null) {
            throw new IllegalStateException("No M6 test plant was registered for alias: " + alias);
        }
        return id;
    }

    public String plantName(String alias) {
        String name = plantNames.get(alias);
        if (name == null) {
            throw new IllegalStateException("No M6 test plant was registered for alias: " + alias);
        }
        return name;
    }
}

package support;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class PayloadLoader {

    public static String load(String resourcePath, Map<String, String> values) {
        try (InputStream in = PayloadLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Payload not found: " + resourcePath);
            }
            String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (Map.Entry<String, String> entry : values.entrySet()) {
                body = body.replace("{{" + entry.getKey() + "}}", entry.getValue());
            }
            return body;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read payload: " + resourcePath, e);
        }
    }
}

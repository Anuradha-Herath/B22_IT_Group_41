package support;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Loads a JSON request body template from src/test/resources/payloads and fills in its {{placeholders}}. */
public final class Payloads {

    private Payloads() { }

    public static String load(String fileName, Map<String, String> values) {
        try (InputStream in = Payloads.class.getClassLoader().getResourceAsStream("payloads/" + fileName)) {
            if (in == null) {
                throw new IllegalArgumentException("Payload template not found: payloads/" + fileName);
            }
            String body = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
            for (Map.Entry<String, String> value : values.entrySet()) {
                body = body.replace("{{" + value.getKey() + "}}", value.getValue());
            }
            return body;
        } catch (IOException e) {
            throw new IllegalStateException("Could not read payload " + fileName, e);
        }
    }
}

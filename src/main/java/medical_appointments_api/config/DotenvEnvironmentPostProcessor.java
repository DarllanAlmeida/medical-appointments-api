package medical_appointments_api.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads a .env file from the working directory, if present, as the lowest-priority property
 * source: a real environment variable (or any other configured source) always wins over it. Local
 * development convenience only — in any environment where the actual variables are exported (CI,
 * production), there is no .env file and this class does nothing.
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "dotenv";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {

        Path dotenvPath = Path.of(".env");

        if (!Files.isRegularFile(dotenvPath)) {
            return;
        }

        try {
            Map<String, Object> values = parse(Files.readAllLines(dotenvPath, StandardCharsets.UTF_8));
            if (!values.isEmpty()) {
                environment.getPropertySources().addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, values));
            }
        } catch (IOException e) {
            // .env is a local-dev convenience; a read failure here must never stop the
            // application from starting the way a real configuration error would.
        }
    }

    private Map<String, Object> parse(List<String> lines) {
        Map<String, Object> values = new LinkedHashMap<>();

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }

            int separatorIndex = trimmed.indexOf('=');
            if (separatorIndex <= 0) {
                continue;
            }

            String key = trimmed.substring(0, separatorIndex).trim();
            String value = stripQuotes(trimmed.substring(separatorIndex + 1).trim());

            values.put(key, value);
        }

        return values;
    }

    private String stripQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}

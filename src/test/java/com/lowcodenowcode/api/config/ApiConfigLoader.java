package com.lowcodenowcode.api.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowcodenowcode.api.config.exception.ApiConfigException;
import com.lowcodenowcode.api.config.exception.ApiRequestNotFoundException;
import com.lowcodenowcode.api.config.model.ApiRequestCatalog;
import com.lowcodenowcode.api.config.model.ApiRequestDefinition;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ApiConfigLoader {
    private static final String DEFAULT_CONFIG_FILE = "config/api-requests.json";
    private static final String CONFIG_FILES_PROPERTY = "api.config.files";
    private static final String CONFIG_FILE_PROPERTY = "api.config.file";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<String> configFiles;

    public ApiConfigLoader() {
        this.configFiles = resolveConfigFilesFromSystemProperties();
    }

    public ApiConfigLoader(List<String> configFiles) {
        if (configFiles == null || configFiles.isEmpty()) {
            throw new ApiConfigException("At least one API config file must be provided");
        }
        this.configFiles = List.copyOf(configFiles);
    }

    public ApiRequestDefinition load(String requestKey) {
        Map<String, ApiRequestDefinition> requests = loadAll();
        ApiRequestDefinition request = requests.get(requestKey);
        if (request == null) {
            throw new ApiRequestNotFoundException(requestKey);
        }
        return request;
    }

    private Map<String, ApiRequestDefinition> loadAll() {
        Map<String, ApiRequestDefinition> requests = new LinkedHashMap<>();

        for (String configFile : configFiles) {
            ApiRequestCatalog catalog = readConfigFile(configFile);
            for (Map.Entry<String, ApiRequestDefinition> entry : catalog.getRequests().entrySet()) {
                if (requests.containsKey(entry.getKey())) {
                    throw new ApiConfigException("Duplicate API request key found across config files: " + entry.getKey());
                }
                requests.put(entry.getKey(), entry.getValue());
            }
        }

        return requests;
    }

    private ApiRequestCatalog readConfigFile(String configFile) {
        try (InputStream inputStream = openConfigFile(configFile)) {
            return objectMapper.readValue(inputStream, ApiRequestCatalog.class);
        } catch (JsonProcessingException exception) {
            // Jackson reaches this path when the file exists but is not valid JSON or does not match the schema.
            throw new ApiConfigException("Malformed API config JSON in file: " + configFile, exception);
        } catch (IOException exception) {
            // IO failures are kept separate from malformed JSON so configuration issues are easier to diagnose.
            throw new ApiConfigException("Unable to read API config file: " + configFile, exception);
        }
    }

    private InputStream openConfigFile(String configFile) throws IOException {
        Path fileSystemPath = Path.of(configFile);
        if (Files.exists(fileSystemPath)) {
            return new FileInputStream(fileSystemPath.toFile());
        }

        InputStream classpathResource = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(configFile);

        if (classpathResource == null) {
            throw new ApiConfigException("API config file not found on filesystem or test classpath: " + configFile);
        }
        return classpathResource;
    }

    private List<String> resolveConfigFilesFromSystemProperties() {
        String configFilesProperty = System.getProperty(CONFIG_FILES_PROPERTY);
        if (configFilesProperty != null && !configFilesProperty.isBlank()) {
            return Arrays.stream(configFilesProperty.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isBlank())
                    .toList();
        }

        return List.of(System.getProperty(CONFIG_FILE_PROPERTY, DEFAULT_CONFIG_FILE));
    }
}

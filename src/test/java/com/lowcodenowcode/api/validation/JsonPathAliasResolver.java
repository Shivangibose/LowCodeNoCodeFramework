package com.lowcodenowcode.api.validation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.lowcodenowcode.api.config.exception.ApiConfigException;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class JsonPathAliasResolver {
    private static final String DEFAULT_ALIAS_FILE = "config/jsonkey.yml";
    private static final String ALIAS_FILE_PROPERTY = "api.jsonkey.file";

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
    private final Map<String, String> aliases;

    public JsonPathAliasResolver() {
        this(System.getProperty(ALIAS_FILE_PROPERTY, DEFAULT_ALIAS_FILE));
    }

    public JsonPathAliasResolver(String aliasFile) {
        this.aliases = loadAliases(aliasFile);
    }

    public JsonPathAliasResolver(Map<String, String> aliases) {
        this.aliases = normalizeAliases(aliases);
    }

    public String resolve(String fieldPath) {
        if (fieldPath == null || fieldPath.isBlank()) {
            throw new IllegalArgumentException("Response JSON path cannot be blank");
        }

        String trimmedFieldPath = fieldPath.trim();
        if (!trimmedFieldPath.startsWith("$")) {
            return trimmedFieldPath;
        }

        String resolvedPath = aliases.get(trimmedFieldPath);
        if (resolvedPath == null) {
            throw new IllegalArgumentException("No JSON path alias found for: " + trimmedFieldPath);
        }
        return resolvedPath;
    }

    private Map<String, String> loadAliases(String aliasFile) {
        try (InputStream inputStream = openAliasFile(aliasFile)) {
            Map<String, String> loadedAliases = yamlMapper.readValue(inputStream, new TypeReference<>() {
            });
            return normalizeAliases(loadedAliases);
        } catch (JsonProcessingException exception) {
            // Jackson reaches this path when jsonkey.yml exists but is malformed or has invalid scalar values.
            throw new ApiConfigException("Malformed JSON path alias YAML in file: " + aliasFile, exception);
        } catch (IOException exception) {
            throw new ApiConfigException("Unable to read JSON path alias file: " + aliasFile, exception);
        }
    }

    private InputStream openAliasFile(String aliasFile) throws IOException {
        Path fileSystemPath = Path.of(aliasFile);
        if (Files.exists(fileSystemPath)) {
            return new FileInputStream(fileSystemPath.toFile());
        }

        InputStream classpathResource = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(aliasFile);

        if (classpathResource == null) {
            throw new ApiConfigException("JSON path alias file not found on filesystem or test classpath: " + aliasFile);
        }
        return classpathResource;
    }

    private Map<String, String> normalizeAliases(Map<String, String> rawAliases) {
        Map<String, String> normalizedAliases = new LinkedHashMap<>();
        if (rawAliases == null) {
            return normalizedAliases;
        }

        rawAliases.forEach((alias, jsonPath) -> {
            if (alias == null || alias.isBlank()) {
                throw new ApiConfigException("JSON path alias key cannot be blank");
            }
            if (!alias.startsWith("$")) {
                throw new ApiConfigException("JSON path alias must start with '$': " + alias);
            }
            if (jsonPath == null || jsonPath.isBlank()) {
                throw new ApiConfigException("JSON path alias value cannot be blank for: " + alias);
            }
            normalizedAliases.put(alias.trim(), jsonPath.trim());
        });
        return Map.copyOf(normalizedAliases);
    }
}

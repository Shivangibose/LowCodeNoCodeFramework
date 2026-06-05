package com.lowcodenowcode.api.execution;

import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApiExecutor {
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([^}]+)}");

    public Response execute(ApiRequestDefinition requestDefinition) {
        RequestSpecification request = RestAssured
                .given()
                .relaxedHTTPSValidation()
                .baseUri(required(requestDefinition.getBaseUrl(), "baseUrl"))
                .basePath(required(requestDefinition.getEndpoint(), "endpoint"))
                .headers(resolvePlaceholders(requestDefinition.getHeaders()))
                .pathParams(requestDefinition.getPathParams())
                .queryParams(requestDefinition.getQueryParams());

        // Request bodies are optional. When present, the schema treats them as JSON payloads.
        if (requestDefinition.getBody() != null && !requestDefinition.getBody().isNull()) {
            request.contentType(ContentType.JSON).body(requestDefinition.getBody().toString());
        }

        return send(request, required(requestDefinition.getMethod(), "method").toUpperCase());
    }

    private Response send(RequestSpecification request, String method) {
        return switch (method) {
            case "GET" -> request.get();
            case "POST" -> request.post();
            case "PUT" -> request.put();
            case "PATCH" -> request.patch();
            case "DELETE" -> request.delete();
            default -> throw new IllegalArgumentException("Unsupported HTTP method in API config: " + method);
        };
    }

    private Map<String, Object> resolvePlaceholders(Map<String, Object> values) {
        Map<String, Object> resolvedValues = new LinkedHashMap<>();
        values.forEach((key, value) -> resolvedValues.put(key, resolvePlaceholders(value)));
        return resolvedValues;
    }

    private Object resolvePlaceholders(Object value) {
        if (!(value instanceof String text)) {
            return value;
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(text);
        StringBuilder resolved = new StringBuilder();
        while (matcher.find()) {
            String variableName = matcher.group(1);
            String variableValue = System.getProperty(variableName, System.getenv(variableName));
            if (variableValue == null) {
                throw new IllegalArgumentException("No system property or environment variable found for placeholder: " + variableName);
            }
            matcher.appendReplacement(resolved, Matcher.quoteReplacement(variableValue));
        }
        matcher.appendTail(resolved);
        return resolved.toString();
    }

    private String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("API config field is required: " + fieldName);
        }
        return value;
    }
}

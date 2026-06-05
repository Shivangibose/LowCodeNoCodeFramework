package com.lowcodenowcode.api.execution;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.lowcodenowcode.api.config.model.ApiRequestDefinition;

import java.io.IOException;

public class RequestMutator {
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void setBaseUrl(ApiRequestDefinition requestDefinition, String baseUrl) {
        requireRequest(requestDefinition).setBaseUrl(requireText(baseUrl, "baseUrl"));
    }

    public void setMethod(ApiRequestDefinition requestDefinition, String method) {
        requireRequest(requestDefinition).setMethod(requireText(method, "method").toUpperCase());
    }

    public void setEndpoint(ApiRequestDefinition requestDefinition, String endpoint) {
        requireRequest(requestDefinition).setEndpoint(requireText(endpoint, "endpoint"));
    }

    public void setHeader(ApiRequestDefinition requestDefinition, String name, String value) {
        requireRequest(requestDefinition).getHeaders().put(requireText(name, "header name"), value);
    }

    public void setQueryParam(ApiRequestDefinition requestDefinition, String name, String value) {
        requireRequest(requestDefinition).getQueryParams().put(requireText(name, "query parameter name"), value);
    }

    public void setPathParam(ApiRequestDefinition requestDefinition, String name, String value) {
        requireRequest(requestDefinition).getPathParams().put(requireText(name, "path parameter name"), value);
    }

    public void setBearerToken(ApiRequestDefinition requestDefinition, String token) {
        setHeader(requestDefinition, "Authorization", "Bearer " + requireText(token, "auth token"));
    }

    public void setJsonBody(ApiRequestDefinition requestDefinition, String body) {
        try {
            requireRequest(requestDefinition).setBody(objectMapper.readTree(requireText(body, "request body")));
        } catch (IOException exception) {
            throw new IllegalArgumentException("Request body override must be valid JSON", exception);
        }
    }

    public void setBodyField(ApiRequestDefinition requestDefinition, String fieldPath, String value) {
        ApiRequestDefinition request = requireRequest(requestDefinition);
        ObjectNode root = rootBodyObject(request);
        String[] parts = requireText(fieldPath, "body field path").split("\\.");
        ObjectNode current = root;

        for (int index = 0; index < parts.length - 1; index++) {
            String part = requireText(parts[index], "body field path segment");
            JsonNode child = current.get(part);
            ObjectNode childObject;
            if (child instanceof ObjectNode existingChildObject) {
                childObject = existingChildObject;
            } else {
                childObject = objectMapper.createObjectNode();
                current.set(part, childObject);
            }
            current = childObject;
        }

        current.set(requireText(parts[parts.length - 1], "body field path segment"), toJsonValue(value));
    }

    private ObjectNode rootBodyObject(ApiRequestDefinition requestDefinition) {
        JsonNode body = requestDefinition.getBody();
        if (body == null || body.isNull()) {
            ObjectNode newBody = objectMapper.createObjectNode();
            requestDefinition.setBody(newBody);
            return newBody;
        }
        if (!(body instanceof ObjectNode objectBody)) {
            throw new IllegalArgumentException("Request body field overrides require a JSON object body");
        }
        return objectBody;
    }

    private JsonNode toJsonValue(String value) {
        try {
            return objectMapper.readTree(requireText(value, "body field value"));
        } catch (IOException exception) {
            return TextNode.valueOf(value);
        }
    }

    private ApiRequestDefinition requireRequest(ApiRequestDefinition requestDefinition) {
        if (requestDefinition == null) {
            throw new IllegalStateException("No API request config is loaded. Load a request before applying request overrides.");
        }
        return requestDefinition;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Request override value cannot be blank: " + fieldName);
        }
        return value.trim();
    }
}

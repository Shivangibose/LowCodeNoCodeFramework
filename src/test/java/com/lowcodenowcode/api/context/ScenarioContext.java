package com.lowcodenowcode.api.context;

import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import io.restassured.response.Response;

import java.util.LinkedHashMap;
import java.util.Map;

public class ScenarioContext {
    private String requestKey;
    private ApiRequestDefinition requestDefinition;
    private Response response;
    private final Map<String, String> variables = new LinkedHashMap<>();

    public String getRequestKey() {
        return requestKey;
    }

    public void setRequestKey(String requestKey) {
        this.requestKey = requestKey;
    }

    public ApiRequestDefinition getRequestDefinition() {
        return requestDefinition;
    }

    public void setRequestDefinition(ApiRequestDefinition requestDefinition) {
        this.requestDefinition = requestDefinition;
    }

    public Response getResponse() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }

    public ApiRequestDefinition requireRequestDefinition() {
        if (requestDefinition == null) {
            throw new IllegalStateException("No API request config is loaded. Send a keyed request before validating configured expectations.");
        }
        return requestDefinition;
    }

    public Response requireResponse() {
        if (response == null) {
            throw new IllegalStateException("No API response is available. Send a request before validating the response.");
        }
        return response;
    }

    public void saveVariable(String variableName, String value) {
        if (variableName == null || variableName.isBlank()) {
            throw new IllegalArgumentException("Scenario variable name cannot be blank");
        }
        variables.put(variableName, value);
    }

    public String getVariable(String variableName) {
        if (variableName == null || variableName.isBlank()) {
            throw new IllegalArgumentException("Scenario variable name cannot be blank");
        }
        String value = variables.get(variableName);
        if (value == null) {
            throw new IllegalArgumentException("No scenario variable found with name: " + variableName);
        }
        return value;
    }

    public void reset() {
        requestKey = null;
        requestDefinition = null;
        response = null;
        variables.clear();
    }
}

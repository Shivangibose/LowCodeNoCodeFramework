package com.lowcodenowcode.api.config.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.LinkedHashMap;
import java.util.Map;

public class ApiRequestCatalog {
    private final Map<String, ApiRequestDefinition> requests = new LinkedHashMap<>();

    @JsonAnySetter
    public void addRequest(String requestKey, ApiRequestDefinition requestDefinition) {
        requests.put(requestKey, requestDefinition);
    }

    @JsonAnyGetter
    public Map<String, ApiRequestDefinition> getRequests() {
        return requests;
    }
}

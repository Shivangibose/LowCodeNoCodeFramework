package com.lowcodenowcode.api.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ExpectedResponse {
    private Integer statusCode;
    private Map<String, JsonNode> fields = new LinkedHashMap<>();

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public Map<String, JsonNode> getFields() {
        return fields;
    }

    public void setFields(Map<String, JsonNode> fields) {
        this.fields = fields == null ? new LinkedHashMap<>() : fields;
    }
}

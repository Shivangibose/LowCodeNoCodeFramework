package com.lowcodenowcode.api.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiRequestDefinition {
    private String baseUrl;
    private String endpoint;
    private String method;
    private Map<String, Object> headers = new LinkedHashMap<>();
    private Map<String, Object> pathParams = new LinkedHashMap<>();
    private Map<String, Object> queryParams = new LinkedHashMap<>();
    private JsonNode body;
    private ExpectedResponse expected = new ExpectedResponse();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, Object> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, Object> headers) {
        this.headers = defaultMap(headers);
    }

    public Map<String, Object> getPathParams() {
        return pathParams;
    }

    public void setPathParams(Map<String, Object> pathParams) {
        this.pathParams = defaultMap(pathParams);
    }

    public Map<String, Object> getQueryParams() {
        return queryParams;
    }

    public void setQueryParams(Map<String, Object> queryParams) {
        this.queryParams = defaultMap(queryParams);
    }

    public JsonNode getBody() {
        return body;
    }

    public void setBody(JsonNode body) {
        this.body = body;
    }

    public ExpectedResponse getExpected() {
        return expected;
    }

    public void setExpected(ExpectedResponse expected) {
        this.expected = expected == null ? new ExpectedResponse() : expected;
    }

    private Map<String, Object> defaultMap(Map<String, Object> value) {
        return value == null ? new LinkedHashMap<>() : value;
    }
}

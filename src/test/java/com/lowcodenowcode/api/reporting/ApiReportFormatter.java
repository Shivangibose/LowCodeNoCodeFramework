package com.lowcodenowcode.api.reporting;

import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import io.restassured.response.Response;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ApiReportFormatter {
    public String format(String requestKey, ApiRequestDefinition requestDefinition, Response response) {
        StringBuilder report = new StringBuilder();
        report.append("Request key: ").append(requestKey).append(System.lineSeparator());
        report.append("Request: ")
                .append(requestDefinition.getMethod())
                .append(" ")
                .append(requestDefinition.getBaseUrl())
                .append(requestDefinition.getEndpoint())
                .append(System.lineSeparator());
        report.append("Headers: ").append(maskSensitiveHeaders(requestDefinition.getHeaders())).append(System.lineSeparator());
        report.append("Path params: ").append(requestDefinition.getPathParams()).append(System.lineSeparator());
        report.append("Query params: ").append(requestDefinition.getQueryParams()).append(System.lineSeparator());
        report.append("Request body: ").append(requestBody(requestDefinition)).append(System.lineSeparator());
        report.append(System.lineSeparator());
        report.append("Response status: ").append(response.statusCode()).append(System.lineSeparator());
        report.append("Response headers: ").append(response.headers()).append(System.lineSeparator());
        report.append("Response body:").append(System.lineSeparator()).append(response.asPrettyString());
        return report.toString();
    }

    private Map<String, Object> maskSensitiveHeaders(Map<String, Object> headers) {
        Map<String, Object> maskedHeaders = new LinkedHashMap<>();
        headers.forEach((name, value) -> maskedHeaders.put(name, isSensitive(name) ? "*****" : value));
        return maskedHeaders;
    }

    private boolean isSensitive(String headerName) {
        String normalized = headerName.toLowerCase(Locale.ROOT);
        return normalized.contains("authorization")
                || normalized.contains("token")
                || normalized.contains("api-key")
                || normalized.contains("apikey");
    }

    private String requestBody(ApiRequestDefinition requestDefinition) {
        if (requestDefinition.getBody() == null || requestDefinition.getBody().isNull()) {
            return "<empty>";
        }
        return requestDefinition.getBody().toPrettyString();
    }
}

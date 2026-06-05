package com.lowcodenowcode.api.execution;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import org.testng.Assert;
import org.testng.annotations.Test;

public class RequestMutatorTest {
    private final RequestMutator requestMutator = new RequestMutator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void overridesRequestParts() throws Exception {
        ApiRequestDefinition request = new ApiRequestDefinition();

        requestMutator.setBaseUrl(request, "https://qa.example.com");
        requestMutator.setHeader(request, "X-Trace-Id", "abc-123");
        requestMutator.setQueryParam(request, "page", "2");
        requestMutator.setPathParam(request, "id", "42");
        requestMutator.setJsonBody(request, "{\"name\":\"morpheus\"}");

        Assert.assertEquals(request.getBaseUrl(), "https://qa.example.com");
        Assert.assertEquals(request.getHeaders().get("X-Trace-Id"), "abc-123");
        Assert.assertEquals(request.getQueryParams().get("page"), "2");
        Assert.assertEquals(request.getPathParams().get("id"), "42");
        Assert.assertEquals(request.getBody().get("name").asText(), "morpheus");
    }

    @Test
    public void appliesBearerTokenFromProvidedValue() {
        ApiRequestDefinition request = new ApiRequestDefinition();

        requestMutator.setBearerToken(request, "token-123");

        Assert.assertEquals(request.getHeaders().get("Authorization"), "Bearer token-123");
    }

    @Test
    public void setsBodyFieldUsingDotPathAndJsonScalarCoercion() throws Exception {
        ApiRequestDefinition request = new ApiRequestDefinition();
        request.setBody(objectMapper.readTree("{\"user\":{\"name\":\"Janet\"}}"));

        requestMutator.setBodyField(request, "user.id", "2");
        requestMutator.setBodyField(request, "active", "true");

        Assert.assertEquals(request.getBody().get("user").get("id").asInt(), 2);
        Assert.assertTrue(request.getBody().get("active").asBoolean());
    }
}

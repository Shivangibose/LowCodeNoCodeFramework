package com.lowcodenowcode.api.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowcodenowcode.api.config.model.ExpectedResponse;
import io.restassured.response.Response;
import org.hamcrest.MatcherAssert;
import org.testng.Assert;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public class ResponseValidator {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonPathAliasResolver jsonPathAliasResolver;

    public ResponseValidator() {
        this(new JsonPathAliasResolver());
    }

    public ResponseValidator(JsonPathAliasResolver jsonPathAliasResolver) {
        this.jsonPathAliasResolver = Objects.requireNonNull(jsonPathAliasResolver, "jsonPathAliasResolver");
    }

    public void assertStatusCode(Response response, int expectedStatusCode) {
        Response actualResponse = requireResponse(response);
        Assert.assertEquals(actualResponse.statusCode(), expectedStatusCode, "Unexpected response status code");
    }

    public void assertStatusCodeOneOf(Response response, int... expectedStatusCodes) {
        Response actualResponse = requireResponse(response);
        Set<Integer> allowedStatusCodes = Arrays.stream(expectedStatusCodes).boxed().collect(java.util.stream.Collectors.toSet());
        Assert.assertTrue(
                allowedStatusCodes.contains(actualResponse.statusCode()),
                "Unexpected response status code. Expected one of " + allowedStatusCodes + " but got " + actualResponse.statusCode()
        );
    }

    public void assertResponseTimeLessThan(Response response, long expectedMaxMillis) {
        Response actualResponse = requireResponse(response);
        Assert.assertTrue(
                actualResponse.time() < expectedMaxMillis,
                "Response time should be less than " + expectedMaxMillis + " ms but was " + actualResponse.time() + " ms"
        );
    }

    public void assertFieldEquals(Response response, String fieldPath, String expectedValue) {
        Response actualResponse = requireResponse(response);
        FieldValue fieldValue = getRequiredFieldValue(actualResponse, fieldPath);

        Assert.assertEquals(String.valueOf(fieldValue.value()), expectedValue, "Unexpected response field value at JSON path: " + fieldValue.assertionPath());
    }

    public void assertFieldNotNull(Response response, String fieldPath) {
        Response actualResponse = requireResponse(response);
        getRequiredFieldValue(actualResponse, fieldPath);
    }

    public void assertFieldContains(Response response, String fieldPath, String expectedValue) {
        Response actualResponse = requireResponse(response);
        FieldValue fieldValue = getRequiredFieldValue(actualResponse, fieldPath);

        Assert.assertTrue(
                String.valueOf(fieldValue.value()).contains(expectedValue),
                "Response field at JSON path " + fieldValue.assertionPath() + " did not contain: " + expectedValue
        );
    }

    public void assertFieldType(Response response, String fieldPath, String expectedType) {
        Response actualResponse = requireResponse(response);
        FieldValue fieldValue = getRequiredFieldValue(actualResponse, fieldPath);
        String actualType = typeOf(fieldValue.value());

        Assert.assertEquals(
                actualType,
                expectedType.toLowerCase(),
                "Unexpected response field type at JSON path: " + fieldValue.assertionPath()
        );
    }

    public String getFieldValueAsString(Response response, String fieldPath) {
        Response actualResponse = requireResponse(response);
        return String.valueOf(getRequiredFieldValue(actualResponse, fieldPath).value());
    }

    public void assertFieldsEqual(Response response, Map<String, String> expectedFields) {
        expectedFields.forEach((fieldPath, expectedValue) -> assertFieldEquals(response, fieldPath, expectedValue));
    }

    public void assertHeaderEquals(Response response, String headerName, String expectedValue) {
        Response actualResponse = requireResponse(response);
        String actualHeader = actualResponse.header(headerName);

        Assert.assertNotNull(actualHeader, "No response header found with name: " + headerName);
        Assert.assertEquals(actualHeader, expectedValue, "Unexpected response header value for: " + headerName);
    }

    public void assertHeadersEqual(Response response, Map<String, String> expectedHeaders) {
        expectedHeaders.forEach((headerName, expectedValue) -> assertHeaderEquals(response, headerName, expectedValue));
    }

    public void assertMatchesJsonSchema(Response response, String schemaClasspathPath) {
        Response actualResponse = requireResponse(response);
        MatcherAssert.assertThat(
                "Response body does not match JSON schema: " + schemaClasspathPath,
                actualResponse.asString(),
                matchesJsonSchemaInClasspath(schemaClasspathPath)
        );
    }

    public void assertArraySize(Response response, String fieldPath, int expectedSize) {
        Response actualResponse = requireResponse(response);
        List<?> array = getRequiredArray(actualResponse, fieldPath);
        Assert.assertEquals(array.size(), expectedSize, "Unexpected response array size at JSON path: " + fieldPath);
    }

    public void assertArrayNotEmpty(Response response, String fieldPath) {
        Response actualResponse = requireResponse(response);
        List<?> array = getRequiredArray(actualResponse, fieldPath);
        Assert.assertFalse(array.isEmpty(), "Response array should not be empty at JSON path: " + fieldPath);
    }

    public void assertEachArrayItemHasField(Response response, String arrayPath, String fieldName) {
        Response actualResponse = requireResponse(response);
        List<?> array = getRequiredArray(actualResponse, arrayPath);

        for (int index = 0; index < array.size(); index++) {
            JsonNode item = objectMapper.valueToTree(array.get(index));
            JsonNode field = readJsonNodePath(item, fieldName);
            Assert.assertTrue(
                    field != null && !field.isNull(),
                    "No field '" + fieldName + "' found in item " + index + " of response array: " + arrayPath
            );
        }
    }

    public void assertErrorMessageContains(Response response, String expectedMessage) {
        Response actualResponse = requireResponse(response);
        String errorMessage = firstAvailableFieldAsString(actualResponse, "error.message", "message", "error", "errors[0].message");
        Assert.assertTrue(errorMessage.contains(expectedMessage), "Response error message did not contain: " + expectedMessage);
    }

    public void assertErrorCodeEquals(Response response, String expectedCode) {
        Response actualResponse = requireResponse(response);
        String errorCode = firstAvailableFieldAsString(actualResponse, "error.code", "code", "errorCode", "errors[0].code");
        Assert.assertEquals(errorCode, expectedCode, "Unexpected response error code");
    }

    public void assertConfiguredExpectations(Response response, ExpectedResponse expected) {
        Response actualResponse = requireResponse(response);
        if (expected == null) {
            return;
        }

        if (expected.getStatusCode() != null) {
            assertStatusCode(actualResponse, expected.getStatusCode());
        }

        // Configured field checks compare typed JSON values, so numbers remain numbers and booleans remain booleans.
        for (Map.Entry<String, JsonNode> expectation : expected.getFields().entrySet()) {
            String resolvedFieldPath = jsonPathAliasResolver.resolve(expectation.getKey());
            Object actualValue = actualResponse.jsonPath().get(resolvedFieldPath);
            JsonNode actualJson = objectMapper.valueToTree(actualValue);
            Assert.assertEquals(
                    actualJson,
                    expectation.getValue(),
                    "Unexpected response body value at JSON path: " + formatAssertionPath(expectation.getKey(), resolvedFieldPath)
            );
        }
    }

    private String formatAssertionPath(String requestedPath, String resolvedPath) {
        if (Objects.equals(requestedPath, resolvedPath)) {
            return requestedPath;
        }
        return requestedPath + " -> " + resolvedPath;
    }

    private FieldValue getRequiredFieldValue(Response response, String fieldPath) {
        String resolvedFieldPath = jsonPathAliasResolver.resolve(fieldPath);
        Object actualValue = response.jsonPath().get(resolvedFieldPath);
        String assertionPath = formatAssertionPath(fieldPath, resolvedFieldPath);

        Assert.assertNotNull(actualValue, "No response field found at JSON path: " + assertionPath);
        return new FieldValue(assertionPath, actualValue);
    }

    private List<?> getRequiredArray(Response response, String fieldPath) {
        FieldValue fieldValue = getRequiredFieldValue(response, fieldPath);
        Assert.assertTrue(
                fieldValue.value() instanceof List<?>,
                "Response field should be an array at JSON path: " + fieldValue.assertionPath()
        );
        return (List<?>) fieldValue.value();
    }

    private String firstAvailableFieldAsString(Response response, String... fieldPaths) {
        for (String fieldPath : fieldPaths) {
            Object value = response.jsonPath().get(fieldPath);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        throw new AssertionError("No response error field found at any JSON path: " + String.join(", ", fieldPaths));
    }

    private JsonNode readJsonNodePath(JsonNode root, String path) {
        JsonNode current = root;
        for (String part : path.split("\\.")) {
            if (current == null || current.isNull()) {
                return null;
            }
            current = current.get(part);
        }
        return current;
    }

    private String typeOf(Object value) {
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Map<?, ?>) {
            return "object";
        }
        if (value == null) {
            return "null";
        }
        return value.getClass().getSimpleName().toLowerCase();
    }

    private Response requireResponse(Response response) {
        if (response == null) {
            throw new IllegalStateException("No API response is available. Send a request before validating the response.");
        }
        return response;
    }

    private record FieldValue(String assertionPath, Object value) {
    }
}

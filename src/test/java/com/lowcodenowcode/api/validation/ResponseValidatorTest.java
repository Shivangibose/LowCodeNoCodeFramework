package com.lowcodenowcode.api.validation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowcodenowcode.api.config.model.ExpectedResponse;
import io.restassured.builder.ResponseBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.apache.http.HttpHeaders;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ResponseValidatorTest {
    private final ResponseValidator validator = new ResponseValidator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void validatesStatusCode() {
        Response response = jsonResponse(201, "{\"name\":\"morpheus\"}");

        validator.assertStatusCode(response, 201);
    }

    @Test
    public void validatesStatusCodeIsOneOfAllowedValues() {
        Response response = jsonResponse(202, "{\"status\":\"accepted\"}");

        validator.assertStatusCodeOneOf(response, 200, 202);
    }

    @Test
    public void validatesResponseTimeLimit() {
        Response response = timedJsonResponse(200, "{\"status\":\"ok\"}", 120);

        validator.assertResponseTimeLessThan(response, 200);
    }

    @Test
    public void validatesFieldValueAsStringForCucumberStepArguments() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "first_name": "Janet"
                  }
                }
                """);

        validator.assertFieldEquals(response, "data.id", "2");
        validator.assertFieldEquals(response, "data.first_name", "Janet");
    }

    @Test
    public void validatesFieldIsNotNullContainsAndType() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "email": "janet.weaver@reqres.in",
                    "active": true,
                    "roles": ["admin"]
                  }
                }
                """);

        validator.assertFieldNotNull(response, "data.email");
        validator.assertFieldContains(response, "data.email", "reqres.in");
        validator.assertFieldType(response, "data.id", "number");
        validator.assertFieldType(response, "data.email", "string");
        validator.assertFieldType(response, "data.active", "boolean");
        validator.assertFieldType(response, "data.roles", "array");
    }

    @Test
    public void validatesConfiguredExpectations() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "email": "janet.weaver@reqres.in"
                  }
                }
                """);
        ExpectedResponse expected = new ExpectedResponse();
        expected.setStatusCode(200);
        expected.setFields(Map.of(
                "data.id", objectMapper.valueToTree(2),
                "data.email", objectMapper.valueToTree("janet.weaver@reqres.in")
        ));

        validator.assertConfiguredExpectations(response, expected);
    }

    @Test
    public void failsWhenFieldValueDoesNotMatch() {
        Response response = jsonResponse(200, "{\"job\":\"leader\"}");

        AssertionError error = Assert.expectThrows(
                AssertionError.class,
                () -> validator.assertFieldEquals(response, "job", "manager")
        );
        Assert.assertTrue(error.getMessage().contains("job"));
    }

    @Test
    public void validatesMultipleFieldValues() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "email": "janet.weaver@reqres.in",
                    "first_name": "Janet"
                  }
                }
                """);
        Map<String, String> expectedFields = new LinkedHashMap<>();
        expectedFields.put("data.id", "2");
        expectedFields.put("data.email", "janet.weaver@reqres.in");
        expectedFields.put("data.first_name", "Janet");

        validator.assertFieldsEqual(response, expectedFields);
    }

    @Test
    public void validatesFieldValueUsingJsonPathAlias() {
        Response response = jsonResponse(200, """
                {
                  "may": [
                    {
                      "id": 42
                    }
                  ]
                }
                """);
        ResponseValidator aliasValidator = new ResponseValidator(
                new JsonPathAliasResolver(Map.of("$id", "may[0].id"))
        );

        aliasValidator.assertFieldEquals(response, "$id", "42");
    }

    @Test
    public void validatesMultipleFieldValuesUsingJsonPathAliases() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "email": "janet.weaver@reqres.in"
                  }
                }
                """);
        ResponseValidator aliasValidator = new ResponseValidator(
                new JsonPathAliasResolver(Map.of(
                        "$userId", "data.id",
                        "$userEmail", "data.email"
                ))
        );
        Map<String, String> expectedFields = new LinkedHashMap<>();
        expectedFields.put("$userId", "2");
        expectedFields.put("$userEmail", "janet.weaver@reqres.in");

        aliasValidator.assertFieldsEqual(response, expectedFields);
    }

    @Test
    public void failsWhenJsonPathAliasIsMissing() {
        Response response = jsonResponse(200, "{\"id\":1}");
        ResponseValidator aliasValidator = new ResponseValidator(new JsonPathAliasResolver(Map.of()));

        IllegalArgumentException error = Assert.expectThrows(
                IllegalArgumentException.class,
                () -> aliasValidator.assertFieldEquals(response, "$missingId", "1")
        );
        Assert.assertTrue(error.getMessage().contains("$missingId"));
    }

    @Test
    public void validatesArraySizeNotEmptyAndEachItemField() {
        Response response = jsonResponse(200, """
                {
                  "data": [
                    { "id": 1, "email": "one@example.com" },
                    { "id": 2, "email": "two@example.com" }
                  ]
                }
                """);

        validator.assertArraySize(response, "data", 2);
        validator.assertArrayNotEmpty(response, "data");
        validator.assertEachArrayItemHasField(response, "data", "id");
    }

    @Test
    public void validatesErrorMessageAndCode() {
        Response response = jsonResponse(400, """
                {
                  "error": {
                    "message": "User id is required",
                    "code": "USER_ID_REQUIRED"
                  }
                }
                """);

        validator.assertErrorMessageContains(response, "id is required");
        validator.assertErrorCodeEquals(response, "USER_ID_REQUIRED");
    }

    @Test
    public void validatesSingleHeaderValue() {
        Response response = jsonResponse(200, "{\"name\":\"morpheus\"}");

        validator.assertHeaderEquals(response, HttpHeaders.CONTENT_TYPE, "application/json");
    }

    @Test
    public void validatesMultipleHeaderValues() {
        Response response = new ResponseBuilder()
                .setStatusCode(200)
                .setContentType(ContentType.JSON)
                .setHeader("x-request-id", "abc-123")
                .setHeader("x-ratelimit-remaining", "99")
                .setBody("{\"name\":\"morpheus\"}")
                .build();
        Map<String, String> expectedHeaders = new LinkedHashMap<>();
        expectedHeaders.put("x-request-id", "abc-123");
        expectedHeaders.put("x-ratelimit-remaining", "99");

        validator.assertHeadersEqual(response, expectedHeaders);
    }

    @Test
    public void validatesJsonSchemaFromClasspath() {
        Response response = jsonResponse(200, """
                {
                  "data": {
                    "id": 2,
                    "email": "janet.weaver@reqres.in",
                    "first_name": "Janet",
                    "last_name": "Weaver",
                    "avatar": "https://reqres.in/img/faces/2-image.jpg"
                  }
                }
                """);

        validator.assertMatchesJsonSchema(response, "schemas/single-user-response-schema.json");
    }

    private Response jsonResponse(int statusCode, String body) {
        return new ResponseBuilder()
                .setStatusCode(statusCode)
                .setContentType(ContentType.JSON)
                .setBody(body)
                .build();
    }

    private Response timedJsonResponse(int statusCode, String body, long responseTimeMillis) {
        Response delegate = jsonResponse(statusCode, body);
        return (Response) Proxy.newProxyInstance(
                Response.class.getClassLoader(),
                new Class<?>[]{Response.class},
                (proxy, method, args) -> {
                    return switch (method.getName()) {
                        case "time", "getTime" -> responseTimeMillis;
                        case "timeIn", "getTimeIn" -> TimeUnit.MILLISECONDS.convert(responseTimeMillis, TimeUnit.MILLISECONDS);
                        default -> method.invoke(delegate, args);
                    };
                }
        );
    }
}

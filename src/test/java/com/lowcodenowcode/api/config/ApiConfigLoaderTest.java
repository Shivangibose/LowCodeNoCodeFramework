package com.lowcodenowcode.api.config;

import com.lowcodenowcode.api.config.exception.ApiConfigException;
import com.lowcodenowcode.api.config.exception.ApiRequestNotFoundException;
import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ApiConfigLoaderTest {
    @Test
    public void loadsRequestByKeyFromJsonConfigFile() throws IOException {
        Path configFile = writeTempConfig("""
                {
                  "getUser": {
                    "baseUrl": "https://reqres.in",
                    "endpoint": "/api/users/{id}",
                    "method": "GET",
                    "headers": { "x-api-key": "${REQRES_API_KEY}" },
                    "pathParams": { "id": 2 },
                    "queryParams": {},
                    "body": null,
                    "expected": {
                      "statusCode": 200,
                      "fields": {
                        "data.id": 2,
                        "data.first_name": "Janet"
                      }
                    }
                  }
                }
                """);

        ApiRequestDefinition request = new ApiConfigLoader(List.of(configFile.toString())).load("getUser");

        Assert.assertEquals(request.getBaseUrl(), "https://reqres.in");
        Assert.assertEquals(request.getEndpoint(), "/api/users/{id}");
        Assert.assertEquals(request.getMethod(), "GET");
        Assert.assertEquals(request.getPathParams().get("id"), 2);
        Assert.assertEquals(request.getExpected().getStatusCode(), Integer.valueOf(200));
        Assert.assertEquals(request.getExpected().getFields().get("data.first_name").asText(), "Janet");
    }

    @Test
    public void throwsWhenRequestKeyIsMissing() throws IOException {
        Path configFile = writeTempConfig("""
                {
                  "getUser": {
                    "baseUrl": "https://reqres.in",
                    "endpoint": "/api/users/2",
                    "method": "GET",
                    "expected": { "statusCode": 200, "fields": {} }
                  }
                }
                """);

        ApiConfigLoader loader = new ApiConfigLoader(List.of(configFile.toString()));

        ApiRequestNotFoundException exception = Assert.expectThrows(
                ApiRequestNotFoundException.class,
                () -> loader.load("createUser")
        );
        Assert.assertTrue(exception.getMessage().contains("createUser"));
    }

    @Test
    public void throwsWhenJsonConfigIsMalformed() throws IOException {
        Path configFile = writeTempConfig("{ \"getUser\": { \"baseUrl\": ");

        ApiConfigLoader loader = new ApiConfigLoader(List.of(configFile.toString()));

        ApiConfigException exception = Assert.expectThrows(ApiConfigException.class, () -> loader.load("getUser"));
        Assert.assertTrue(exception.getMessage().contains("Malformed API config JSON"));
    }

    private Path writeTempConfig(String content) throws IOException {
        Path configFile = Files.createTempFile("api-requests-", ".json");
        Files.writeString(configFile, content);
        return configFile;
    }
}

package com.lowcodenowcode.api.steps;

import com.lowcodenowcode.api.config.ApiConfigLoader;
import com.lowcodenowcode.api.config.model.ApiRequestDefinition;
import com.lowcodenowcode.api.context.ScenarioContext;
import com.lowcodenowcode.api.execution.ApiExecutor;
import com.lowcodenowcode.api.execution.RequestMutator;
import com.lowcodenowcode.api.reporting.ApiReportFormatter;
import com.lowcodenowcode.api.validation.ResponseValidator;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class ApiStepDefinitions {
    private ApiConfigLoader configLoader;
    private ApiExecutor apiExecutor;
    private RequestMutator requestMutator;
    private ApiReportFormatter reportFormatter;
    private ResponseValidator responseValidator;
    private ScenarioContext context;
    private Scenario scenario;

    @Before(order = 0)
    public void setUp(Scenario scenario) {
        // Cucumber creates a new step-definition instance per scenario, but reset explicitly for clear lifecycle control.
        configLoader = new ApiConfigLoader();
        apiExecutor = new ApiExecutor();
        requestMutator = new RequestMutator();
        reportFormatter = new ApiReportFormatter();
        responseValidator = new ResponseValidator();
        context = new ScenarioContext();
        this.scenario = scenario;
    }

    @Before(value = "@auth", order = 1)
    public void setUpAuthenticatedScenario() {
        requestMutator.setBearerToken(ensureRequestDefinition(), resolveAuthToken());
    }

    @After
    public void tearDown() {
        if (context != null) {
            context.reset();
        }
        scenario = null;
    }

    @When("user sends the {string} request")
    public void userSendsTheRequest(String requestKey) {
        loadRequest(requestKey);
        sendLoadedRequest();
    }

    @Given("user loads the {string} API request")
    public void userLoadsTheApiRequest(String requestKey) {
        loadRequest(requestKey);
    }

    @Given("user sets the base URL to {string}")
    public void userSetsTheBaseUrlTo(String baseUrl) {
        requestMutator.setBaseUrl(ensureRequestDefinition(), baseUrl);
    }

    @Given("user sets header {string} to {string}")
    public void userSetsHeaderTo(String name, String value) {
        requestMutator.setHeader(ensureRequestDefinition(), name, value);
    }

    @Given("user sets query parameter {string} to {string}")
    public void userSetsQueryParameterTo(String name, String value) {
        requestMutator.setQueryParam(ensureRequestDefinition(), name, value);
    }

    @Given("user sets path parameter {string} to {string}")
    public void userSetsPathParameterTo(String name, String value) {
        requestMutator.setPathParam(ensureRequestDefinition(), name, value);
    }

    @Given("user is authenticated with a valid token")
    public void userIsAuthenticatedWithAValidToken() {
        requestMutator.setBearerToken(ensureRequestDefinition(), resolveAuthToken());
    }

    @Given("user uses saved variable {string} as path parameter {string}")
    public void userUsesSavedVariableAsPathParameter(String variableName, String parameterName) {
        requestMutator.setPathParam(ensureRequestDefinition(), parameterName, context.getVariable(variableName));
    }

    @Given("user uses saved variable {string} as query parameter {string}")
    public void userUsesSavedVariableAsQueryParameter(String variableName, String parameterName) {
        requestMutator.setQueryParam(ensureRequestDefinition(), parameterName, context.getVariable(variableName));
    }

    @Given("user uses saved variable {string} as header {string}")
    public void userUsesSavedVariableAsHeader(String variableName, String headerName) {
        requestMutator.setHeader(ensureRequestDefinition(), headerName, context.getVariable(variableName));
    }

    @Given("user uses saved variable {string} in the request body field {string}")
    public void userUsesSavedVariableInTheRequestBodyField(String variableName, String fieldPath) {
        requestMutator.setBodyField(ensureRequestDefinition(), fieldPath, context.getVariable(variableName));
    }

    @When("user sends the loaded request")
    public void userSendsTheLoadedRequest() {
        sendLoadedRequest();
    }

    @When("user sends a {string} request to {string}")
    public void userSendsARequestTo(String method, String endpoint) {
        ApiRequestDefinition requestDefinition = ensureRequestDefinition();
        requestMutator.setMethod(requestDefinition, method);
        requestMutator.setEndpoint(requestDefinition, endpoint);
        if (context.getRequestKey() == null) {
            context.setRequestKey(method.toUpperCase() + " " + endpoint);
        }
        sendLoadedRequest();
    }

    @When("user sends the {string} request with body:")
    public void userSendsTheRequestWithBody(String requestKey, String body) {
        loadRequest(requestKey);
        requestMutator.setJsonBody(context.requireRequestDefinition(), body);
        sendLoadedRequest();
    }

    @Then("user saves the response field {string} as {string}")
    public void userSavesTheResponseFieldAs(String fieldPath, String variableName) {
        context.saveVariable(variableName, responseValidator.getFieldValueAsString(context.requireResponse(), fieldPath));
    }

    @Then("the response status code should be one of {int}, {int}")
    public void theResponseStatusCodeShouldBeOneOf(int firstExpectedStatusCode, int secondExpectedStatusCode) {
        responseValidator.assertStatusCodeOneOf(context.requireResponse(), firstExpectedStatusCode, secondExpectedStatusCode);
    }

    @Then("the response time should be less than {int} ms")
    public void theResponseTimeShouldBeLessThanMs(int expectedMaxMillis) {
        responseValidator.assertResponseTimeLessThan(context.requireResponse(), expectedMaxMillis);
    }

    @Then("the response field {string} should not be null")
    public void theResponseFieldShouldNotBeNull(String fieldPath) {
        responseValidator.assertFieldNotNull(context.requireResponse(), fieldPath);
    }

    @Then("the response field {string} should contain {string}")
    public void theResponseFieldShouldContain(String fieldPath, String expectedValue) {
        responseValidator.assertFieldContains(context.requireResponse(), fieldPath, expectedValue);
    }

    @Then("the response field {string} should be of type {string}")
    public void theResponseFieldShouldBeOfType(String fieldPath, String expectedType) {
        responseValidator.assertFieldType(context.requireResponse(), fieldPath, expectedType);
    }

    @Then("the response should contain the following fields:")
    public void theResponseShouldContainTheFollowingFields(DataTable dataTable) {
        responseValidator.assertFieldsEqual(context.requireResponse(), toMap(dataTable, "field", "value"));
    }

    @Then("the response array {string} should have size {int}")
    public void theResponseArrayShouldHaveSize(String fieldPath, int expectedSize) {
        responseValidator.assertArraySize(context.requireResponse(), fieldPath, expectedSize);
    }

    @Then("the response array {string} should not be empty")
    public void theResponseArrayShouldNotBeEmpty(String fieldPath) {
        responseValidator.assertArrayNotEmpty(context.requireResponse(), fieldPath);
    }

    @Then("each item in {string} should have field {string}")
    public void eachItemInShouldHaveField(String arrayPath, String fieldName) {
        responseValidator.assertEachArrayItemHasField(context.requireResponse(), arrayPath, fieldName);
    }

    @Then("the response should match the JSON schema {string}")
    public void theResponseShouldMatchTheJsonSchema(String schemaClasspathPath) {
        responseValidator.assertMatchesJsonSchema(context.requireResponse(), schemaClasspathPath);
    }

    @Then("the response should contain an error message {string}")
    public void theResponseShouldContainAnErrorMessage(String expectedMessage) {
        responseValidator.assertErrorMessageContains(context.requireResponse(), expectedMessage);
    }

    @Then("the error code should be {string}")
    public void theErrorCodeShouldBe(String expectedCode) {
        responseValidator.assertErrorCodeEquals(context.requireResponse(), expectedCode);
    }

    private void loadRequest(String requestKey) {
        ApiRequestDefinition requestDefinition = configLoader.load(requestKey);
        context.setRequestKey(requestKey);
        context.setRequestDefinition(requestDefinition);
    }

    private void sendLoadedRequest() {
        context.setResponse(apiExecutor.execute(context.requireRequestDefinition()));
        attachRequestResponseDetails();
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expectedStatusCode) {
        responseValidator.assertStatusCode(context.requireResponse(), expectedStatusCode);
    }

    @Then("the response field {string} should equal {string}")
    public void theResponseFieldShouldEqual(String fieldPath, String expectedValue) {
        responseValidator.assertFieldEquals(context.requireResponse(), fieldPath, expectedValue);
    }

    @Then("the response fields should equal")
    public void theResponseFieldsShouldEqual(DataTable dataTable) {
        responseValidator.assertFieldsEqual(context.requireResponse(), toMap(dataTable, "field", "value"));
    }

    @Then("the response header {string} should equal {string}")
    public void theResponseHeaderShouldEqual(String headerName, String expectedValue) {
        responseValidator.assertHeaderEquals(context.requireResponse(), headerName, expectedValue);
    }

    @Then("the response headers should equal")
    public void theResponseHeadersShouldEqual(DataTable dataTable) {
        responseValidator.assertHeadersEqual(context.requireResponse(), toMap(dataTable, "header", "value"));
    }

    @Then("the response body should match JSON schema {string}")
    public void theResponseBodyShouldMatchJsonSchema(String schemaClasspathPath) {
        responseValidator.assertMatchesJsonSchema(context.requireResponse(), schemaClasspathPath);
    }

    @Then("the response should match configured expectations")
    public void theResponseShouldMatchConfiguredExpectations() {
        responseValidator.assertConfiguredExpectations(
                context.requireResponse(),
                context.requireRequestDefinition().getExpected()
        );
    }

    private Map<String, String> toMap(DataTable dataTable, String keyColumn, String valueColumn) {
        Map<String, String> values = new LinkedHashMap<>();
        for (Map<String, String> row : dataTable.asMaps(String.class, String.class)) {
            values.put(row.get(keyColumn), row.get(valueColumn));
        }
        return values;
    }

    private ApiRequestDefinition ensureRequestDefinition() {
        ApiRequestDefinition requestDefinition = context.getRequestDefinition();
        if (requestDefinition == null) {
            requestDefinition = new ApiRequestDefinition();
            context.setRequestDefinition(requestDefinition);
        }
        return requestDefinition;
    }

    private String resolveAuthToken() {
        String token = firstNonBlank(
                System.getProperty("API_AUTH_TOKEN"),
                System.getenv("API_AUTH_TOKEN"),
                System.getProperty("AUTH_TOKEN"),
                System.getenv("AUTH_TOKEN")
        );
        if (token == null) {
            throw new IllegalArgumentException("No auth token found. Set API_AUTH_TOKEN or AUTH_TOKEN as a system property or environment variable.");
        }
        return token;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private void attachRequestResponseDetails() {
        String details = reportFormatter.format(
                context.getRequestKey(),
                context.requireRequestDefinition(),
                context.requireResponse()
        );
        scenario.attach(
                details.getBytes(StandardCharsets.UTF_8),
                "text/plain",
                "API request and response - " + context.getRequestKey()
        );
    }
}

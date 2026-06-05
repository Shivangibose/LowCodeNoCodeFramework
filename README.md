# API BDD REST Assured Framework

This is a hybrid Java API testing framework that combines Cucumber BDD, REST Assured, TestNG, Jackson, external JSON request configuration, and Masterthought Cucumber HTML reporting.

The framework is designed for low-code API testing: testers add a JSON request entry and a short Gherkin scenario. They do not write new Java step definitions for each endpoint.

## Architecture

The framework has three layers.

### 1. Generic Gherkin Steps

Feature files describe intent and assertions, not request construction details.

```gherkin
When user sends the "getPost" request
Then the response status code should be 200
And the response field "$postId" should equal "1"
And the response fields should equal
  | field       | value |
  | $postId     | 1     |
  | $postUserId | 1     |
And the response body should match JSON schema "schemas/post-response-schema.json"
```

The request key, such as `getPost`, is the bridge between Gherkin and JSON config. Response fields can be raw REST Assured JSONPath expressions or aliases from `jsonkey.yml`.

### 2. Generic Step Definitions And Helpers

`ApiStepDefinitions` stays thin. It loads the request by key, executes it, stores the response, and delegates validation.

Common Java logic lives in helpers:

- `ApiConfigLoader`: reads JSON config files and returns a request definition by key.
- `ApiExecutor`: builds and sends REST Assured requests from JSON config.
- `RequestMutator`: applies runtime overrides, such as headers, params, body fields, and auth tokens.
- `ResponseValidator`: owns all response assertions.
- `JsonPathAliasResolver`: maps readable `$aliases` from `jsonkey.yml` to REST Assured JSONPath.
- `ScenarioContext`: stores the current request, response, and saved variables between steps.
- `ApiReportFormatter`: formats request/response details for Cucumber HTML reports.

### 3. JSON Config

`src/test/resources/config/api-requests.json` stores API details:

- base URL
- endpoint
- HTTP method
- headers
- path params
- query params
- request body
- expected status code
- expected response field checks

Example:

```json
{
  "getPost": {
    "baseUrl": "https://jsonplaceholder.typicode.com",
    "endpoint": "/posts/{postId}",
    "method": "GET",
    "headers": {},
    "pathParams": {
      "postId": 1
    },
    "queryParams": {},
    "body": null,
    "expected": {
      "statusCode": 200,
      "fields": {
        "id": 1,
        "userId": 1
      }
    }
  }
}
```

`src/test/resources/config/jsonkey.yml` stores optional response-field aliases:

```yaml
"$postId": "id"
"$postUserId": "userId"
"$id": "may[0].id"
```

Use aliases when a nested field path is repeated or hard to read in Gherkin. Direct JSONPath still works, so testers can write `data.id`, `data[0].id`, or `may[0].id` without adding an alias.

## Low-Code Philosophy

In a traditional Cucumber framework, teams often add new Java step definitions whenever a new endpoint or validation appears. That creates duplicate code and makes testers depend on developers.

This framework keeps Java generic:

1. Add a request entry to JSON.
2. Add a scenario that references the request key.
3. Use existing generic validation steps.
4. Run the tests.

No new Java is needed unless the team needs a new type of assertion or a new cross-cutting framework capability.

## Folder Structure

```text
api-bdd-restassured-framework/
├── .github/
│   └── workflows/
│       └── api-tests.yml
├── pom.xml
├── README.md
└── src/
    └── test/
        ├── java/
        │   └── com/
        │       └── lowcodenowcode/
        │           └── api/
        │               ├── config/
        │               │   ├── ApiConfigLoader.java
        │               │   ├── exception/
        │               │   │   ├── ApiConfigException.java
        │               │   │   └── ApiRequestNotFoundException.java
        │               │   └── model/
        │               │       ├── ApiRequestCatalog.java
        │               │       ├── ApiRequestDefinition.java
        │               │       └── ExpectedResponse.java
        │               ├── context/
        │               │   ├── ScenarioContext.java
        │               │   └── ScenarioContextTest.java
        │               ├── execution/
        │               │   ├── ApiExecutor.java
        │               │   ├── RequestMutator.java
        │               │   └── RequestMutatorTest.java
        │               ├── reporting/
        │               │   └── ApiReportFormatter.java
        │               ├── runner/
        │               │   └── TestRunner.java
        │               ├── steps/
        │               │   └── ApiStepDefinitions.java
        │               └── validation/
        │                   ├── JsonPathAliasResolver.java
        │                   ├── ResponseValidator.java
        │                   └── ResponseValidatorTest.java
        └── resources/
            ├── config/
            │   ├── api-requests.json
            │   └── jsonkey.yml
            ├── features/
            │   └── sample_api.feature
            ├── schemas/
            │   ├── post-response-schema.json
            │   └── single-user-response-schema.json
            └── suites/
                └── testng.xml
```

## How To Add A New API Test

Example requirement: validate that `GET /posts/2` returns post ID `2` for user `1`.

### Step 1: Add JSON Config

Add a new key to `src/test/resources/config/api-requests.json`.

```json
{
  "getSecondPost": {
    "baseUrl": "https://jsonplaceholder.typicode.com",
    "endpoint": "/posts/{postId}",
    "method": "GET",
    "headers": {},
    "pathParams": {
      "postId": 2
    },
    "queryParams": {},
    "body": null,
    "expected": {
      "statusCode": 200,
      "fields": {
        "id": 2,
        "userId": 1
      }
    }
  }
}
```

### Step 2: Add Gherkin Scenario

Add a scenario to a `.feature` file.

```gherkin
Scenario: Get the second post
  When user sends the "getSecondPost" request
  Then the response status code should be 200
  And the response fields should equal
    | field       | value |
    | $postId     | 2     |
    | $postUserId | 1     |
```

Aliases are optional. For a one-off nested check, this is also valid:

```gherkin
And the response field "data[0].id" should equal "2"
```

For repeated nested checks, add an alias to `src/test/resources/config/jsonkey.yml`:

```yaml
"$firstUserId": "data[0].id"
```

Then use the alias in Gherkin:

```gherkin
And the response field "$firstUserId" should equal "2"
```

### Dependent API Workflow Example

Save a value from one response and reuse it in the next request. This is how the framework supports chained API workflows without endpoint-specific Java.

```gherkin
Scenario: Create and read using a saved id
  When user sends the "createPost" request
  Then the response status code should be 201
  And user saves the response field "id" as "createdPostId"

  Given user loads the "getPost" API request
  And user uses saved variable "createdPostId" as path parameter "postId"
  When user sends the loaded request
  Then the response status code should be one of 200, 404
```

Runtime overrides can also be applied before sending:

```gherkin
Given user loads the "getPost" API request
And user sets the base URL to "https://jsonplaceholder.typicode.com"
And user sets header "X-Trace-Id" to "test-123"
And user sets query parameter "include" to "comments"
And user sets path parameter "postId" to "1"
When user sends the loaded request
Then the response field "$postId" should equal "1"
```

### Step 3: Optional JSON Schema Check

Create a schema under `src/test/resources/schemas`, then reference it from Gherkin.

```gherkin
And the response body should match JSON schema "schemas/post-response-schema.json"
```

### Step 4: Run

```bash
mvn clean test
```

The scenario will run without adding Java code.

## Available Generic Steps

```gherkin
Given user loads the "<requestKey>" API request
Given user sets the base URL to "<url>"
Given user sets header "<name>" to "<value>"
Given user sets query parameter "<name>" to "<value>"
Given user sets path parameter "<name>" to "<value>"
Given user is authenticated with a valid token
Given user uses saved variable "<variable>" as path parameter "<name>"
Given user uses saved variable "<variable>" as query parameter "<name>"
Given user uses saved variable "<variable>" as header "<name>"
Given user uses saved variable "<variable>" in the request body field "<field>"

When user sends the "<requestKey>" request
When user sends the loaded request
When user sends a "<method>" request to "<endpoint>"
When user sends the "<requestKey>" request with body:
  """
  { "name": "morpheus" }
  """

Then user saves the response field "<jsonPath>" as "<variable>"
Then the response status code should be <code>
Then the response status code should be one of <code1>, <code2>
Then the response time should be less than <ms> ms
And the response field "<jsonPath>" should equal "<value>"
And the response field "<jsonPath>" should not be null
And the response field "<jsonPath>" should contain "<value>"
And the response field "<jsonPath>" should be of type "<string|number|boolean|array|object>"
And the response fields should equal
  | field      | value      |
  | <jsonPath> | <expected> |
And the response should contain the following fields:
  | field      | value      |
  | <jsonPath> | <expected> |
And the response array "<jsonPath>" should have size <n>
And the response array "<jsonPath>" should not be empty
And each item in "<jsonPath>" should have field "<field>"
And the response header "<headerName>" should equal "<value>"
And the response headers should equal
  | header       | value      |
  | <headerName> | <expected> |
And the response body should match JSON schema "<classpathSchemaPath>"
And the response should match the JSON schema "<classpathSchemaPath>"
And the response should contain an error message "<message>"
And the error code should be "<code>"
And the response should match configured expectations
```

`field` values can be REST Assured JSONPath expressions, such as `id`, `data.email`, or `items[0].name`, or aliases from `config/jsonkey.yml`, such as `$postId`.

For `@auth` scenarios or the `Given user is authenticated with a valid token` step, set `API_AUTH_TOKEN` or `AUTH_TOKEN` as an environment variable or Maven system property. The framework sends it as `Authorization: Bearer <token>`.

## Running Tests

Run all tests:

```bash
mvn clean test
```

Run with another config file on the test classpath:

```bash
mvn clean test -Dapi.config.file=config/qa-api-requests.json
```

Run with multiple config files:

```bash
mvn clean test -Dapi.config.files=config/users.json,config/orders.json
```

Run with another JSONPath alias file:

```bash
mvn clean test -Dapi.jsonkey.file=config/team-jsonkey.yml
```

## Reports

Each run produces:

- Cucumber JSON: `target/cucumber-reports/cucumber.json`
- Basic Cucumber HTML: `target/cucumber-reports/basic-html/index.html`
- Masterthought HTML: `target/cucumber-html-reports/overview-features.html`

The Masterthought report shows scenario pass/fail status and embeds request/response details as text attachments.

## CI

`.github/workflows/api-tests.yml` runs on every push:

```bash
mvn test
```

The workflow uploads the Cucumber HTML and raw Cucumber reports as the `cucumber-html-report` artifact, even if tests fail.

## Interview Questions And Strong Answers

### 1. Why use a hybrid framework instead of pure Cucumber?

Pure Cucumber is readable, but teams often create many endpoint-specific step definitions. That leads to duplicated Java like `When I call create user`, `When I call get user`, and `When I call update user`. The hybrid approach keeps Cucumber readable while moving endpoint details into JSON. One generic send step can execute many APIs by request key.

### 2. Why use a hybrid framework instead of pure JSON-driven testing?

Pure JSON-driven testing is efficient but less expressive for business-readable test cases. Gherkin gives readable scenarios, tags, feature grouping, and reporting. JSON handles the low-level API details. The hybrid model keeps the test intent visible while still reducing Java code.

### 3. Where does common logic live?

Common logic lives in helper classes, not in feature files and not spread across many step definitions. `ApiExecutor` owns request construction and execution. `RequestMutator` owns runtime request overrides. `ResponseValidator` owns assertions. `JsonPathAliasResolver` owns `$alias` to JSONPath mapping. `ApiConfigLoader` owns config loading and error handling. `ApiStepDefinitions` only delegates.

### 4. How is the response shared between steps?

The response is stored in `ScenarioContext`. When `When user sends the "<key>" request` runs, the framework saves the loaded request definition and REST Assured `Response`. Later `Then` steps read the same response from context. Saved variables for chained calls also live in the same context. The context is reset after each scenario.

### 5. What happens when the request key is missing?

`ApiConfigLoader` throws `ApiRequestNotFoundException`. This fails the scenario immediately with a clear message showing which key was missing. That is better than a null pointer or a misleading HTTP failure.

### 6. How are request and response details shown in reports?

After a request is executed, `ApiReportFormatter` creates a text attachment with request key, method, URL, params, masked headers, request body, response status, response headers, and response body. Cucumber stores it in the JSON report, and Masterthought renders it in the HTML report.

### 7. What are the trade-offs or limits of this design?

The design is excellent for standard REST tests, but very complex workflows may still need custom Java. Examples include dynamic data setup, multi-step token refresh logic, database validation, asynchronous polling, file upload/download, and conditional assertions. The right boundary is to keep common capabilities generic, but allow targeted helper additions when the API behavior genuinely requires code.

### 8. How would you scale this framework for a large project?

Split JSON configs by domain, such as `users.json`, `orders.json`, and `payments.json`. Use tags to run subsets. Add environment-specific config through system properties. Keep schemas under `src/test/resources/schemas`. Add reusable helpers for authentication, token management, retries, and test data generation. Keep step definitions stable and put framework growth into helpers.

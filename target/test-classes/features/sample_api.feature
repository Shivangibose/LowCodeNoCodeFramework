@api @smoke
Feature: JSON configured API requests

  Scenario: Execute an API request by key
    When user sends the "getPost" request
    Then the response status code should be 200
    And the response field "$postId" should equal "1"
    And the response fields should equal
      | field       | value |
      | $postId     | 1     |
      | $postUserId | 1     |
    And the response header "Content-Type" should equal "application/json; charset=utf-8"
    And the response headers should equal
      | header       | value                             |
      | Content-Type | application/json; charset=utf-8 |
    And the response body should match JSON schema "schemas/post-response-schema.json"

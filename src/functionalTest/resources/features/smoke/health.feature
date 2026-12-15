@Smoke
Feature: Health API

  @JIRA-TEST-KEY:PO-12094
  Scenario: The health endpoint reports that the service is up
    When I request the file handler api health status
    Then the file handler service reports as up

@Opal @PO-6439 @JIRA-LABEL:file-handler-service @JIRA-EPIC:PO-3497 @BaisFileFixture
Feature: Marston file ingestion

  @JIRA-LABEL:file-handler-service @JIRA-EPIC:PO-3497 @JIRA-STORY:PO-7244 @JIRA-TEST-KEY:PO-12007
  Scenario: A valid Marston file is ingested
    Given the configured "Marston" file is available on bais
    When I am testing as the "opal-test@dev.platform.hmcts.net" user
    And the "Marston" file ingestion job is requested through testing support
    Then the "Marston" file is processed successfully
    And the extracted "Marston" payments are ready for the external interface
    And Fines preprocessing completes for the stored "Marston" file
    And the transformed "Marston" file has payment type "CASH" and transaction codes in order
      | 99 |
    And the transformed "Marston" file contains the account references in order
      | 23000106E |
    And the transformed "Marston" file contains transaction amounts in pence in order
      | 1000 |

  @JIRA-TEST-KEY:PO-12008
  Scenario: A duplicate Marston file is detected
    Given the configured "Marston" file has already been processed
    When the configured "Marston" file is placed on bais
    And the "Marston" file ingestion job is requested through testing support
    Then the testing-support request is accepted
    And a duplicate "MARSTON" interface file is recorded
    And the duplicate "MARSTON" interface file reuses the original blob
    And the configured "Marston" file no longer exists on bais
    And Fines preprocessing reuses the original result for the stored "Marston" file

  @JIRA-TEST-KEY:PO-12009
  Scenario: An unsupported Marston file is ignored
    Given the configured "Marston" file has an unsupported file on bais
    When I am testing as the "opal-test@dev.platform.hmcts.net" user
    And the "Marston" file ingestion job is requested through testing support
    Then the testing-support request is accepted
    And no "MARSTON" interface file is stored for the unsupported file
    And the unsupported "Marston" file remains on bais

  @JIRA-TEST-KEY:PO-12010
  Scenario: Invalid Marston content is recorded as failed with its source blob
    Given the configured "Marston" file has invalid content on bais
    When I am testing as the "opal-test@dev.platform.hmcts.net" user
    And the "Marston" file ingestion job is requested through testing support
    Then the testing-support request is accepted
    And a failed "MARSTON" interface file is recorded with its source blob
    And the invalid "Marston" file remains on bais

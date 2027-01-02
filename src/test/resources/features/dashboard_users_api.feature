@dashboard-users
Feature: Admin Dashboard and User Management API (SRS v2.2 sections 6.2 and 6.6)
  As an administrator I read the dashboard summary and manage Client accounts through the Admin API,
  so the summary, users list, activate and deactivate endpoints must follow the SRS rules.
  Test data uses the prefix M1DU / m1du_ because the app already contains seeded records.

  # @plants reuses the plant/sale setup steps and the PlantHooks snapshot cleanup for this scenario
  @api @plants @TC_M1_API_001
  Scenario: Verify GET /api/admin/dashboard/summary with Admin token returns summary counts
    Given an admin is authenticated
    And the current dashboard summary is recorded
    And the main category "M1DUMain" exists with the sub-categories "M1DUSub"
    And these plants exist:
      | name          | category | price | quantity |
      | M1DU Plant 10 | M1DUSub  | 22.45 | 10       |
      | M1DU Plant 3  | M1DUSub  | 5.00  | 3        |
      | M1DU Plant 0  | M1DUSub  | 5.00  | 0        |
    And the plant "M1DU Plant 10" has been sold in a sale of quantity 1
    And the plant "M1DU Plant 10" has been sold in a sale of quantity 1
    And the client user "active_a" exists with status "ACTIVE"
    And the client user "active_b" exists with status "ACTIVE"
    And the client user "inactive" exists with status "INACTIVE"
    When the admin requests the dashboard summary
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Dashboard summary retrieved successfully"
    And the dashboard summary has increased by:
      | field                     | increase |
      | categories.mainCategories | 1        |
      | categories.subCategories  | 1        |
      | plants.total              | 3        |
      | plants.lowStock           | 2        |
      | sales.total               | 2        |
      | sales.revenue             | 44.90    |
    And the dashboard client user counts match the Admin users list

  @api @TC_M1_API_002
  Scenario: Verify GET /api/admin/dashboard/summary without token returns 401 Unauthorized
    Given no authentication token is provided
    When the visitor requests the dashboard summary
    Then the response status is 401
    And the response is JSON with success flag false
    And the response message is "Authentication required"

  @api @TC_M1_API_003
  Scenario: Verify GET /api/admin/dashboard/summary with Active Client token returns 403 Forbidden
    Given a client is authenticated
    When the client requests the dashboard summary
    Then the response status is 403
    And the response is JSON with success flag false
    And the response message is "You do not have permission to access this resource"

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

  @api @TC_M1_API_004
  Scenario: Verify GET /api/admin/users returns paginated Client accounts only with UTC ISO-8601 timestamps
    Given an admin is authenticated
    When the admin requests the users list
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Users retrieved successfully"
    And the users list is on page 1 with page size 10
    And the users list contains only CLIENT accounts with UTC timestamps sorted newest first

  @api @TC_M1_API_005
  Scenario: Verify GET /api/admin/users filters by partial case-insensitive search and status ACTIVE
    Given an admin is authenticated
    And the client user "alice_act" exists with status "ACTIVE"
    And the client user "alice_old" exists with status "INACTIVE"
    When the admin requests the users list with query "search=M1DU_ALICE&status=ACTIVE"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Users retrieved successfully"
    And the users list contains the client "alice_act" with status "ACTIVE"
    But the users list does not contain the client "alice_old"

  @api @TC_M1_API_006
  Scenario: Verify GET /api/admin/users sorts Client users by username ascending
    Given an admin is authenticated
    And the client user "sort_c" exists with status "ACTIVE"
    And the client user "sort_a" exists with status "ACTIVE"
    And the client user "sort_b" exists with status "ACTIVE"
    When the admin requests the users list with query "page=1&size=10&sortBy=username&sortDir=asc"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Users retrieved successfully"
    And the users list is sorted by username ascending

  @api @TC_M1_API_007
  Scenario: Verify GET /api/admin/users with invalid page=0 returns 400 Bad Request
    Given an admin is authenticated
    When the admin requests the users list with query "page=0&size=10"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Page must be 1 or greater"
    And the response has no data

  @api @TC_M1_API_008
  Scenario: Verify GET /api/admin/users with invalid size=101 returns 400 Bad Request
    Given an admin is authenticated
    When the admin requests the users list with query "page=1&size=101"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Size must be between 1 and 100"
    And the response has no data

  @api @TC_M1_API_009
  Scenario: Verify GET /api/admin/users with invalid sortDir returns 400 Bad Request
    Given an admin is authenticated
    When the admin requests the users list with query "sortBy=username&sortDir=invalid"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Invalid sortDir value. Allowed: asc, desc"
    And the response has no data

  @api @TC_M1_API_010
  Scenario: Verify PATCH /api/admin/users/{id}/deactivate deactivates an Active Client user
    Given an admin is authenticated
    And the client user "deact_ok" exists with status "ACTIVE"
    When the admin deactivates the client user "deact_ok"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "User deactivated successfully."
    And the returned user data matches the client "deact_ok" with status "INACTIVE"
    And the stored client user "deact_ok" has status "INACTIVE"

  @api @TC_M1_API_011
  Scenario: Verify PATCH /api/admin/users/{id}/deactivate on an already Inactive Client returns 409 Conflict
    Given an admin is authenticated
    And the client user "deact_dup" exists with status "INACTIVE"
    When the admin deactivates the client user "deact_dup"
    Then the response status is 409
    And the response is JSON with success flag false
    And the response message is "User is already inactive"
    And the response has no data
    And the stored client user "deact_dup" has status "INACTIVE"

  @api @TC_M1_API_012
  Scenario: Verify PATCH /api/admin/users/{id}/deactivate on Admin account (id=1) returns 404 Not Found
    Given an admin is authenticated
    When the admin deactivates user id "1"
    Then the response status is 404
    And the response is JSON with success flag false
    And the response message is "User not found"
    And the response has no data

  @api @TC_M1_API_013
  Scenario: Verify PATCH /api/admin/users/{id}/activate activates an Inactive Client user
    Given an admin is authenticated
    And the client user "act_ok" exists with status "INACTIVE"
    When the admin activates the client user "act_ok"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "User activated successfully."
    And the returned user data matches the client "act_ok" with status "ACTIVE"
    And the stored client user "act_ok" has status "ACTIVE"

  @api @TC_M1_API_014
  Scenario: Verify PATCH /api/admin/users/{id}/activate on an already Active Client returns 409 Conflict
    Given an admin is authenticated
    And the client user "act_dup" exists with status "ACTIVE"
    When the admin activates the client user "act_dup"
    Then the response status is 409
    And the response is JSON with success flag false
    And the response message is "User is already active"
    And the response has no data
    And the stored client user "act_dup" has status "ACTIVE"

  @api @TC_M1_API_015 @known-bug @BUG_DU_01
  Scenario: Verify deactivated Client's invalidated token is rejected on Admin APIs (/api/admin/dashboard/summary)
    Given an admin is authenticated
    And the client user "token_rev" exists with status "ACTIVE"
    And the client user "token_rev" logs in and stores a session token
    And the client user "token_rev" has been deactivated by the admin
    When the client requests the dashboard summary
    Then the response status is 401
    And the response is JSON with success flag false
    And the response message is "Your account is inactive. Please contact support."

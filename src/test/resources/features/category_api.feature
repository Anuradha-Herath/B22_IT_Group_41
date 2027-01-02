Feature: Admin Category Management API

  @api @TC_CAT_API_01
  Scenario: Create main category with valid name
    Given an admin is authenticated
    When the admin creates a main category named "M1Main"
    Then the response status is 201
    And the response message is "Category created successfully"
    And the saved category name is "M1Main"
    And the saved category has no parent
    And the saved category can be retrieved with name "M1Main"

  @api @TC_CAT_API_02
  Scenario: Create sub-category under valid main category
    Given an admin is authenticated
    And a main category named "M1Parent" exists
    When the admin creates a sub-category named "M1Sub" under "M1Parent"
    Then the response status is 201
    And the response message is "Category created successfully"
    And the saved category name is "M1Sub"
    And the saved category parent matches "M1Parent"
    And the saved category can be retrieved with name "M1Sub"

  @api @TC_CAT_API_03
  Scenario: Create category with leading and trailing spaces trimmed
    Given an admin is authenticated
    When the admin creates a main category named "  M1Trim  "
    Then the response status is 201
    And the response message is "Category created successfully"
    And the saved category name is "M1Trim"
    And the saved category has no parent

  @api @TC_CAT_API_04
  Scenario: Reject creating category with empty name
    Given an admin is authenticated
    When the admin creates a main category named ""
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "name" is "Category name is required"

  @api @TC_CAT_API_05
  Scenario: Reject creating category with name shorter than 3 characters
    Given an admin is authenticated
    When the admin creates a main category named "Ab"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "name" is "Category name must be between 3 and 10 characters"

  @api @TC_CAT_API_06
  Scenario: Reject creating category with name longer than 10 characters
    Given an admin is authenticated
    When the admin creates a main category named "TropicalPln"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "name" is "Category name must be between 3 and 10 characters"

  @api @TC_CAT_API_07
  Scenario: Reject duplicate category name under same parent
    Given an admin is authenticated
    And a main category named "M1Dup" exists
    When the admin creates a main category named "m1dup"
    Then the response status is 409
    And the response message is "Validation failed"
    And the error for field "name" is "Category name already exists"

  @api @TC_CAT_API_08
  Scenario: Reject creating category with non-existent parentId
    Given an admin is authenticated
    When the admin creates a sub-category named "M1BadPar" under "99999"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "parentId" is "Parent category not found"

  @api @TC_CAT_API_09
  Scenario: Reject creating sub-category under another sub-category
    Given an admin is authenticated
    And a main category named "M1Lvl1" exists
    And a sub-category named "M1Lvl2" exists under "M1Lvl1"
    When the admin creates a sub-category named "M1Lvl3" under "M1Lvl2"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "parentId" is "Parent category must be a main category"

  @api @TC_CAT_API_10
  Scenario: List categories with pagination, search and sort
    Given an admin is authenticated
    And a main category named "M1SrchB" exists
    And a main category named "M1SrchA" exists
    When the admin requests the category list with query "page=1&size=10&search=m1srch&sortBy=name&sortDir=asc"
    Then the response status is 200
    And the response message is "Categories retrieved successfully"
    And the returned category names are "M1SrchA" followed by "M1SrchB"

  @api @TC_CAT_API_11
  Scenario: Reject fetching category by non-existent ID
    Given an admin is authenticated
    When the admin requests category with id "99999"
    Then the response status is 404
    And the response message is "Category not found"

  @api @TC_CAT_API_12
  Scenario: Reject updating category to be its own parent
    Given an admin is authenticated
    And a main category named "M1Self" exists
    When the admin updates category "M1Self" with name "M1Self" and parent "M1Self"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "parentId" is "A category cannot be its own parent"

  @api @TC_CAT_API_13
  Scenario: Reject moving main category with sub-categories under another parent
    Given an admin is authenticated
    And a main category named "M1Move1" exists
    And a sub-category named "M1MoveSub" exists under "M1Move1"
    And a main category named "M1Move2" exists
    When the admin updates category "M1Move1" with name "M1Move1" and parent "M1Move2"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "parentId" is "A category with sub-categories cannot be moved under another category"

  @api @TC_CAT_API_14
  Scenario: Reject deleting category that has sub-categories
    Given an admin is authenticated
    And a main category named "M1HasSub" exists
    And a sub-category named "M1Child" exists under "M1HasSub"
    When the admin deletes category "M1HasSub"
    Then the response status is 409
    And the response message is "Category cannot be deleted because it has 1 sub-category."

  @api @TC_CAT_API_15
  Scenario: Delete unused category successfully
    Given an admin is authenticated
    And a main category named "M1Unused" exists
    When the admin deletes category "M1Unused"
    Then the response status is 200
    And the response message is "Category deleted successfully"
    And the category "M1Unused" no longer exists

  @api @TC_CAT_API_16
  Scenario: Reject accessing categories API without auth token
    Given no authentication token is provided
    When the admin requests the category list
    Then the response status is 401
    And the response message is "Authentication required"

  @api @TC_CAT_API_17
  Scenario: Reject accessing categories API with client token
    Given a client is authenticated
    When the client requests the category list
    Then the response status is 403
    And the response message is "You do not have permission to access this resource"

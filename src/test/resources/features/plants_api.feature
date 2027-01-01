@plants
Feature: Admin Plant API (Plant Management, SRS v2.2 section 6.4)
  As an administrator I manage plants through the Admin API,
  so the list, create, update and delete endpoints must follow the SRS rules.

  @api @TC_API_PL_001
  Scenario: Verify GET /api/admin/plants returns 10 plants per page sorted by name ascending by default
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And 11 plants with the name prefix "M2List" exist in the sub-category "M2Ferns"
    When the admin sends a GET request to "/api/admin/plants?search=M2List"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Plants retrieved successfully"
    And the plant list contains exactly the names "M2List 01, M2List 02, M2List 03, M2List 04, M2List 05, M2List 06, M2List 07, M2List 08, M2List 09, M2List 10"
    And the plant list shows page 1, size 10, total elements 11 and total pages 2

  @api @TC_API_PL_002
  Scenario: Verify GET /api/admin/plants filtered by a main category returns plants of all its sub-categories
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns, M2Cactus"
    And the main category "M2Outdoor" exists with the sub-categories "M2Flowers"
    And these plants exist:
      | name        | category  | price | quantity |
      | M2 Fern A   | M2Ferns   | 11.00 | 10       |
      | M2 Cactus A | M2Cactus  | 12.00 | 10       |
      | M2 Rose A   | M2Flowers | 13.00 | 10       |
    When the admin sends a GET request to "/api/admin/plants?categoryId=[category M2Indoor]"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Plants retrieved successfully"
    And the plant list contains the names "M2 Fern A, M2 Cactus A"
    And every plant in the plant list belongs to one of the sub-categories "M2Ferns, M2Cactus"
    But the plant list does not contain the names "M2 Rose A"

  @api @TC_API_PL_003
  Scenario: Verify GET /api/admin/plants returns 400 for an unsupported sortBy value
    Given an admin is authenticated
    When the admin sends a GET request to "/api/admin/plants?sortBy=category"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Invalid sortBy value. Allowed: name, price, quantity"
    And the response has no data

  @api @TC_API_PL_004
  Scenario: Verify GET /api/admin/plants/{id} returns the full details of an existing plant
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name       | category | price | quantity |
      | M2 Details | M2Ferns  | 15.00 | 10       |
    When the admin sends a GET request to "/api/admin/plants/[plant M2 Details]"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Plant retrieved successfully"
    And the plant data belongs to the plant "M2 Details"
    And the plant data shows the name "M2 Details", the category "M2Ferns", the price "15.00" and the quantity 10

  @api @TC_API_PL_005
  Scenario: Verify GET /api/admin/plants/{id} returns 404 for an unknown plant ID
    Given an admin is authenticated
    When the admin sends a GET request to "/api/admin/plants/999999"
    Then the response status is 404
    And the response is JSON with success flag false
    And the response message is "Plant not found"
    And the response has no data

  @api @TC_API_PA_006
  Scenario: Verify POST /api/admin/plants creates a plant, trims the name and saves the price with two decimals
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    When the admin sends a POST request to "/api/admin/plants" with the payload "plant_create_untrimmed_name.json" and the values:
      | name | categoryId | price | quantity |
      | M2 New Fern | [category M2Ferns] | 12.5 | 20 |
    Then the response status is 201
    And the response is JSON with success flag true
    And the response message is "Plant created successfully"
    And the plant data has a positive id
    And the plant data shows the name "M2 New Fern", the category "M2Ferns", the price "12.50" and the quantity 20

  @api @TC_API_PA_007
  Scenario: Verify POST /api/admin/plants returns 400 when price is 10000.01
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    When the admin sends a POST request to "/api/admin/plants" with the payload "plant_create.json" and the values:
      | name | categoryId | price | quantity |
      | M2 Price Max | [category M2Ferns] | 10000.01 | 5 |
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "price" is "Price cannot exceed 10000.00"
    But the number of plants named "M2 Price Max" is 0

  @api @TC_API_PA_008
  Scenario: Verify POST /api/admin/plants returns 400 when a main category is selected
    Given an admin is authenticated
    And the main category "M2Indoor" exists
    When the admin sends a POST request to "/api/admin/plants" with the payload "plant_create.json" and the values:
      | name | categoryId | price | quantity |
      | M2 Main Cat | [category M2Indoor] | 25.00 | 5 |
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "categoryId" is "Category must be a sub-category"
    But the number of plants named "M2 Main Cat" is 0

  @api @TC_API_PA_009
  Scenario: Verify POST /api/admin/plants returns 409 for a duplicate plant name with different case
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Cactus"
    And these plants exist:
      | name    | category | price | quantity |
      | M2 Aloe | M2Cactus | 30.00 | 8        |
    When the admin sends a POST request to "/api/admin/plants" with the payload "plant_create.json" and the values:
      | name | categoryId | price | quantity |
      | m2 aloe | [category M2Cactus] | 30.00 | 8 |
    Then the response status is 409
    And the response is JSON with success flag false
    And the error for field "name" is "Plant name already exists"
    But the number of plants named "M2 Aloe" is 1

  @api @TC_API_PA_010
  Scenario: Verify a Client token cannot create a plant through POST /api/admin/plants
    Given an admin is authenticated
    And a client is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    When the client sends a POST request to "/api/admin/plants" with the payload "plant_create.json" and the values:
      | name | categoryId | price | quantity |
      | M2 Client Add | [category M2Ferns] | 20.00 | 5 |
    Then the response status is 403
    And the response is JSON with success flag false
    And the response message is "You do not have permission to access this resource"
    But the number of plants named "M2 Client Add" is 0

  @api @TC_API_PE_011
  Scenario: Verify PUT /api/admin/plants/{id} updates a plant with the maximum price 10000.00 and quantity 0
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name       | category | price | quantity |
      | M2 Edit Me | M2Ferns  | 15.00 | 10       |
    When the admin sends a PUT request to "/api/admin/plants/[plant M2 Edit Me]" with the payload "plant_update.json" and the values:
      | name | categoryId | price | quantity |
      | M2 Edit Me | [category M2Ferns] | 10000.00 | 0 |
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Plant updated successfully"
    And the plant data belongs to the plant "M2 Edit Me"
    And the plant data shows the name "M2 Edit Me", the category "M2Ferns", the price "10000.00" and the quantity 0
    And the stored plant "M2 Edit Me" has price "10000.00" and quantity 0

  @api @TC_API_PE_012
  Scenario: Verify PUT /api/admin/plants/{id} returns 400 when quantity is -1
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name        | category | price | quantity |
      | M2 Qty Edit | M2Ferns  | 15.00 | 10       |
    When the admin sends a PUT request to "/api/admin/plants/[plant M2 Qty Edit]" with the payload "plant_update.json" and the values:
      | name | categoryId | price | quantity |
      | M2 Qty Edit | [category M2Ferns] | 15.00 | -1 |
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "quantity" is "Quantity cannot be negative"
    But the stored plant "M2 Qty Edit" has price "15.00" and quantity 10

  @api @TC_API_PD_013
  Scenario: Verify DELETE /api/admin/plants/{id} deletes a plant that has no sales records
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name         | category | price | quantity |
      | M2 Delete Me | M2Ferns  | 9.00  | 3        |
    When the admin sends a DELETE request to "/api/admin/plants/[plant M2 Delete Me]"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Plant deleted successfully"
    And the response has no data
    And the plant "M2 Delete Me" no longer exists

  @api @TC_API_PD_014
  Scenario: Verify DELETE /api/admin/plants/{id} returns 409 for a plant that has sales records
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M2 Sold Plant | M2Ferns  | 20.00 | 10       |
    And the plant "M2 Sold Plant" has been sold in a sale of quantity 1
    When the admin sends a DELETE request to "/api/admin/plants/[plant M2 Sold Plant]"
    Then the response status is 409
    And the response is JSON with success flag false
    And the response message is "Plant cannot be deleted because it has sales records."
    And the plant "M2 Sold Plant" still exists

  @api @TC_API_PS_015
  Scenario: Verify GET /api/admin/plants/in-stock returns only plants with stock greater than 0, sorted by name
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name      | category | price | quantity |
      | M2 Stock5 | M2Ferns  | 5.00  | 5        |
      | M2 Stock1 | M2Ferns  | 5.00  | 1        |
      | M2 Stock0 | M2Ferns  | 5.00  | 0        |
    When the admin sends a GET request to "/api/admin/plants/in-stock"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "In-stock plants retrieved successfully"
    And the in-stock list contains "M2 Stock1" with stock 1
    And the in-stock list contains "M2 Stock5" with stock 5
    And the in-stock list is sorted by name
    But the in-stock list does not contain "M2 Stock0"

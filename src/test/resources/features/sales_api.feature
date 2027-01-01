@sales_api
Feature: Admin Sales API
  As an administrator, I manage sales through the Admin API
  so that sale records, stock changes, access control, and errors follow SRS v2.2.

  @api @TC_API_SL_001
  Scenario: Return sales in pages of ten by default
    Given an admin is authenticated
    And a sales plant "M4 Paging API" priced "5.00" with stock 50 exists
    And 11 sales for the sales plant "M4 Paging API" are recorded
    When the admin requests the sales list
    Then the response status is 200
    And the response message is "Sales retrieved successfully"
    And the sales list contains at least 11 records and uses the default page size 10

  @api @TC_API_SL_002
  Scenario: List a newly recorded sale with its calculated values and UTC date
    Given an admin is authenticated
    And a sales plant "M4 List Check API" priced "12.50" with stock 10 exists
    When the admin records a sale of 3 for the sales plant "M4 List Check API"
    Then the response status is 201
    And the response message is "Sale completed successfully"
    And the sales response contains a sale for "M4 List Check API" with quantity 3, total price "37.50" and customer "Admin"
    And the sale response has a UTC sold date
    And the sales list contains the sale for "M4 List Check API" with quantity 3 and total price "37.50"

  @api @TC_API_SL_003
  Scenario: Reject an unauthenticated sales-list request
    Given no authentication token is provided
    When the admin requests the sales list
    Then the response status is 401
    And the response message is "Authentication required"

  @api @TC_API_SL_004
  Scenario: Reject a Client token on the Admin sales list
    Given a client is authenticated
    When the client requests the sales list
    Then the response status is 403
    And the response message is "You do not have permission to access this resource"

  @api @TC_API_SL_005
  Scenario: Reject an unsupported sales sort field
    Given an admin is authenticated
    When the admin requests sales with query "sortBy=invalidField"
    Then the response status is 400
    And the response message is "Invalid sortBy value. Allowed: soldDate, plantName, quantity, totalPrice"

  @api @TC_API_SN_006
  Scenario: Record a sale and reduce plant stock
    Given an admin is authenticated
    And a sales plant "M4 Sell Me API" priced "12.50" with stock 10 exists
    When the admin records a sale of 3 for the sales plant "M4 Sell Me API"
    Then the response status is 201
    And the response message is "Sale completed successfully"
    And the sales response contains a sale for "M4 Sell Me API" with quantity 3, total price "37.50" and customer "Admin"
    And the plant stock for "M4 Sell Me API" is 7

  @api @TC_API_SN_007
  Scenario: Sell all available stock and remove the plant from the in-stock lookup
    Given an admin is authenticated
    And a sales plant "M4 Full Stock API" priced "8.00" with stock 5 exists
    When the admin records a sale of 5 for the sales plant "M4 Full Stock API"
    Then the response status is 201
    And the response message is "Sale completed successfully"
    And the sales response contains a sale for "M4 Full Stock API" with quantity 5, total price "40.00" and customer "Admin"
    And the plant stock for "M4 Full Stock API" is 0
    And the in-stock plants do not contain "M4 Full Stock API"

  @api @TC_API_SN_008
  Scenario: Reject a sale above available stock without changing stock
    Given an admin is authenticated
    And a sales plant "M4 Over Stock API" priced "8.00" with stock 5 exists
    When the admin records a sale of 6 for the sales plant "M4 Over Stock API"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "quantity" is "Only 5 items available in stock"
    And the plant stock for "M4 Over Stock API" is 5

  @api @TC_API_SN_009
  Scenario: Reject a sale with quantity zero
    Given an admin is authenticated
    And a sales plant "M4 Qty Zero API" priced "10.00" with stock 10 exists
    When the admin records a sale of 0 for the sales plant "M4 Qty Zero API"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "quantity" is "Quantity must be greater than 0"
    And the plant stock for "M4 Qty Zero API" is 10

  @api @TC_API_SN_010
  Scenario: Reject a sale request with no plant ID
    Given an admin is authenticated
    When the admin creates a sale with payload "sale_quantity_only.json" and values:
      | quantity |
      | 2        |
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "plantId" is "Plant is required"

  @api @TC_API_SN_011 @known-bug @BUG_010
  Scenario: Return 404 for a sale request with a nonexistent plant ID
    Given an admin is authenticated
    When the admin creates a sale with payload "sale_create.json" and values:
      | plantId | quantity |
      | 999999  | 1        |
    Then the response status is 404
    And the response message is "Plant not found"

  @api @TC_API_SN_012
  Scenario: Reject a sale for a plant with no stock
    Given an admin is authenticated
    And a sales plant "M4 Edge0 API" priced "6.00" with stock 0 exists
    When the admin records a sale of 1 for the sales plant "M4 Edge0 API"
    Then the response status is 409
    And the response message is "This plant is out of stock"
    And the plant stock for "M4 Edge0 API" is 0

  @api @TC_API_SN_013
  Scenario: Reject a Client attempt to record an Admin sale
    Given an admin is authenticated
    And a client is authenticated
    And a sales plant "M4 Client Sale API" priced "10.00" with stock 10 exists
    When the client records a sale of 1 for the sales plant "M4 Client Sale API"
    Then the response status is 403
    And the response message is "You do not have permission to access this resource"
    And the plant stock for "M4 Client Sale API" is 10

  @api @TC_API_SD_014
  Scenario: Delete a sale and restore the sold quantity to stock
    Given an admin is authenticated
    And a sales plant "M4 Delete Sale API" priced "9.00" with stock 10 exists
    And the admin records a sale of 4 for the sales plant "M4 Delete Sale API"
    When the admin deletes the sale recorded for the sales plant "M4 Delete Sale API"
    Then the response status is 200
    And the response message is "Sale deleted successfully"
    And the plant stock for "M4 Delete Sale API" is 10
    And the sales list does not contain a sale for "M4 Delete Sale API"

  @api @TC_API_SD_015
  Scenario: Return 404 when deleting an unknown sale
    Given an admin is authenticated
    When the admin deletes sale id "999999"
    Then the response status is 404
    And the response message is "Sale not found"

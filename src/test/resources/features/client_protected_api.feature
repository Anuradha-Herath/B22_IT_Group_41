@m6 @api
Feature: Client Protected API
  As an authenticated Client, I can view buy information, purchase plants, review my purchases, and access my account.
  Requirements: SRS v2.2 sections 4.2, 4.5-4.9, 7.5 and 7.6.

  @TC_M6_API_001
  Scenario: Retrieve Buy Plant information for an in-stock plant
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Fern5 | M6Sub          | 12.50 | 5        |
    And a client is authenticated
    When the client requests Client buy-info for M6 plant "Fern5"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Purchase details retrieved successfully"
    And the buy-info response identifies M6 plant "Fern5" with unit price "12.50", stock 5, and out-of-stock false

  @TC_M6_API_002
  Scenario: Reject Buy Plant information request without a token
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Out0  | M6Sub          | 8.00  | 0        |
    When the guest requests Client buy-info for M6 plant "Out0"
    Then the response status is 401
    And the response is JSON with success flag false
    And the response message is "Authentication required"
    And the response has no data

  @TC_M6_API_003
  Scenario: Reject Buy Plant information request with an Admin token
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Fern5 | M6Sub          | 12.50 | 5        |
    When the admin requests Client buy-info for M6 plant "Fern5"
    Then the response status is 403
    And the response is JSON with success flag false
    And the response message is "You do not have permission to access this resource"
    And the response has no data

  @known-bug @BUG_224120V_001 @TC_M6_API_004
  Scenario: Purchase one in-stock plant successfully
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Buy1  | M6Sub          | 12.50 | 5        |
    And a client is authenticated
    When the Client purchases 1 of M6 plant "Buy1"
    Then the response status is 201
    And the response is JSON with success flag true
    And the response message is "Purchase completed successfully."
    And the purchase response identifies M6 plant "Buy1" with quantity 1, unit price "12.50", and total "12.50"
    And buy-info shows M6 plant "Buy1" with stock 4 and out-of-stock false
    And the Client purchase list contains M6 plant "Buy1" with quantity 1

  @known-bug @BUG_224120V_001 @TC_M6_API_005
  Scenario: Calculate purchase total for a quantity greater than one
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Buy2  | M6Sub          | 12.50 | 5        |
    And a client is authenticated
    When the Client purchases 2 of M6 plant "Buy2"
    Then the response status is 201
    And the response is JSON with success flag true
    And the response message is "Purchase completed successfully."
    And the purchase response identifies M6 plant "Buy2" with quantity 2, unit price "12.50", and total "25.00"
    And buy-info shows M6 plant "Buy2" with stock 3 and out-of-stock false

  @known-bug @BUG_224120V_001 @TC_M6_API_006
  Scenario: Allow purchasing exactly the available stock
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Last3 | M6Sub          | 7.25  | 3        |
    And a client is authenticated
    When the Client purchases 3 of M6 plant "Last3"
    Then the response status is 201
    And the response is JSON with success flag true
    And the response message is "Purchase completed successfully."
    And the purchase response identifies M6 plant "Last3" with quantity 3, unit price "7.25", and total "21.75"
    And buy-info shows M6 plant "Last3" with stock 0 and out-of-stock true

  @TC_M6_API_007
  Scenario: Reject purchase request with quantity omitted
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Valid | M6Sub          | 10.00 | 5        |
    And a client is authenticated
    When the Client submits purchase payload "client_purchase_missing_quantity.json" for plant alias "Valid" with quantity ""
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "quantity" is "Quantity is required"
    And the rejected purchase left M6 plant "Valid" at stock 5

  @TC_M6_API_008
  Scenario: Reject purchase request with plantId omitted
    Given an admin is authenticated
    And a client is authenticated
    When the Client submits purchase payload "client_purchase_missing_plant.json" for plant alias "" with quantity "1"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "plantId" is "Plant is required"
    And the response has no data

  @TC_M6_API_009
  Scenario: Reject a purchase quantity of zero
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Valid | M6Sub          | 10.00 | 5        |
    And a client is authenticated
    When the Client submits purchase payload "sale_create.json" for plant alias "Valid" with quantity "0"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "quantity" is "Quantity must be greater than 0"
    And the rejected purchase left M6 plant "Valid" at stock 5

  @TC_M6_API_010
  Scenario: Reject a fractional purchase quantity with a field-specific error
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Valid | M6Sub          | 10.00 | 5        |
    And a client is authenticated
    When the Client submits purchase payload "sale_create.json" for plant alias "Valid" with quantity "1.5"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the response contains only the "quantity" validation error "Quantity must be a whole number"
    And the rejected purchase left M6 plant "Valid" at stock 5

  @TC_M6_API_011
  Scenario: Reject a purchase quantity greater than available stock
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Low2  | M6Sub          | 8.00  | 2        |
    And a client is authenticated
    When the Client purchases 3 of M6 plant "Low2"
    Then the response status is 400
    And the response is JSON with success flag false
    And the response message is "Validation failed"
    And the error for field "quantity" is "Only 2 items available in stock"
    And the rejected purchase left M6 plant "Low2" at stock 2

  @TC_M6_API_012
  Scenario: Reject a purchase when the plant is out of stock
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | Out0  | M6Sub          | 8.00  | 0        |
    And a client is authenticated
    When the Client purchases 1 of M6 plant "Out0"
    Then the response status is 409
    And the response is JSON with success flag false
    And the response message is "This plant is out of stock"
    And the rejected purchase left M6 plant "Out0" at stock 0

  @TC_M6_API_013
  Scenario: Return only the authenticated Client's purchases in default order
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias  | category      | price | quantity |
      | OwnA   | M6Sub          | 10.00 | 5        |
      | OtherB | M6Sub          | 11.00 | 5        |
    And a client is authenticated
    And the configured second Client account is authenticated
    And the Client has purchased 1 from M6 plant "OtherB"
    And the second Client has purchased 1 from M6 plant "OwnA"
    When the second Client requests My Purchases with query ""
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Purchases retrieved successfully"
    And My Purchases page is 1 with size 10 and total 1
    And My Purchases contains only M6 plant "OwnA" and excludes M6 plant "OtherB"

  @TC_M6_API_014
  Scenario: Sort and paginate Client purchases by plant name
    Given an admin is authenticated
    And the main category "M6Main" exists with the sub-categories "M6Sub"
    And the following M6 test plants exist:
      | alias | category      | price | quantity |
      | SortA | M6Sub          | 10.00 | 5        |
      | SortB | M6Sub          | 11.00 | 5        |
      | SortC | M6Sub          | 12.00 | 5        |
    And the configured second Client account is authenticated
    And the second Client has purchased 1 from M6 plant "SortC"
    And the second Client has purchased 1 from M6 plant "SortA"
    And the second Client has purchased 1 from M6 plant "SortB"
    When the second Client requests My Purchases with query "page=1&size=2&sortBy=plantName&sortDir=asc"
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Purchases retrieved successfully"
    And My Purchases page is 1 with size 2 and total 3
    And My Purchases is ordered by M6 plants "SortA, SortB"

  @TC_M6_API_015
  Scenario: Retrieve the account belonging to the authenticated Client
    Given a client is authenticated
    When the Client requests their account
    Then the response status is 200
    And the response is JSON with success flag true
    And the response message is "Account details retrieved successfully"
    And the account response matches the authenticated Client

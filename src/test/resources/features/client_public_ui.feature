@client-public-ui
Feature: Client Public UI (M5 workbook cases, SRS v2.2 sections 3.4 and 7.3)
  As a Guest or Client, I can register, navigate the public catalog and inspect plant details.

  @ui @TC_UI_CP_001 @M5-UI-001
  Scenario: Redirect the Client root to the Plant Catalog
    Given the Client application is available
    When a Guest opens the Client root URL
    Then the Guest is redirected to Client Plant Catalog
    And the Client page title is "Plant Catalog | QA Training App"
    And the Client catalog heading is "Plant Catalog"

  @ui @TC_UI_CP_002 @M5-UI-002
  Scenario: Display Guest header navigation
    Given a Guest opens the Client Plant Catalog
    When the Guest views the Client header
    Then the Client header shows the Guest navigation

  @ui @TC_UI_CP_003 @M5-UI-003
  Scenario: Display all masked Client registration fields
    Given a Guest opens the Client Registration page
    When the Guest views the Client registration form
    Then the Registration form shows the mandatory labels "Full Name, Email, Username, Password, Confirm Password"
    And the Client registration password fields are masked

  @ui @TC_UI_CP_004 @M5-UI-004
  Scenario: Register a Client using valid M5 workbook values
    Given a Guest opens the Client Registration page
    When the Guest submits the approved M5-UI-004 workbook registration sample
    Then the Client page address is "/client/login"
    And the Client page alert is "Registration successful. Please log in."
    And the Guest is not logged in to the Client App

  @ui @TC_UI_CP_005 @M5-UI-005
  Scenario: Show required errors for blank Client registration fields
    Given a Guest opens the Client Registration page
    When the Guest submits an empty Client registration form
    Then the Client registration field errors are:
      | field           | message                         |
      | Full Name       | Full name is required           |
      | Email           | Email is required               |
      | Username        | Username is required            |
      | Password        | Password is required            |
      | Confirm Password| Please confirm your password    |

  @ui @TC_UI_CP_006 @M5-UI-006
  Scenario: Validate Client Full Name length boundaries
    Given a Guest opens the Client Registration page
    When the Guest submits a Client registration form with "Full Name" set to "A"
    Then the Client registration field "Full Name" has red error "Full name must be between 2 and 50 characters"
    And the Guest submits a Client registration form with "Full Name" set to "MMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMM"
    And the Client registration field "Full Name" has red error "Full name must be between 2 and 50 characters"

  @ui @TC_UI_CP_007 @M5-UI-007
  Scenario: Validate Client Email syntax and maximum length
    Given a Guest opens the Client Registration page
    When the Guest submits a Client registration form with an invalid email
    Then the Client registration field "Email" has red error "Please enter a valid email address"
    And the Guest submits a Client registration form with a 101-character email
    And the Client registration field "Email" has red error "Email must not exceed 100 characters"

  @ui @TC_UI_CP_008 @M5-UI-008
  Scenario: Validate Client Username length and allowed characters
    Given a Guest opens the Client Registration page
    When the Guest submits a Client registration form with "Username" set to "abc"
    Then the Client registration field "Username" has red error "Username must be between 4 and 20 characters"
    And the Guest submits a Client registration form with a 21-character username
    And the Client registration field "Username" has red error "Username must be between 4 and 20 characters"
    And the Guest submits a Client registration form with "Username" set to "john!"
    And the Client registration field "Username" has red error "Username can only contain letters, numbers and underscores"

  @ui @TC_UI_CP_009 @M5-UI-009
  Scenario: Validate Client Password length and complexity
    Given a Guest opens the Client Registration page
    When the Guest submits a Client registration form with "Password" set to "Short1A"
    Then the Client registration field "Password" has red error "Password must be between 8 and 20 characters"
    And the Guest submits a Client registration form with a 21-character password
    And the Client registration field "Password" has red error "Password must be between 8 and 20 characters"
    And the Guest submits a Client registration form with "Password" set to "PASSWORD1"
    And the Client registration field "Password" has red error "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @ui @TC_UI_CP_010 @M5-UI-010
  Scenario: Reject mismatched Client password confirmation
    Given a Guest opens the Client Registration page
    When the Guest submits a Client registration with password "Member5@123" and confirmation "Different5@123"
    Then the Client registration field "Confirm Password" has red error "Passwords do not match"

  @ui @TC_UI_CP_011 @M5-UI-011 @requires-M5-UI-004
  Scenario: Reject case-insensitive duplicate username and email
    Given a Guest opens the Client Registration page
    When the Guest submits a duplicate username from M5-UI-004 in uppercase
    Then the Client registration field "Username" has red error "Username is already taken"
    And the Guest submits a duplicate email from M5-UI-004 in uppercase
    And the Client registration field "Email" has red error "Email is already registered"

  @ui @TC_UI_CP_012 @M5-UI-012
  Scenario: Trim Client Registration text fields
    Given a Guest opens the Client Registration page
    When the Guest submits the approved M5-UI-012 workbook registration sample
    Then the Client page address is "/client/login"
    And the Client page alert is "Registration successful. Please log in."
    And the Guest is not logged in to the Client App

  @ui @TC_UI_CP_013 @M5-UI-013
  Scenario: Redirect an active Client away from Registration
    Given the configured Client credentials are available
    When an active configured Client opens the Client Registration page
    Then the Client page address is "/client/plants"
    And the Registration form is not displayed

  @ui @plants @TC_UI_CP_014 @M5-UI-014
  Scenario: Display and use the paginated Client Plant Catalog
    Given an admin is authenticated
    And the main category "M5Main" exists with the sub-categories "M5LeafA, M5LeafB"
    And these plants exist:
      | name             | category | price | quantity |
      | M5 UI14 Plant 01 | M5LeafA  | 13.00 | 10       |
      | M5 UI14 Plant 02 | M5LeafA  | 12.00 | 10       |
      | M5 UI14 Plant 03 | M5LeafA  | 11.00 | 10       |
      | M5 UI14 Plant 04 | M5LeafA  | 10.00 | 10       |
      | M5 UI14 Plant 05 | M5LeafA  | 9.00  | 10       |
      | M5 UI14 Plant 06 | M5LeafA  | 8.00  | 10       |
      | M5 UI14 Plant 07 | M5LeafA  | 7.00  | 10       |
      | M5 UI14 Plant 08 | M5LeafA  | 6.00  | 10       |
      | M5 UI14 Plant 09 | M5LeafB  | 5.00  | 10       |
      | M5 UI14 Plant 10 | M5LeafB  | 4.00  | 10       |
      | M5 UI14 Plant 11 | M5LeafB  | 3.00  | 10       |
      | M5 UI14 Plant 12 | M5LeafB  | 2.00  | 10       |
      | M5 UI14 Plant 13 | M5LeafB  | 1.00  | 10       |
    When a Guest opens the Client Plant Catalog
    Then the Client catalog heading is "Plant Catalog"
    And a Guest searches the Client catalog for "m5 ui14 plant" using Search
    And the Client catalog summary is "Showing 1–12 of 13 plants"
    And the Client catalog shows 12 cards
    And the first Client catalog plant is "M5 UI14 Plant 01"
    And the Client catalog card "M5 UI14 Plant 01" shows its icon, link, category path, price and stock badge
    And the Client catalog supports the next page
    And a Guest searches the Client catalog for "M5 UI14 PLANT" by pressing Enter
    And the Client catalog summary is "Showing 1–12 of 13 plants"
    And a Guest filters the Client catalog by category "All M5Main"
    And the Client catalog shows 12 cards
    And the selected Client category is "All M5Main"
    And a Guest filters the Client catalog by category "M5LeafB"
    And the Client catalog shows 5 cards
    And the selected Client category is "M5LeafB"
    And the Guest sorts the Client catalog by "Name (A to Z)" and the first plant is "M5 UI14 Plant 09"
    And the Guest sorts the Client catalog by "Name (Z to A)" and the first plant is "M5 UI14 Plant 13"
    And the Guest sorts the Client catalog by "Price (low to high)" and the first plant is "M5 UI14 Plant 13"
    And the Guest sorts the Client catalog by "Price (high to low)" and the first plant is "M5 UI14 Plant 09"
    And a Guest searches the Client catalog for "m5 ui14 plant" using Search
    And a Guest filters the Client catalog by category "All M5Main"
    And a Guest sorts the Client catalog by "Price (high to low)"
    And a Guest opens the next page of the Client catalog
    And the Client catalog has 13 results on page 2 displaying 1 cards
    And reloading the Client catalog restores search "m5 ui14 plant", category "All M5Main", sort "Price (high to low)" and page 2
    And opening "M5 UI14 Plant 13" and using browser Back restores the current Client catalog state
    And a Guest resets the Client catalog filters
    And the Client catalog filters are reset to defaults

  @ui @plants @TC_UI_CP_015 @M5-UI-015 @known-bug @BUG_CP_01
  Scenario: Verify Client stock states, Plant Details and unknown IDs
    Given an admin is authenticated
    And the main category "M5StMain" exists with the sub-categories "M5StA, M5StB"
    And these plants exist:
      | name         | category | price | quantity |
      | M5 UI15 Stock 01 | M5StA    | 1.00  | 0        |
      | M5 UI15 Stock 02 | M5StA    | 2.00  | 3        |
      | M5 UI15 Stock 03 | M5StB    | 3.00  | 6        |
      | M5 UI15 Stock 04 | M5StA    | 4.00  | 10       |
      | M5 UI15 Stock 05 | M5StB    | 5.00  | 10       |
      | M5 UI15 Stock 06 | M5StA    | 6.00  | 10       |
      | M5 UI15 Stock 07 | M5StB    | 7.00  | 10       |
      | M5 UI15 Stock 08 | M5StA    | 8.00  | 10       |
      | M5 UI15 Stock 09 | M5StB    | 9.00  | 10       |
      | M5 UI15 Stock 10 | M5StA    | 10.00 | 10       |
      | M5 UI15 Stock 11 | M5StB    | 11.00 | 10       |
      | M5 UI15 Stock 12 | M5StA    | 12.00 | 10       |
      | M5 UI15 Stock 13 | M5StB    | 13.00 | 10       |
    When a Guest opens the Client Plant Catalog
    Then Client stock states, Plant Details, catalog restoration and missing-plant states match the SRS

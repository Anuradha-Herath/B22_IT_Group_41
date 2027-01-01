@plants
Feature: Admin Plant pages (Plant Management, SRS v2.2 section 6.4)
  As an administrator I manage plants in the Admin App,
  so the Plants list, Add Plant and Edit Plant pages must follow the SRS rules.

  @ui @TC_UI_PL_001
  Scenario: Verify that a visitor who is not logged in is redirected to the Admin login page from /admin/plants
    Given the app is running
    When the visitor opens the Plants page
    Then the page address is "/admin/login"
    And the browser tab title is "Admin Login | QA Training App"
    And the page shows the text "Admin Login"
    And the plant table is not displayed

  @ui @TC_UI_PL_002 @known-bug @BUG_003
  Scenario: Verify that the Low badge is shown for quantity 4 and not shown for quantity 5
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name    | category | price | quantity |
      | M2 Low4 | M2Ferns  | 12.5  | 4        |
      | M2 Low5 | M2Ferns  | 20    | 5        |
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin searches the plants for "M2 Low"
    Then the plant table has the columns "Name, Category, Price, Quantity, Actions"
    And the plant list rows are:
      | name    | category | main category | price | quantity | low badge |
      | M2 Low4 | M2Ferns  | M2Indoor      | 12.50 | 4        | shown     |
      | M2 Low5 | M2Ferns  | M2Indoor      | 20.00 | 5        | hidden    |

  @ui @TC_UI_PL_003
  Scenario: Verify that plant search is partial and case-insensitive
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And the main category "M2Outdoor" exists with the sub-categories "M2Flowers"
    And these plants exist:
      | name      | category  | price | quantity |
      | M2 Fern A | M2Ferns   | 11.00 | 10       |
      | M2 Rose A | M2Flowers | 13.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin searches the plants for "M2 FERN" by pressing Enter
    Then these fields contain:
      | field  | value   |
      | Search | M2 FERN |
    And the plant list shows the plants "M2 Fern A"
    And the page shows the text "Showing 1 of 1 plant"
    But the plant list does not show the plants "M2 Rose A"

  @ui @TC_UI_PL_004
  Scenario: Verify that filtering by a main category shows the plants of all its sub-categories
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns, M2Cactus"
    And the main category "M2Outdoor" exists with the sub-categories "M2Flowers"
    And these plants exist:
      | name        | category  | price | quantity |
      | M2 Fern A   | M2Ferns   | 11.00 | 10       |
      | M2 Cactus A | M2Cactus  | 12.00 | 10       |
      | M2 Rose A   | M2Flowers | 13.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin filters the plants by the category "All M2Indoor"
    Then the category dropdown starts with the option "All"
    And the category dropdown groups include "M2Indoor, M2Outdoor" in that order
    And the category dropdown shows the selected option "All M2Indoor"
    And the plant list shows the plants "M2 Fern A, M2 Cactus A"
    But the plant list does not show the plants "M2 Rose A"

  @ui @TC_UI_PL_005 @known-bug @BUG_002
  Scenario: Verify that the plant list shows 10 plants per page sorted by name ascending by default
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And 11 plants with the name prefix "M2List" exist in the sub-category "M2Ferns"
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin searches the plants for "M2List"
    Then the plant list shows exactly the plants "M2List 01, M2List 02, M2List 03, M2List 04, M2List 05, M2List 06, M2List 07, M2List 08, M2List 09, M2List 10"
    And the page shows the text "Showing 1–10 of 11 plants"
    And the admin opens the next page of plants
    And the plant list shows exactly the plants "M2List 11"
    And the page shows the text "Showing 11 of 11 plants"

  @ui @TC_UI_PL_006
  Scenario: Verify that "No plants found" is displayed when a search matches no plant
    Given an admin is authenticated
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin searches the plants for "zzM2None"
    Then these fields contain:
      | field  | value    |
      | Search | zzM2None |
    And the page shows the text "No plants found"
    And the plant list shows no rows

  @ui @TC_UI_PL_007
  Scenario: Verify that confirming Delete removes a plant with no sales records
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name         | category | price | quantity |
      | M2 Delete Me | M2Ferns  | 9.00  | 3        |
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    And the admin searches the plants for "M2 Delete Me"
    When the admin chooses to delete the plant "M2 Delete Me"
    Then the delete dialog asks about the plant "M2 Delete Me"
    And the number of plants named "M2 Delete Me" is 1
    And the admin confirms the deletion
    And the alert message "Plant deleted successfully" is displayed
    And the page shows the text "No plants found"
    And the number of plants named "M2 Delete Me" is 0

  @ui @TC_UI_PL_008
  Scenario: Verify that a plant with sales records cannot be deleted
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M2 Sold Plant | M2Ferns  | 20.00 | 10       |
    And the plant "M2 Sold Plant" has been sold in a sale of quantity 1
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    And the admin searches the plants for "M2 Sold Plant"
    When the admin chooses to delete the plant "M2 Sold Plant"
    Then the delete dialog asks about the plant "M2 Sold Plant"
    And the admin confirms the deletion
    And the alert message "Plant cannot be deleted because it has sales records." is displayed
    And the plant list rows are:
      | name          | category | main category | price | quantity | low badge |
      | M2 Sold Plant | M2Ferns  | M2Indoor      | 20.00 | 9        | hidden    |

  @ui @TC_UI_PA_009
  Scenario: Verify that an Admin can add a plant with valid data and the price is shown with two decimals
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns, M2Cactus"
    And the main category "M2Outdoor" exists with the sub-categories "M2Flowers"
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    When the admin chooses to add a plant
    Then the page address is "/admin/plants/add"
    And the page heading is "Add Plant"
    And the breadcrumb link "Plants" is shown
    And the plant form lists the mandatory fields "Plant Name, Category, Price, Quantity"
    And the category dropdown starts with the option "Select a category"
    And the category dropdown groups include "M2Indoor, M2Outdoor" in that order
    And the admin submits the plant form with name "M2 New Fern", category "M2Ferns", price "12.5" and quantity "20"
    And the alert message "Plant created successfully" is displayed
    And the page address is "/admin/plants"
    And the plant list rows are:
      | name        | category | main category | price | quantity | low badge |
      | M2 New Fern | M2Ferns  | M2Indoor      | 12.50 | 20       | hidden    |

  @ui @TC_UI_PA_010
  Scenario: Verify that all mandatory field messages are shown when the Add Plant form is submitted empty
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And the admin is logged in to the Admin App
    And the admin opens the Add Plant page
    When the admin submits the empty plant form
    Then the plant form shows these errors:
      | field      | message                |
      | Plant Name | Plant name is required |
      | Category   | Category is required   |
      | Price      | Price is required      |
      | Quantity   | Quantity is required   |
    And the category dropdown shows the selected option "Select a category"
    And the page address is "/admin/plants/add"
    And no new plant has been created

  @ui @TC_UI_PA_011
  Scenario: Verify that a plant name of 26 characters is rejected
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And the admin is logged in to the Admin App
    And the admin opens the Add Plant page
    When the admin submits the plant form with name "M2 Plant Name Twentysix Ch", category "M2Ferns", price "10.00" and quantity "5"
    Then the plant form shows these errors:
      | field      | message                                       |
      | Plant Name | Plant name must be between 3 and 25 characters |
    And these fields contain:
      | field      | value                      |
      | Plant Name | M2 Plant Name Twentysix Ch |
    And no new plant has been created

  @ui @TC_UI_PA_012 @known-bug @BUG_001
  Scenario: Verify that a price of 0 is rejected
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And the admin is logged in to the Admin App
    And the admin opens the Add Plant page
    When the admin submits the plant form with name "M2 Zero Price", category "M2Ferns", price "0" and quantity "5"
    Then the plant form shows these errors:
      | field | message                      |
      | Price | Price must be greater than 0 |
    And no new plant has been created

  @ui @TC_UI_PA_013
  Scenario: Verify that a decimal quantity is rejected
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And the admin is logged in to the Admin App
    And the admin opens the Add Plant page
    When the admin submits the plant form with name "M2 Half Qty", category "M2Ferns", price "15.00" and quantity "2.5"
    Then the plant form shows these errors:
      | field    | message                         |
      | Quantity | Quantity must be a whole number |
    And these fields contain:
      | field    | value |
      | Quantity | 2.5   |
    And no new plant has been created

  @ui @TC_UI_PE_014
  Scenario: Verify that the Edit Plant page loads the current values and saves an updated price
    Given an admin is authenticated
    And the main category "M2Indoor" exists with the sub-categories "M2Ferns"
    And these plants exist:
      | name       | category | price | quantity |
      | M2 Edit Me | M2Ferns  | 15.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the Plants page
    And the admin searches the plants for "M2 Edit Me"
    When the admin chooses to edit the plant "M2 Edit Me"
    Then the Edit Plant page of the plant "M2 Edit Me" is shown
    And the page heading is "Edit Plant"
    And the breadcrumb link "Plants" is shown
    And these fields contain:
      | field      | value      |
      | Plant Name | M2 Edit Me |
      | Price      | 15.00      |
      | Quantity   | 10         |
    And the category dropdown shows the selected option "M2Ferns"
    And the admin saves the plant with the new price "18.75"
    And the alert message "Plant updated successfully" is displayed
    And the page address is "/admin/plants"
    And the plant list rows are:
      | name       | category | main category | price | quantity | low badge |
      | M2 Edit Me | M2Ferns  | M2Indoor      | 18.75 | 10       | hidden    |

  @ui @TC_UI_PE_015
  Scenario: Verify that the Edit Plant page displays "Plant not found" for an unknown plant ID
    Given an admin is authenticated
    And the admin is logged in to the Admin App
    When the admin opens the Edit Plant page for the plant id "999999"
    Then the page shows the text "Plant not found"
    And the button "Back to Plants" is displayed
    And the plant form is not displayed

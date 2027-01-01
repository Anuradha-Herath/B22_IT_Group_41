@sales-ui @plants
Feature: Admin Sales Management UI (SRS v2.2 section 6.5)

  @ui @TC_UI_SL_001
  Scenario Outline: Redirect visitors from Sales pages to Admin login
    Given the app is running
    When the visitor opens the "<page>" page
    Then the page address is "/admin/login"
    And the sales page does not display sale data
    And the Sell Plant form is not displayed

    Examples:
      | page       |
      | Sales      |
      | Sell Plant |

  @ui @TC_UI_SL_002
  Scenario: Display a recorded sale with quantity, total, Sri Lanka date and Admin badge
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M4 List Check | M4Ferns  | 12.50 | 10       |
    And the plant "M4 List Check" has an Admin sale of quantity 3
    And the admin is logged in to the Admin App
    When the admin opens the "Sales" page
    Then the sales page has columns "Plant, Quantity, Total price, Sold date, Customer, Actions"
    And the sales list shows "M4 List Check" with quantity "3" and total "37.50"
    And the sale for "M4 List Check" shows a Sri Lanka date and the Admin badge

  @ui @TC_UI_SL_003
  Scenario: Show 10 sales per page and no repeated rows on the next page
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And 11 uniquely named paging plants each have one Admin sale
    And the admin is logged in to the Admin App
    And the admin opens the "Sales" page
    When the admin opens the next sales page
    Then page one of sales showed 10 rows with a summary for at least 11 sales
    And the next sales page has rows without repeating page one

  @ui @TC_UI_SL_004
  Scenario: Open the Sell Plant form from the Sales list
    Given the admin is logged in to the Admin App
    And the admin opens the "Sales" page
    When the admin chooses Sell Plant
    Then the page address is "/admin/sales/new"
    And the Sell Plant form is displayed with its Sales breadcrumb and controls

  @ui @TC_UI_SL_005
  Scenario: Cancel deleting a sale and preserve its stock
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M4 Cancel Del | M4Ferns  | 6.00  | 10       |
    And the plant "M4 Cancel Del" has an Admin sale of quantity 2
    And the admin is logged in to the Admin App
    And the admin opens the "Sales" page
    When the admin cancels deleting the sale of plant "M4 Cancel Del"
    Then the sale delete dialog asked about "M4 Cancel Del" and promised stock restoration
    And the sale delete dialog is closed
    And the sales list shows "M4 Cancel Del" with quantity "2" and total "12.00"
    And the admin checks plant "M4 Cancel Del" stock is 8

  @ui @TC_UI_SL_006
  Scenario: Confirm deleting a sale and restore stock
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name           | category | price | quantity |
      | M4 Delete Sale | M4Ferns  | 9.00  | 10       |
    And the plant "M4 Delete Sale" has an Admin sale of quantity 4
    And the admin is logged in to the Admin App
    And the admin opens the "Sales" page
    When the admin confirms deleting the sale of plant "M4 Delete Sale"
    Then the sale delete dialog asked about "M4 Delete Sale" and promised stock restoration
    And the alert message "Sale deleted successfully" is displayed
    And the sales list does not include "M4 Delete Sale"
    And the admin checks plant "M4 Delete Sale" stock is 10

  @ui @TC_UI_SN_007
  Scenario: List only in-stock plants in the Sell Plant dropdown in name order
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name     | category | price | quantity |
      | M4 Edge5 | M4Ferns  | 5.00  | 5        |
      | M4 Edge1 | M4Ferns  | 5.00  | 1        |
      | M4 Edge0 | M4Ferns  | 5.00  | 0        |
    And the admin is logged in to the Admin App
    When the admin opens the "Sell Plant" page
    Then the Plant dropdown includes "M4 Edge1" and excludes "M4 Edge0"
    And the Plant dropdown includes "M4 Edge5" and excludes "M4 Edge0"
    And the Sell Plant options list "M4 Edge1" before "M4 Edge5"

  @ui @TC_UI_SN_008 @known-bug @BUG_011
  Scenario: Clear stale quantity validation when valid sale values are entered
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M4 Over Stock | M4Ferns  | 8.00  | 5        |
      | M4 Sell Me    | M4Ferns  | 12.50 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits an over-stock sale of "M4 Over Stock" with quantity "6" and corrects it to "M4 Sell Me" with quantity "3"
    Then the captured quantity field showed red error "Only 5 items available in stock"
    And the quantity validation message was cleared
    And the captured sale total summary was "Unit price 12.50 × 3 = Total 37.50"
    And the page address is "/admin/sales"
    And the alert message "Sale completed successfully" is displayed
    And the sales list shows "M4 Sell Me" with quantity "3" and total "37.50"
    And the admin checks plant "M4 Sell Me" stock is 7

  @ui @TC_UI_SN_009
  Scenario: Show required field messages when submitting an empty Sell Plant form
    Given the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits an empty sale form
    Then the sales form shows these errors:
      | field    | message              |
      | Plant    | Plant is required    |
      | Quantity | Quantity is required |
    And the page address is "/admin/sales/new"
    And no new sale was created

  @ui @TC_UI_SN_010
  Scenario: Reject quantity zero and leave plant stock unchanged
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name        | category | price | quantity |
      | M4 Qty Zero | M4Ferns  | 10.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits a sale for "M4 Qty Zero" with quantity "0"
    Then the quantity field shows red error "Quantity must be greater than 0"
    And the page address is "/admin/sales/new"
    And no new sale was created
    And the sales list does not include "M4 Qty Zero"
    And the admin checks plant "M4 Qty Zero" stock is 10

  @ui @TC_UI_SN_011
  Scenario: Reject a sale quantity one above available stock
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M4 Over Stock | M4Ferns  | 8.00  | 5        |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits a sale for "M4 Over Stock" with quantity "6"
    Then the quantity field shows red error "Only 5 items available in stock"
    And the page address is "/admin/sales/new"
    And no new sale was created
    And the sales list does not include "M4 Over Stock"
    And the admin checks plant "M4 Over Stock" stock is 5

  @ui @TC_UI_SN_012
  Scenario: Accept selling all available stock and remove the plant from Sell Plant options
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name          | category | price | quantity |
      | M4 Full Stock | M4Ferns  | 8.00  | 5        |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits a sale for "M4 Full Stock" with quantity "5"
    Then the page address is "/admin/sales"
    And the alert message "Sale completed successfully" is displayed
    And the sales list shows "M4 Full Stock" with quantity "5" and total "40.00"
    And the Plant dropdown no longer includes "M4 Full Stock"

  @ui @TC_UI_SN_013
  Scenario: Accept the minimum valid sale quantity of one
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name       | category | price | quantity |
      | M4 Qty One | M4Ferns  | 7.25  | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits a sale for "M4 Qty One" with quantity "1"
    Then the page address is "/admin/sales"
    And the alert message "Sale completed successfully" is displayed
    And the sales list shows "M4 Qty One" with quantity "1" and total "7.25"

  @ui @TC_UI_SN_014
  Scenario: Reject a decimal sale quantity and keep stock unchanged
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name        | category | price | quantity |
      | M4 Half Qty | M4Ferns  | 10.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin submits a sale for "M4 Half Qty" with quantity "1.5"
    Then the quantity field shows red error "Quantity must be a whole number"
    And the page address is "/admin/sales/new"
    And no new sale was created
    And the sales list does not include "M4 Half Qty"
    And the admin checks plant "M4 Half Qty" stock is 10

  @ui @TC_UI_SN_015
  Scenario: Cancel a new sale without changing stock
    Given an admin is authenticated
    And the main category "M4Indoor" exists with the sub-categories "M4Ferns"
    And these plants exist:
      | name           | category | price | quantity |
      | M4 Cancel Sale | M4Ferns  | 10.00 | 10       |
    And the admin is logged in to the Admin App
    And the admin opens the "Sell Plant" page
    When the admin cancels a new sale for "M4 Cancel Sale" with quantity "2"
    Then the page address is "/admin/sales"
    And no success alert is displayed
    And the sales list does not include "M4 Cancel Sale"
    And the admin checks plant "M4 Cancel Sale" stock is 10

@m6-ui @ui
Feature: Client Protected UI
  As an authenticated Client, I can inspect purchase details, complete purchases and review my own purchase history.
  Requirements: SRS v2.2 sections 2.4, 2.5, 6.5.1, 7.5 and 7.6.

  @TC_M6_UI_001
  Scenario: Display current plant and purchase details on the Buy Plant page
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Fern  | 12.50 | 5        |
    When the Client opens the M6 Buy Plant page for "Fern"
    Then the M6 Buy Plant page identifies "Fern" at unit price "12.50" with stock 5
    And the purchase quantity is "1"
    And Confirm Purchase is enabled

  @TC_M6_UI_002
  Scenario: Default purchase quantity and calculate the total price
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Total | 12.50 | 5        |
    When the Client opens the M6 Buy Plant page for "Total" and changes quantity to "3"
    Then the initial quantity was "1" and initial total was "12.50"
    And the purchase quantity is "3" and total price is "37.50"

  @known-bug @BUG_224120V_001 @TC_M6_UI_003
  Scenario: Complete one purchase and prevent duplicate submission
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Buy2  | 12.50 | 5        |
    When the Client confirms purchase quantity "2" twice quickly for M6 plant "Buy2"
    Then the Client page address is "/client/purchases"
    And the Client page alert is "Purchase completed successfully."
    And exactly one M6 Client purchase exists for plant "Buy2" with quantity 2 and total "25.00"
    And M6 plant "Buy2" has available stock 3

  @TC_M6_UI_004
  Scenario: Require a quantity on the Buy Plant page
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias   | price | quantity |
      | Required| 12.50 | 5        |
    When the Client submits a blank purchase quantity for M6 plant "Required"
    Then the purchase quantity error is "Quantity is required"
    And the Client remains on the M6 Buy Plant page for "Required"
    And no M6 Client purchase exists for plant "Required"
    And M6 plant "Required" has available stock 5

  @TC_M6_UI_005
  Scenario: Reject a fractional purchase quantity and show an invalid total placeholder
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias   | price | quantity |
      | Decimal | 12.50 | 5        |
    When the Client submits purchase quantity "1.5" for M6 plant "Decimal"
    Then the purchase quantity error is "Quantity must be a whole number"
    And the invalid purchase total placeholder is displayed
    And no M6 Client purchase exists for plant "Decimal"
    And M6 plant "Decimal" has available stock 5

  @known-bug @BUG_224120V_002 @TC_M6_UI_006
  Scenario: Reject a purchase quantity of zero
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Zero  | 12.50 | 5        |
    When the Client submits purchase quantity "0" for M6 plant "Zero"
    Then the purchase quantity error is "Quantity must be greater than 0"
    And the invalid purchase total placeholder is displayed
    And no M6 Client purchase exists for plant "Zero"
    And M6 plant "Zero" has available stock 5

  @TC_M6_UI_007
  Scenario: Reject a quantity greater than the available stock
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Low2  | 12.50 | 2        |
    When the Client submits purchase quantity "3" for M6 plant "Low2"
    Then the purchase quantity error is "Only 2 items available in stock"
    And no M6 Client purchase exists for plant "Low2"
    And M6 plant "Low2" has available stock 2

  @TC_M6_UI_008
  Scenario: Refresh Buy Plant details when stock changes before purchase
    Given the configured Client is signed in to the Client App
    And the configured second Client credentials are available
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Race  | 12.50 | 2        |
    When Client A opens M6 plant "Race", enters 2, Client B buys 2, and Client A confirms
    Then Client A's purchase is rejected and M6 plant "Race" shows stock 0
    And the out-of-stock banner is displayed and Confirm Purchase is disabled
    And no M6 Client purchase exists for plant "Race" for Client A

  @TC_M6_UI_009
  Scenario: Show the out-of-stock banner and disable purchase confirmation
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Out0  | 12.50 | 0        |
    When the Client opens the M6 Buy Plant page for "Out0"
    Then the out-of-stock banner is displayed
    And Confirm Purchase is disabled

  @TC_M6_UI_010
  Scenario: Show the not-found state for unknown or non-numeric Buy Plant IDs
    Given the configured Client is signed in to the Client App
    When the Client opens M6 Buy Plant pages for IDs "999999" and "not-a-number"
    Then both M6 Buy Plant pages show "Plant not found" and Back to Catalog

  @TC_M6_UI_011
  Scenario: Cancel purchase and return to Plant Details
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias  | price | quantity |
      | Cancel | 12.50 | 5        |
    When the Client cancels purchase for M6 plant "Cancel"
    Then the Client returns to M6 Plant Details for "Cancel"
    And no M6 Client purchase exists for plant "Cancel"
    And M6 plant "Cancel" has available stock 5

  @known-bug @BUG_224120V_004 @TC_M6_UI_012
  Scenario: Display only the Client's purchases with required fields and local date formatting
    Given the configured Client is signed in to the Client App
    And the configured second Client credentials are available
    And the following M6 UI plants exist:
      | alias | price | quantity |
      | Own   | 12.50 | 5        |
      | Other | 9.00  | 5        |
    And the M6 Client accounts have distinct purchase records for the UI test
    When the client opens the My Purchases page
    Then My Purchases shows only the current Client's records and the required columns
    And the M6 purchase row shows its purchase-time price, total, Sri Lanka date and Plant Details link

  @TC_M6_UI_013
  Scenario: Show the empty-purchases message and Browse plants action
    Given the configured second Client credentials are available
    When the second Client opens My Purchases and chooses Browse plants
    Then the empty-purchases message and Browse plants action were shown before navigation
    And the Client page address is "/client/plants"

  @TC_M6_UI_014
  Scenario: Verify My Purchases paging, summary, URL state and sortable columns
    Given the configured second Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias  | price | quantity |
      | Page01 | 1.10  | 20       |
      | Page02 | 1.20  | 20       |
      | Page03 | 1.30  | 20       |
      | Page04 | 1.40  | 20       |
      | Page05 | 1.50  | 20       |
      | Page06 | 1.60  | 20       |
      | Page07 | 1.70  | 20       |
      | Page08 | 1.80  | 20       |
      | Page09 | 1.90  | 20       |
      | Page10 | 2.00  | 20       |
      | Page11 | 2.10  | 20       |
    And the second Client has these M6 UI purchases:
      | alias  | quantity |
      | Page01 | 1        |
      | Page02 | 2        |
      | Page03 | 3        |
      | Page04 | 4        |
      | Page05 | 5        |
      | Page06 | 6        |
      | Page07 | 7        |
      | Page08 | 8        |
      | Page09 | 9        |
      | Page10 | 10       |
      | Page11 | 11       |
    When the client opens the My Purchases page
    Then page 1 shows 10 of the 11 M6 UI purchases and the default order is newest first
    And My Purchases sorting, page 2 and refresh preserve the required state

  @TC_M6_UI_015
  Scenario: Remove an Admin-deleted sale from My Purchases
    Given the configured Client is signed in to the Client App
    And the following M6 UI plants exist:
      | alias    | price | quantity |
      | Deleted  | 5.00  | 5        |
      | Retained | 7.00  | 5        |
    And the Client has M6 UI purchases for "Deleted" and "Retained"
    When the Admin deletes the M6 sale for "Deleted" and the Client refreshes My Purchases
    Then the purchase for "Deleted" is absent
    And the purchase for "Retained" remains visible

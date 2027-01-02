@dashboard-users
Feature: Admin Dashboard and User Management UI (SRS v2.2 sections 2.1, 2.3-2.5, 3.4-3.5, 6.2 and 6.6)
  As an administrator I monitor store metrics on the Dashboard and manage Client accounts on the Users page,
  so the Admin Dashboard, User Management table, status dialogs and Client session rules must follow SRS v2.2.
  Test data uses the prefix M1DU / m1du_ because the application database contains pre-seeded records.

  @ui @TC_M1_UI_001 @known-bug @BUG_DU_04
  Scenario: Verify Admin Dashboard loads after login with top bar branding, tab title, and active nav highlight
    Given the app is running
    When the admin signs in through the Admin Login page
    Then the page address is "/admin/dashboard"
    And the browser tab title is "Dashboard | QA Training App Admin"
    And the active navigation item is "Dashboard"
    And the dashboard displays the summary cards "Categories, Plants, Sales, Client Users"
    And the top bar brand is "QA Training App · Admin"

  @ui @plants @TC_M1_UI_002
  Scenario: Verify Dashboard Categories and Plants summary counts including Low Stock (< 5 and 0)
    Given an admin is authenticated
    And the current dashboard summary is recorded
    And the main category "M1DUC1" exists with the sub-categories "M1DUS1, M1DUS2"
    And the main category "M1DUC2" exists with the sub-categories "M1DUS3"
    And these plants exist:
      | name            | category | price | quantity |
      | M1DU UI Stock10 | M1DUS1   | 15.00 | 10       |
      | M1DU UI Stock5  | M1DUS1   | 20.00 | 5        |
      | M1DU UI Low4    | M1DUS2   | 12.50 | 4        |
      | M1DU UI Zero0   | M1DUS3   | 8.00  | 0        |
    And the admin is logged in to the Admin App
    When the admin opens the Dashboard page
    Then the dashboard card counts have increased by:
      | stat            | increase |
      | Main categories | 2        |
      | Sub-categories  | 3        |
      | Total plants    | 4        |
      | Low stock       | 2        |
    And the dashboard Categories and Plants card values match the live Admin summary

  @ui @plants @TC_M1_UI_003
  Scenario: Verify Dashboard Sales count and Total Revenue formatting (2 decimals and thousands separators)
    Given an admin is authenticated
    And the current dashboard summary is recorded
    And the main category "M1DUSlC" exists with the sub-categories "M1DUSlS"
    And these plants exist:
      | name            | category | price   | quantity |
      | M1DU Admin Sale | M1DUSlS  | 1000.00 | 5        |
      | M1DU Client Buy | M1DUSlS  | 250.50  | 5        |
    And the plant "M1DU Admin Sale" has been sold in a sale of quantity 1
    And the client user "buyer_dash" exists with status "ACTIVE"
    And the client user "buyer_dash" has purchased 1 of the plant "M1DU Client Buy"
    And the admin is logged in to the Admin App
    When the admin opens the Dashboard page
    Then the dashboard Sales card has increased by 2 sales and revenue "1250.50"

  @ui @TC_M1_UI_004 @known-bug @BUG_DU_03
  Scenario: Verify Dashboard Client Users summary counts and 'View users' card link navigation
    Given an admin is authenticated
    And the client user "card_act1" exists with status "ACTIVE"
    And the client user "card_act2" exists with status "ACTIVE"
    And the client user "card_inact" exists with status "INACTIVE"
    And the admin is logged in to the Admin App
    When the admin opens the Dashboard page
    Then the dashboard Client Users card counts match the Admin users list excluding Admins
    And the admin clicks View users on the Client Users card
    And the page address is "/admin/users"

  @ui @TC_M1_UI_005
  Scenario: Verify unauthenticated Guest accessing /admin/dashboard or /admin/users redirects to /admin/login
    Given the app is running
    When the visitor opens the Dashboard page
    Then the page address is "/admin/login"
    And the browser tab title is "Admin Login | QA Training App"
    And the visitor opens the Users page
    And the page address is "/admin/login"
    And the users table is not displayed

  @ui @TC_M1_UI_006
  Scenario: Verify Users list columns, Sri Lanka date format, badges, summary line, and 10/page pagination
    Given an admin is authenticated
    And at least 12 client users exist including an inactive client
    And the admin is logged in to the Admin App
    When the admin opens the Users page
    Then the users table has the columns "Username, Full Name, Email, Registered Date, Status, Action"
    And the users table shows 10 client rows on page 1 without any Admin account
    And the users list summary matches page 1 of total client users and pagination is shown
    And every listed user shows a Sri Lanka registered date, a colored status badge, and no edit or delete actions

  @ui @TC_M1_UI_007
  Scenario: Verify searching Client users by partial case-insensitive Username or Email and Reset button
    Given an admin is authenticated
    And the client user "srch_alice" exists with status "ACTIVE"
    And the client user "srch_other" exists with status "ACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    When the admin searches the users for "SRCH_ALICE"
    Then the users search box has placeholder "Username or email"
    And the URL contains "search=SRCH_ALICE"
    And the users table lists the client "srch_alice" and excludes "srch_other"
    And the admin searches the users by pressing Enter for "SRCH_ALICE@M1DU.TEST"
    And the users table lists the client "srch_alice" and excludes "srch_other"
    And the admin resets the users filters
    And the page address is "/admin/users"
    And the users search box is empty and the status filter shows "All"

  @ui @TC_M1_UI_008
  Scenario: Verify 'No users found' message and empty summary when search matches zero Client accounts
    Given the admin is logged in to the Admin App
    And the admin opens the Users page
    When the admin searches the users for "nonexistent_m1du_999"
    Then the users table shows the empty message "No users found" with zero user rows
    And the list summary is empty
    And the users pagination is hidden

  @ui @TC_M1_UI_009
  Scenario: Verify Status filter dropdown applies immediately without clicking Search on /admin/users
    Given an admin is authenticated
    And the client user "flt_active" exists with status "ACTIVE"
    And the client user "flt_inact" exists with status "INACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    When the admin selects "Inactive" in the users Status filter
    Then the URL contains "status=INACTIVE"
    And the users table lists the client "flt_inact" and excludes "flt_active"
    And every listed user has a grey "Inactive" badge and an "Activate" action

  @ui @TC_M1_UI_010
  Scenario: Verify clicking sortable column headers (Username, Registered Date) toggles sort order and arrow
    Given an admin is authenticated
    And the client user "usr_c" exists with status "ACTIVE"
    And the client user "usr_a" exists with status "ACTIVE"
    And the client user "usr_b" exists with status "ACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    When the admin clicks the "Username" column header on the Users table
    Then the "Username" column shows an "ascending" sort arrow and usernames are ordered "ascending"
    And the page address is "/admin/users?sortBy=username&sortDir=asc"
    And the admin clicks the "Username" column header on the Users table
    And the "Username" column shows an "descending" sort arrow and usernames are ordered "descending"
    And the page address is "/admin/users?sortBy=username"
    And the admin clicks the "Registered Date" column header on the Users table
    And the "Registered Date" column shows an "ascending" sort arrow
    And the page address is "/admin/users?sortDir=asc"
    And the non-sortable user columns "Full Name, Email, Status, Action" are not clickable

  @ui @TC_M1_UI_011
  Scenario: Verify Deactivating an Active Client user via 'Deactivate user' dialog Confirm button
    Given an admin is authenticated
    And the client user "ui_deact" exists with status "ACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    And the admin searches the users for "m1du_ui_deact"
    When the admin clicks Deactivate on the client user "ui_deact"
    Then the deactivate user dialog is titled "Deactivate user" and asks about the client "ui_deact"
    And the admin confirms deactivating the user
    And the alert message "User deactivated successfully." is displayed
    And the user row for "ui_deact" shows a "grey" "Inactive" badge and an "Activate" button

  @ui @TC_M1_UI_012 @known-bug @BUG_DU_02
  Scenario: Verify clicking Cancel on 'Deactivate user' confirmation dialog leaves Client user Active
    Given an admin is authenticated
    And the client user "ui_cancel" exists with status "ACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    And the admin searches the users for "m1du_ui_cancel"
    When the admin clicks Deactivate on the client user "ui_cancel"
    Then the deactivate user dialog is titled "Deactivate user" and asks about the client "ui_cancel"
    And the admin cancels deactivating the user
    And the deactivate user dialog is closed
    And the user row for "ui_cancel" shows a "green" "Active" badge and a "Deactivate" button

  @ui @TC_M1_UI_013
  Scenario: Verify Activating an Inactive Client user executes immediately without confirmation prompt
    Given an admin is authenticated
    And the client user "ui_act" exists with status "INACTIVE"
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    And the admin searches the users for "m1du_ui_act"
    When the admin clicks Activate on the client user "ui_act"
    Then no confirmation dialog is shown on the Users page
    And the alert message "User activated successfully." is displayed
    And the user row for "ui_act" shows a "green" "Active" badge and a "Deactivate" button
    And the admin dismisses the alert banner
    And the alert banner is dismissed

  @ui @TC_M1_UI_014
  Scenario: Verify deactivating a logged-in Client ends their Client App session on next page load
    Given an admin is authenticated
    And the client user "live_cli" exists with status "ACTIVE"
    And the client user "live_cli" is logged in to the Client App
    And the admin is logged in to the Admin App
    And the admin has deactivated the client user "live_cli" on the Users page
    When the client opens the My Purchases page
    Then the client is redirected to "/client/login" with the message "Your account is inactive. Please contact support."

  @ui @plants @TC_M1_UI_015
  Scenario: Verify reactivated Client can log in with existing password while pre-deactivation session stays invalid
    Given an admin is authenticated
    And the main category "M1DURecC" exists with the sub-categories "M1DURecS"
    And these plants exist:
      | name           | category | price | quantity |
      | M1DU Kept Fern | M1DURecS | 30.00 | 5        |
    And the client user "buyer_rec" exists with status "ACTIVE"
    And the client user "buyer_rec" has purchased 1 of the plant "M1DU Kept Fern"
    And the client user "buyer_rec" is logged in to the Client App before being deactivated
    And the admin is logged in to the Admin App
    And the admin opens the Users page
    And the admin searches the users for "m1du_buyer_rec"
    When the admin clicks Activate on the client user "buyer_rec"
    Then the alert message "User activated successfully." is displayed
    And the admin opens the Dashboard page
    And the dashboard card counts have increased by:
      | stat         | increase |
      | Active users | 1        |
    And the pre-deactivation Client session is rejected when opening My Purchases
    And the client user "buyer_rec" logs in with their existing password and sees "M1DU Kept Fern" in My Purchases

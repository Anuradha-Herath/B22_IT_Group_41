@categories-ui
Feature: Admin Category Management UI (SRS v2.2 section 6.3)

  @ui @TC_CAT_UI_01
  Scenario: View paginated Category List page
    Given an admin is authenticated
    And a main category named "M1UiView" exists
    And the admin is logged in to the Admin App
    When the admin opens the Categories page
    Then the category table has columns "ID, Name, Parent, Actions" with at most 10 rows sorted by ID ascending
    And the admin searches categories for "M1UiView"
    And main category "M1UiView" shows "—" in the Parent column with Edit and Delete actions

  @ui @TC_CAT_UI_02
  Scenario: Search categories by name (case-insensitive, partial)
    Given an admin is authenticated
    And a main category named "M1UiSrch" exists
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin searches categories for "m1uisr"
    Then the category list includes "M1UiSrch"

  @ui @TC_CAT_UI_03
  Scenario: Filter categories by Parent Category
    Given an admin is authenticated
    And a main category named "M1UiFPar" exists
    And a sub-category named "M1UiFSub" exists under "M1UiFPar"
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin filters categories by parent "M1UiFPar"
    Then the category list includes "M1UiFSub"
    But the category list does not include "M1UiFPar"

  @ui @TC_CAT_UI_04
  Scenario: Sort categories by Parent category
    Given an admin is authenticated
    And a main category named "M1UiSPar" exists
    And a sub-category named "M1UiSSub" exists under "M1UiSPar"
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin sorts categories by "Parent"
    Then main categories appear first in the category list
    And the admin sorts categories by "Parent"
    And main categories appear last in the category list

  @ui @TC_CAT_UI_05
  Scenario: Empty state on Category List when no match
    Given the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin searches categories for "zzzzz"
    Then the page shows the text "No category found"

  @ui @TC_CAT_UI_06
  Scenario: Add main category via UI
    Given the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin opens Add Category from the list and submits name "M1UiAdd" with parent ""
    Then the page address is "/admin/categories"
    And the alert message "Category created successfully" is displayed
    And the admin searches categories for "M1UiAdd"
    And main category "M1UiAdd" shows "—" in the Parent column with Edit and Delete actions

  @ui @TC_CAT_UI_07
  Scenario: Add Category - required Name validation
    Given the admin is logged in to the Admin App
    And the admin opens the Add Category page
    When the admin submits the category form with name "" and parent ""
    Then the category name field shows red error "Category name is required"

  @ui @TC_CAT_UI_08
  Scenario: Add Category - Name shorter than 3 characters validation
    Given the admin is logged in to the Admin App
    And the admin opens the Add Category page
    When the admin submits the category form with name "AB" and parent ""
    Then the category name field shows red error "Category name must be between 3 and 10 characters"

  @ui @TC_CAT_UI_09
  Scenario: Add Category - duplicate name under same parent
    Given an admin is authenticated
    And a main category named "M1UiDup" exists
    And the admin is logged in to the Admin App
    And the admin opens the Add Category page
    When the admin submits the category form with name "m1uidup" and parent ""
    Then the category name field shows red error "Category name already exists"

  @ui @TC_CAT_UI_10
  Scenario: Parent Category dropdown shows only main categories
    Given an admin is authenticated
    And a main category named "M1UiP1" exists
    And a sub-category named "M1UiS1" exists under "M1UiP1"
    And a main category named "M1UiP2" exists
    And the admin is logged in to the Admin App
    When the admin opens the Edit Category page for "M1UiP1"
    Then the parent category dropdown includes "M1UiP2" and excludes "M1UiS1" and "M1UiP1"

  @ui @TC_CAT_UI_11
  Scenario: Edit Category - valid update
    Given an admin is authenticated
    And a main category named "M1UiEdit" exists
    And the admin is logged in to the Admin App
    And the admin opens the Edit Category page for "M1UiEdit"
    When the admin submits the category form with name "M1UiUpd" and parent ""
    Then the page address is "/admin/categories"
    And the alert message "Category updated successfully" is displayed
    And the admin searches categories for "M1UiUpd"
    And the category list includes "M1UiUpd"

  @ui @TC_CAT_UI_12
  Scenario: Edit Category - Cancel button returns to list without saving
    Given an admin is authenticated
    And a main category named "M1UiCan" exists
    And the admin is logged in to the Admin App
    And the admin opens the Edit Category page for "M1UiCan"
    When the admin changes the category name to "M1UiTmp" and cancels the edit
    Then the page address is "/admin/categories"
    And the admin searches categories for "M1UiCan"
    And the category list includes "M1UiCan"

  @ui @TC_CAT_UI_13
  Scenario: Edit Category - non-existent ID
    Given the admin is logged in to the Admin App
    When the admin opens the Edit Category page for "99999"
    Then the page shows the text "Category not found"
    And the button "Back to Categories" is displayed
    And the category form is not displayed

  @ui @TC_CAT_UI_14
  Scenario: Delete Category - confirmation prompt and success
    Given an admin is authenticated
    And a main category named "M1UiDel" exists
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    And the admin searches categories for "M1UiDel"
    When the admin chooses to delete the category "M1UiDel"
    Then the category delete dialog asks about "M1UiDel"
    And the admin confirms the deletion
    And the alert message "Category deleted successfully" is displayed
    And the category list does not include "M1UiDel"

  @ui @TC_CAT_UI_15
  Scenario: Delete Category - blocked when category has plants
    Given an admin is authenticated
    And a main category named "M1UiPlP" exists
    And a sub-category named "M1UiPlS" exists under "M1UiPlP"
    And 2 plants exist under category "M1UiPlS"
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    And the admin searches categories for "M1UiPlS"
    When the admin chooses to delete the category "M1UiPlS"
    Then the category delete dialog asks about "M1UiPlS"
    And the admin confirms the deletion
    And the alert message "Category cannot be deleted because it has 2 plants." is displayed
    And the category list includes "M1UiPlS"

  @ui @TC_CAT_UI_16
  Scenario: Unauthenticated access to Category List redirects to Admin login
    Given the app is running
    When the visitor opens the Admin Categories page
    Then the page address is "/admin/login"

  @ui @TC_CAT_UI_17 @known-bug @BUG_CAT_02
  Scenario: Verify Admin App top bar branding, tab title, and active nav on Category List
    Given the admin is logged in to the Admin App
    When the admin opens the Categories page
    Then the browser tab title is "Categories | QA Training App Admin"
    And the active navigation item is "Categories"
    And the top bar brand is "QA Training App · Admin"

  @ui @TC_CAT_UI_18 @known-bug @BUG_CAT_01
  Scenario: Verify Reset button clears search input, Parent filter, sort, and returns to page 1
    Given an admin is authenticated
    And a main category named "M1UiRPar" exists
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    And the admin searches categories for "M1Ui"
    And the admin filters categories by parent "M1UiRPar"
    When the admin resets the category filters
    Then the page address is "/admin/categories"
    And the parent category filter shows "All"
    And the category search input is empty

  @ui @TC_CAT_UI_19 @known-bug @BUG_CAT_03
  Scenario: Verify Parent category filter dropdown renders cleanly and aligns with controls
    Given the admin is logged in to the Admin App
    When the admin opens the Categories page
    Then the parent category filter aligns with the search input and shows a single arrow

  @ui @TC_CAT_UI_20
  Scenario: Verify summary line, URL state persistence, and deleting last record on last page
    Given an admin is authenticated
    And enough categories exist so the last page has 1 unused category named "M1UiLast"
    And the admin is logged in to the Admin App
    When the admin opens the Categories page
    Then the list summary matches the first page of total categories
    And the admin searches categories for "M1UiLast"
    And the URL contains "search=M1UiLast"
    And the admin reloads the page
    And the URL contains "search=M1UiLast"
    And the admin opens the Categories page
    And the admin opens the last category page
    And the list summary shows the single item on the last page
    And the admin chooses to delete the category "M1UiLast"
    And the admin confirms the deletion
    And the page returns to the previous category page

  @ui @TC_CAT_UI_21
  Scenario: Verify Add Category title, breadcrumb, None option, and unrestricted typing length
    Given the admin is logged in to the Admin App
    And the admin opens the Add Category page
    When the admin submits the category form with name "ElevenChars" and parent ""
    Then the page heading is "Add Category"
    And the breadcrumb link "Categories" is shown
    And the parent category dropdown starts with "None (main category)"
    And the category name input contains "ElevenChars"
    And the category name field shows red error "Category name must be between 3 and 10 characters"

  @ui @TC_CAT_UI_22
  Scenario: Verify Edit Category with non-numeric ID shows Category not found and Back button
    Given the admin is logged in to the Admin App
    When the admin opens the Edit Category page for "abc"
    Then the page shows the text "Category not found"
    And the button "Back to Categories" is displayed
    And the category form is not displayed

  @ui @TC_CAT_UI_23
  Scenario: Verify literal percent in Category search is not treated as SQL wildcard
    Given the admin is logged in to the Admin App
    And the admin opens the Categories page
    When the admin searches categories for "%"
    Then the page shows the text "No category found"
    And the list summary is empty

  @ui @TC_CAT_UI_24
  Scenario: Verify Cancel on Delete dialog makes no change and alert closes with close button
    Given an admin is authenticated
    And a main category named "M1UiCnl" exists
    And a sub-category named "M1UiSub2" exists under "M1UiCnl"
    And the admin is logged in to the Admin App
    And the admin opens the Categories page
    And the admin searches categories for "M1UiCnl"
    When the admin chooses to delete the category "M1UiCnl"
    Then the category delete dialog asks about "M1UiCnl"
    And the admin cancels the deletion
    And the delete dialog is closed
    And the category list includes "M1UiCnl"
    And the admin chooses to delete the category "M1UiCnl"
    And the admin confirms the deletion
    And the alert message "Category cannot be deleted because it has 1 sub-category." is displayed
    And the admin dismisses the alert banner
    And the alert banner is dismissed

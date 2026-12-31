Feature: Admin Category Management smoke checks

  @api @TC_CAT_API_SMOKE
  Scenario: Admin can fetch the category list
    Given an admin is authenticated
    When the admin requests the category list
    Then the response status is 200

  @api @TC_CAT_API_BVA
  Scenario Outline: Category list rejects invalid pagination parameters
    Given an admin is authenticated
    When the admin requests the category list with query "<query>"
    Then the response status is <status>

    Examples:
      | query         | status |
      | page=0        | 400    |
      | size=0        | 400    |
      | size=101      | 400    |

  @ui @TC_CAT_UI_SMOKE
  Scenario: Unauthenticated visitor is redirected to the Admin login page
    Given the app is running
    When the visitor opens the Admin Categories page
    Then the page address is "/admin/login"

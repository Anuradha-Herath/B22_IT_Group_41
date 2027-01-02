Feature: Client Public Registration API

  @api @TC_M5_API_001
  Scenario: Register a valid Client account
    Given no authentication token is provided
    When a Guest submits valid registration data
    Then the response status is 201
    And the response message is "Registration successful. Please log in."
    And the registered account matches the submitted data as an active Client

  @api @TC_M5_API_002
  Scenario: Reject registration with all required fields missing
    Given no authentication token is provided
    When a Guest submits registration payload "client_register_empty.json"
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "fullName" is "Full name is required"
    And the error for field "email" is "Email is required"
    And the error for field "username" is "Username is required"
    And the error for field "password" is "Password is required"
    And the error for field "confirmPassword" is "Please confirm your password"

  @api @TC_M5_API_003
  Scenario: Validate Full Name minimum and maximum length
    Given no authentication token is provided
    When a Guest submits registrations with full names of 1 and 51 characters
    Then the response status is 400
    And the response message is "Validation failed"
    And registration response 1 has status 400 and error for field "fullName" is "Full name must be between 2 and 50 characters"
    And registration response 2 has status 400 and error for field "fullName" is "Full name must be between 2 and 50 characters"

  @api @TC_M5_API_004
  Scenario: Validate Email format and maximum length
    Given no authentication token is provided
    When a Guest submits registrations with an invalid email and a 101-character email
    Then the response status is 400
    And the response message is "Validation failed"
    And registration response 1 has status 400 and error for field "email" is "Please enter a valid email address"
    And registration response 2 has status 400 and error for field "email" is "Email must not exceed 100 characters"

  @api @TC_M5_API_005
  Scenario: Validate Username length and allowed characters
    Given no authentication token is provided
    When a Guest submits registrations with short, long, and invalid-character usernames
    Then the response status is 400
    And the response message is "Validation failed"
    And registration response 1 has status 400 and error for field "username" is "Username must be between 4 and 20 characters"
    And registration response 2 has status 400 and error for field "username" is "Username must be between 4 and 20 characters"
    And registration response 3 has status 400 and error for field "username" is "Username can only contain letters, numbers and underscores"

  @api @TC_M5_API_006
  Scenario: Validate Password minimum and maximum length
    Given no authentication token is provided
    When a Guest submits registrations with short and long passwords
    Then the response status is 400
    And the response message is "Validation failed"
    And registration response 1 has status 400 and error for field "password" is "Password must be between 8 and 20 characters"
    And registration response 2 has status 400 and error for field "password" is "Password must be between 8 and 20 characters"

  @api @TC_M5_API_007
  Scenario: Reject a password missing a lowercase letter
    Given no authentication token is provided
    When a Guest submits a registration with a password missing a lowercase letter
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "password" is "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @api @TC_M5_API_008
  Scenario: Reject mismatched Confirm Password
    Given no authentication token is provided
    When a Guest submits a registration with different password and confirmation values
    Then the response status is 400
    And the response message is "Validation failed"
    And the error for field "confirmPassword" is "Passwords do not match"

  @api @TC_M5_API_009
  Scenario: Reject a duplicate username regardless of case
    Given no authentication token is provided
    When a Guest submits registration with username "USER" and a unique email
    Then the response status is 409
    And the error for field "username" is "Username is already taken"
    And the registration error for field "email" is absent

  @api @TC_M5_API_010
  Scenario: Reject a duplicate email regardless of case
    Given no authentication token is provided
    When a Guest submits registration with email "USER@QATRAINING.LOCAL" and a unique username
    Then the response status is 409
    And the error for field "email" is "Email is already registered"

  @api @TC_M5_API_011
  Scenario: Trim registration text fields
    Given no authentication token is provided
    When a Guest submits registration data with surrounding spaces
    Then the response status is 201
    And the response message is "Registration successful. Please log in."
    And the registered account matches the submitted data as an active Client

  @api @TC_M5_API_012
  Scenario: Ignore an extra role field during registration
    Given no authentication token is provided
    When a Guest submits registration data with an extra ADMIN role field
    Then the response status is 201
    And the response message is "Registration successful. Please log in."
    And the registered account matches the submitted data as an active Client

  @api @client-public-fixture @TC_M5_API_013
  Scenario: Retrieve the public category hierarchy
    Given no authentication token is provided
    When a Guest requests the public category hierarchy
    Then the response status is 200
    And the response message is "Categories retrieved successfully"
    And the public category hierarchy contains "M5Main" with sub-categories "M5LeafA" and "M5LeafB"

  @api @client-public-fixture @TC_M5_API_014
  Scenario: Search and filter the public plant catalog
    Given no authentication token is provided
    When a Guest requests the filtered public plant catalog for M5Main
    Then the response status is 200
    And the response message is "Plants retrieved successfully"
    And the filtered plant catalog contains 13 M5 plant matches on page 1 of size 12

  @api @client-public-fixture @TC_M5_API_015
  Scenario: Validate public catalog parameters and plant details
    Given no authentication token is provided
    When a Guest checks invalid catalog parameters and plant details
    Then the response status is 404
    And the response message is "Plant not found"
    And catalog response "page" has status 400 and message "Page must be 1 or greater"
    And catalog response "size" has status 400 and message "Size must be between 1 and 100"
    And catalog response "sortBy" has status 400 and message "Invalid sortBy value. Allowed: name, price"
    And catalog response "sortDir" has status 400 and message "Invalid sortDir value. Allowed: asc, desc"
    And catalog response "existingPlant" has status 200 and message "Plant retrieved successfully"
    And catalog response "unknownPlant" has status 404 and message "Plant not found"

Feature: Safety Network deliveries and security control-room dashboard RBAC

  Background:
    * url baseUrl

  Scenario: Unauthenticated access fails and control-room dashboard rejects residents
    * configure headers = null
    Given path '/api/v1/safety/deliveries/my-deliveries'
    When method GET
    Then match [401, 403] contains responseStatus

    # Negative: missing required flatNumber query parameter rejected 400
    Given path '/api/v1/safety/deliveries/my-deliveries'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 400

    Given path '/api/v1/safety/deliveries/my-deliveries'
    And param flatNumber = 'KT-101'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 200

    # Negative: regular resident cannot view security control-room dashboard
    Given path '/api/v1/safety/dashboard', communityId
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 403

    Given path '/api/v1/safety/dashboard', communityId
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then status 200

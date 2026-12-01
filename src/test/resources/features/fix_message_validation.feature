Feature: FIX Protocol Message Validation and Order Data Extraction

  Scenario: Validate a single well-formed FIX NewOrderSingle message and extract order fields
    Given a single raw FIX message "8=FIX.4.4|9=79|35=D|1=ACC-9876|11=ORD-001|54=1|55=AAPL|38=250|40=2|44=189.50|"
    When the FIX message is validated and parsed
    Then the validation succeeds with account "ACC-9876", side "BUY", ticker "AAPL", quantity "250", and price "189.50"

  Scenario: Reject a FIX message with missing Account and negative Quantity
    Given a single raw FIX message "8=FIX.4.4|9=60|35=D|54=2|55=PETR4|38=-10|44=36.40|"
    When the FIX message is validated and parsed
    Then the validation fails containing error "Missing required tag 1 (Account)"
    And the validation fails containing error "Tag 38 (OrderQty/Quantity) must be greater than zero"

  Scenario: Validate 100 randomly generated valid FIX order messages
    Given 100 randomly generated valid FIX order messages with seed 20261125
    When all generated FIX messages are processed by the validator
    Then all 100 messages pass validation and match their expected account, side, ticker, quantity, and price

  Scenario: Validate 100 randomly generated mixed valid and invalid FIX messages
    Given 100 randomly generated mixed valid and invalid FIX messages with seed 99887766
    When all generated FIX messages are processed by the validator
    Then all 100 mixed messages produce the exact expected valid or invalid outcomes

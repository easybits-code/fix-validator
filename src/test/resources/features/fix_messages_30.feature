Feature: Validate and Extract All 30 FIX Messages from fix_messages.txt

  Scenario: Process all 30 FIX messages from fix_messages.txt into 30 JSON files
    Given the FIX messages resource "fix_messages.txt"
    When all messages in the resource are processed to a temporary output directory
    Then 30 FIX messages are processed and 30 JSON files are created
    And every message in "fix_messages.txt" has zero parse errors and a valid raw pipe-delimited FIX checksum

  Scenario Outline: Extract and validate FIX message <msgNum> from fix_messages.txt
    Given FIX message #<msgNum> from resource "fix_messages.txt"
    When the FIX message is extracted and validated
    Then the message type is "<msgType>" and raw pipe-delimited checksum is valid
    And the extracted tags match account "<account>", ticker "<ticker>", side "<side>", quantity "<quantity>", and price "<price>"
    And the generated JSON file for message #<msgNum> matches the extracted tags
    And the validator outcome is "<expectedValid>" with expected errors "<expectedErrors>"

    Examples:
      | msgNum | msgType | account | ticker  | side | quantity | price    | expectedValid | expectedErrors                                                                           |
      | 1      | D       | ACCT01  | BTCUSDT | BUY  | 10       | 42000.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 2      | D       | ACCT01  | BTCUSDT | BUY  | 10       | 42001.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 3      | D       | ACCT01  | BTCUSDT | BUY  | 10       | 42002.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 4      | D       | ACCT01  | BTCUSDT | BUY  | 10       | 42003.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 5      | D       | ACCT01  | BTCUSDT | BUY  | 5        | 42003.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 6      | D       | ACCT01  | BTCUSDT | SELL | 10       | 42005.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 7      | D       | ACCT01  | BTCUSDT | SELL | 10       | 42006.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 8      | D       | ACCT01  | BTCUSDT | SELL | 10       | 42007.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 9      | D       | ACCT01  | BTCUSDT | SELL | 10       | 42008.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 10     | D       | ACCT01  | BTCUSDT | SELL | 8        | 42005.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 11     | D       | ACCT01  | BTCUSDT | BUY  | 15       | 42006.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 12     | D       | ACCT01  | BTCUSDT | BUY  | 5        | 42005.50 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 13     | D       | ACCT01  | BTCUSDT | BUY  | 20       | 42007.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 14     | D       | ACCT01  | BTCUSDT | SELL | 12       | 42005.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 15     | D       | ACCT01  | BTCUSDT | SELL | 10       | 42006.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 16     | F       | null    | BTCUSDT | BUY  | 10       | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account); Missing required tag 44 (Price) |
      | 17     | F       | null    | BTCUSDT | BUY  | 10       | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account); Missing required tag 44 (Price) |
      | 18     | F       | null    | BTCUSDT | SELL | 10       | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account); Missing required tag 44 (Price) |
      | 19     | F       | null    | BTCUSDT | BUY  | 5        | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account); Missing required tag 44 (Price) |
      | 20     | F       | null    | BTCUSDT | SELL | 10       | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account); Missing required tag 44 (Price) |
      | 21     | G       | null    | BTCUSDT | BUY  | 10       | 42003.50 | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account)                              |
      | 22     | G       | null    | BTCUSDT | BUY  | 15       | 42003.00 | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account)                              |
      | 23     | G       | null    | BTCUSDT | SELL | 12       | 42004.50 | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account)                              |
      | 24     | G       | null    | BTCUSDT | SELL | 5        | 42006.00 | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account)                              |
      | 25     | G       | null    | BTCUSDT | BUY  | 10       | 42004.00 | INVALID       | Invalid CheckSum (tag 10); Missing required tag 1 (Account)                              |
      | 26     | D       | ACCT01  | BTCUSDT | BUY  | 3        | null     | INVALID       | Invalid CheckSum (tag 10); Missing required tag 44 (Price)                               |
      | 27     | D       | ACCT01  | BTCUSDT | BUY  | 50       | 42004.50 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 28     | D       | ACCT01  | BTCUSDT | BUY  | 8        | 42004.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 29     | D       | ACCT01  | BTCUSDT | SELL | 6        | 42004.75 | INVALID       | Invalid CheckSum (tag 10)                                                                |
      | 30     | D       | ACCT01  | BTCUSDT | SELL | 20       | 42003.00 | INVALID       | Invalid CheckSum (tag 10)                                                                |

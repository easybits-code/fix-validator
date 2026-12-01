# FIX Message Validator (Java 17)

A lightweight, high-precision **FIX Protocol (Financial Information eXchange)** message validator and order extractor built with **Java 17**, **Lombok**, **SLF4J/Logback**, and **Cucumber BDD**.

## Extracted FIX Tags
- **Tag 1 (`Account`)**: Trading account identifier
- **Tag 54 (`Side`)**: Order side (`1` = `BUY`, `2` = `SELL`, `5` = `SELL_SHORT`, etc.)
- **Tag 55 (`Symbol` / `Ticker`)**: Financial instrument symbol (e.g., `AAPL`, `PETR4`, `MSFT`)
- **Tag 38 (`OrderQty` / `Quantity`)**: Positive order quantity
- **Tag 44 (`Price`)**: Limit price (positive decimal; optional if `OrdType=1` Market order, required for Limit orders `OrdType=2`)

## Validation Rules
1. Non-null and non-blank raw FIX payload (supports both standard SOH `\u0001` and pipe `|` delimiters).
2. Valid `key=value` tag structure with numeric FIX tags and no duplicate critical tags.
3. Valid `BeginString` (Tag 8, e.g., `FIX.4.2`, `FIX.4.4`, `FIXT.1.1`), `BodyLength` (Tag 9), and `CheckSum` (Tag 10 modulo-256 verification when present).
4. Mandatory business fields validation: `Account` (1), `Side` (54), `Ticker` (55), `Quantity` (38 > 0), and `Price` (44 > 0).

## Running the Main Application
Reads the 30 sample FIX messages from [`src/main/resources/fix_messages.txt`](src/main/resources/fix_messages.txt), prints the extracted tags (`Account`, `Ticker`, `Side`, `Quantity`, `Price`) to the console, and writes one JSON file per message to the `output/` folder:
```bash
mvn compile exec:java
```

## Running Tests
```bash
mvn test
```

# Credit Banking System

A console-based banking system in Java supporting credit accounts, deposits, and
withdrawals — built to demonstrate OOP fundamentals (inheritance, abstraction, custom
exception hierarchies) rather than just CRUD on a balance field.

## Features

- Create credit accounts with an opening balance and an approved credit limit
- Deposit funds
- Withdraw funds — a credit account is allowed to go negative up to its credit limit
- View current balance and available credit
- View full transaction history (timestamped) per account
- List all accounts in the system
- Input validation and custom exceptions for invalid amounts and exceeded limits

## OOP concepts demonstrated

- **Abstraction**: `Account` is an abstract class defining shared state (balance,
  history) and delegating the withdrawal rule to subclasses via an abstract method.
- **Inheritance**: `CreditAccount extends Account`, overriding `withdraw()` to allow
  balances down to `-creditLimit`.
- **Exception hierarchy**: `CreditLimitExceededException extends
  InsufficientFundsException` — callers can catch the specific case or the general one
  depending on how much detail they need, instead of a single flat `Exception`.
- **Encapsulation**: balance and transaction history are private/protected, only
  mutated through validated `deposit()`/`withdraw()` methods.

## Two ways to run it

### 1. Web app (recommended — full front end)

A local web server (built on Java's built-in `HttpServer`, no external
dependencies) exposes the banking system as a JSON API, with a ledger/passbook
themed front end on top.

```bash
cd src
javac -d ../bin $(find . -name "*.java")
cd ..
java -cp bin banking.web.WebMain
```

Then open **http://localhost:8080** in your browser.

**Design concept:** the UI is styled as a physical bank ledger/passbook rather
than a generic dashboard — a teller-slip action panel on the left, a passbook
view with ruled ledger lines on the right, and a brass "stamp" gauge that
fills to show available credit as you transact.

### 2. Console app (original)

```bash
cd src
javac -d ../bin $(find . -name "*.java")
cd ..
java -cp bin banking.Main
```

## Project structure

```
credit-banking-system/
├── public/                     # front end (served by WebServer)
│   ├── index.html
│   ├── style.css
│   └── app.js
└── src/
    └── banking/
        ├── Main.java                          # console entry point
        ├── web/
        │   ├── WebMain.java                    # web entry point
        │   ├── WebServer.java                  # HTTP API (com.sun.net.httpserver)
        │   └── JsonUtil.java                    # minimal JSON encode/decode
        ├── model/
        │   ├── Account.java                    # abstract base class
        │   ├── CreditAccount.java              # credit-limit withdrawal logic
        │   └── Transaction.java                # transaction record
        ├── service/
        │   └── Bank.java                       # account creation & lookup
        └── exceptions/
            ├── InvalidAmountException.java
            ├── InsufficientFundsException.java
            └── CreditLimitExceededException.java  # extends InsufficientFundsException
```

## Console app example session

```
=== Credit Banking System ===

1. Create Credit Account
2. Deposit
3. Withdraw
4. View Balance
5. View Transaction History
6. List All Accounts
7. Exit
Choose an option: 1
Holder name: Noha Akhtar
Opening balance: 5000
Credit limit: 2000
Account created successfully.
CreditAccount | Acc#: CR-1001 | Holder: Noha Akhtar | Balance: 5000.00 | Credit Limit: 2000.00 | Available Credit: 7000.00
```

Withdrawing more than balance + credit limit is rejected:

```
Choose an option: 3
Account number: CR-1001
Withdraw amount: 8000
Error: Withdrawal of 8000.00 exceeds credit limit. Available credit: 7000.00
```

## Tested scenarios

- Deposit and withdrawal within limits ✔
- Withdrawal that dips into credit (balance goes negative but within `creditLimit`) ✔
- Withdrawal that exceeds credit limit → `CreditLimitExceededException` ✔
- Negative/zero amount → `InvalidAmountException` ✔
- Non-numeric input → re-prompted without crashing ✔
- Transaction history correctly timestamps and orders all operations ✔

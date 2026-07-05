package banking.model;

import banking.exceptions.InsufficientFundsException;
import banking.exceptions.InvalidAmountException;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract base class for all account types. Encapsulates the common state
 * (account number, holder name, balance) and transaction history, and
 * defines the withdrawal rule as an abstract method so each subclass can
 * enforce its own limit logic (e.g. a CreditAccount allows going negative
 * up to its credit limit; a plain account would not).
 */
public abstract class Account {
    private final String accountNumber;
    private final String holderName;
    protected double balance;
    private final List<Transaction> history = new ArrayList<>();

    public Account(String accountNumber, String holderName, double openingBalance) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.balance = openingBalance;
        if (openingBalance != 0) {
            history.add(new Transaction("OPEN", openingBalance, this.balance));
        }
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public double getBalance() {
        return balance;
    }

    public List<Transaction> getHistory() {
        return history;
    }

    protected void validateAmount(double amount) throws InvalidAmountException {
        if (amount <= 0) {
            throw new InvalidAmountException(
                "Amount must be greater than 0. Received: " + amount);
        }
    }

    public void deposit(double amount) throws InvalidAmountException {
        validateAmount(amount);
        balance += amount;
        history.add(new Transaction("DEPOSIT", amount, balance));
    }

    /**
     * Each account type enforces its own withdrawal limit rule.
     */
    public abstract void withdraw(double amount)
        throws InvalidAmountException, InsufficientFundsException;

    @Override
    public String toString() {
        return String.format(
            "%s | Acc#: %s | Holder: %s | Balance: %.2f",
            getClass().getSimpleName(), accountNumber, holderName, balance
        );
    }
}

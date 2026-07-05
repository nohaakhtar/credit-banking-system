package banking.model;

import banking.exceptions.CreditLimitExceededException;
import banking.exceptions.InsufficientFundsException;
import banking.exceptions.InvalidAmountException;

/**
 * A credit account is allowed to go negative up to its approved creditLimit
 * (i.e. balance can range from -creditLimit to +infinity). Withdrawing beyond
 * that limit throws a CreditLimitExceededException rather than a generic
 * InsufficientFundsException, so callers can distinguish "you're out of your
 * own money" from "you're out of credit".
 */
public class CreditAccount extends Account {
    private final double creditLimit;

    public CreditAccount(String accountNumber, String holderName,
                          double openingBalance, double creditLimit) {
        super(accountNumber, holderName, openingBalance);
        this.creditLimit = creditLimit;
    }

    public double getCreditLimit() {
        return creditLimit;
    }

    public double getAvailableCredit() {
        return creditLimit + balance; // balance may be negative
    }

    @Override
    public void withdraw(double amount)
            throws InvalidAmountException, InsufficientFundsException {
        validateAmount(amount);
        double projectedBalance = balance - amount;

        if (projectedBalance < -creditLimit) {
            throw new CreditLimitExceededException(String.format(
                "Withdrawal of %.2f exceeds credit limit. Available credit: %.2f",
                amount, getAvailableCredit()
            ));
        }
        balance = projectedBalance;
        getHistory().add(new Transaction("WITHDRAW", amount, balance));
    }

    @Override
    public String toString() {
        return super.toString() + String.format(
            " | Credit Limit: %.2f | Available Credit: %.2f",
            creditLimit, getAvailableCredit()
        );
    }
}

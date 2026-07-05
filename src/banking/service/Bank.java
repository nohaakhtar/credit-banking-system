package banking.service;

import banking.model.Account;
import banking.model.CreditAccount;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages the set of accounts in the system: creation, lookup, and a simple
 * incrementing account-number generator. Kept separate from Main so the
 * "business logic" module doesn't depend on console I/O at all.
 */
public class Bank {
    private final Map<String, Account> accounts = new HashMap<>();
    private int nextAccountId = 1001;

    public CreditAccount openCreditAccount(String holderName, double openingBalance,
                                            double creditLimit) {
        String accNum = "CR-" + (nextAccountId++);
        CreditAccount account = new CreditAccount(accNum, holderName, openingBalance, creditLimit);
        accounts.put(accNum, account);
        return account;
    }

    public Account getAccount(String accountNumber) {
        return accounts.get(accountNumber);
    }

    public boolean accountExists(String accountNumber) {
        return accounts.containsKey(accountNumber);
    }

    public Map<String, Account> getAllAccounts() {
        return accounts;
    }
}

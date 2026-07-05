package banking;

import banking.exceptions.InsufficientFundsException;
import banking.exceptions.InvalidAmountException;
import banking.model.Account;
import banking.model.CreditAccount;
import banking.model.Transaction;
import banking.service.Bank;

import java.util.Scanner;

/**
 * Console entry point: a menu-driven loop that lets a user create credit
 * accounts, deposit, withdraw, view balance, and view transaction history.
 */
public class Main {
    private static final Bank bank = new Bank();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=== Credit Banking System ===");
        boolean running = true;

        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> createAccount();
                case "2" -> deposit();
                case "3" -> withdraw();
                case "4" -> viewBalance();
                case "5" -> viewHistory();
                case "6" -> listAccounts();
                case "7" -> {
                    running = false;
                    System.out.println("Exiting. Goodbye!");
                }
                default -> System.out.println("Invalid option. Try again.");
            }
        }
        scanner.close();
    }

    private static void printMenu() {
        System.out.println("""
            \n1. Create Credit Account
            2. Deposit
            3. Withdraw
            4. View Balance
            5. View Transaction History
            6. List All Accounts
            7. Exit
            Choose an option:""");
    }

    private static void createAccount() {
        System.out.print("Holder name: ");
        String name = scanner.nextLine().trim();

        double openingBalance = readDouble("Opening balance: ");
        double creditLimit = readDouble("Credit limit: ");

        CreditAccount acc = bank.openCreditAccount(name, openingBalance, creditLimit);
        System.out.println("Account created successfully.");
        System.out.println(acc);
    }

    private static void deposit() {
        Account acc = findAccountOrNull();
        if (acc == null) return;

        double amount = readDouble("Deposit amount: ");
        try {
            acc.deposit(amount);
            System.out.printf("Deposit successful. New balance: %.2f%n", acc.getBalance());
        } catch (InvalidAmountException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void withdraw() {
        Account acc = findAccountOrNull();
        if (acc == null) return;

        double amount = readDouble("Withdraw amount: ");
        try {
            acc.withdraw(amount);
            System.out.printf("Withdrawal successful. New balance: %.2f%n", acc.getBalance());
        } catch (InvalidAmountException | InsufficientFundsException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void viewBalance() {
        Account acc = findAccountOrNull();
        if (acc == null) return;
        System.out.println(acc);
    }

    private static void viewHistory() {
        Account acc = findAccountOrNull();
        if (acc == null) return;

        System.out.println("Transaction history for " + acc.getAccountNumber() + ":");
        if (acc.getHistory().isEmpty()) {
            System.out.println("  (no transactions yet)");
        }
        for (Transaction t : acc.getHistory()) {
            System.out.println("  " + t);
        }
    }

    private static void listAccounts() {
        if (bank.getAllAccounts().isEmpty()) {
            System.out.println("No accounts yet.");
            return;
        }
        bank.getAllAccounts().values().forEach(System.out::println);
    }

    private static Account findAccountOrNull() {
        System.out.print("Account number: ");
        String accNum = scanner.nextLine().trim();
        Account acc = bank.getAccount(accNum);
        if (acc == null) {
            System.out.println("No account found with number: " + accNum);
        }
        return acc;
    }

    private static double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Double.parseDouble(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}

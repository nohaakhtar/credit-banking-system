package banking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Immutable record of a single transaction against an account: type
 * (OPEN/DEPOSIT/WITHDRAW), amount, resulting balance, and timestamp.
 */
public class Transaction {
    private static final DateTimeFormatter FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String type;
    private final double amount;
    private final double resultingBalance;
    private final LocalDateTime timestamp;

    public Transaction(String type, double amount, double resultingBalance) {
        this.type = type;
        this.amount = amount;
        this.resultingBalance = resultingBalance;
        this.timestamp = LocalDateTime.now();
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getResultingBalance() {
        return resultingBalance;
    }

    public String getFormattedTimestamp() {
        return timestamp.format(FORMAT);
    }

    @Override
    public String toString() {
        return String.format(
            "[%s] %-8s  Amount: %10.2f  Balance After: %10.2f",
            timestamp.format(FORMAT), type, amount, resultingBalance
        );
    }
}

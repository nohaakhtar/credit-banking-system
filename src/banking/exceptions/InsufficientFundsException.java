package banking.exceptions;

/**
 * Thrown when a withdrawal or transfer would take an account below its
 * allowed balance (0 for a normal account, -creditLimit for a credit account).
 */
public class InsufficientFundsException extends Exception {
    public InsufficientFundsException(String message) {
        super(message);
    }
}

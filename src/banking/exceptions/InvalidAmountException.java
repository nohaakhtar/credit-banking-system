package banking.exceptions;

/**
 * Thrown when a deposit or withdrawal amount is invalid (zero, negative, or
 * otherwise malformed input).
 */
public class InvalidAmountException extends Exception {
    public InvalidAmountException(String message) {
        super(message);
    }
}

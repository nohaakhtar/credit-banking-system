package banking.exceptions;

/**
 * Thrown when a withdrawal on a CreditAccount would exceed the account's
 * approved credit limit. Extends InsufficientFundsException since running
 * out of credit is a specific case of "insufficient funds available" -- this
 * lets callers catch either the specific or general case depending on how
 * much detail they need.
 */
public class CreditLimitExceededException extends InsufficientFundsException {
    public CreditLimitExceededException(String message) {
        super(message);
    }
}

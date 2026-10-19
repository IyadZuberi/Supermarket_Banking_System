package shop.model;

import bank.model.BankException;

/** Thrown when the shop does not hold enough of a product. */
public class InsufficientStockException extends BankException {
    public InsufficientStockException(String message) {
        super(message);
    }
}

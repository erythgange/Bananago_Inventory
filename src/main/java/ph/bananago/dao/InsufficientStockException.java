package ph.bananago.dao;

import java.sql.SQLException;

/**
 * Thrown inside a DAO transaction when a stock decrease would take a product below 0.
 * The message is already written for the user; the Service layer passes it on.
 */
public class InsufficientStockException extends SQLException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }
}

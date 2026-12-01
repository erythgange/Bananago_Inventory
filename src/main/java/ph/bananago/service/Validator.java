package ph.bananago.service;

import java.math.BigDecimal;

/** Small shared checks used by all service classes. */
final class Validator {
    private Validator() {}

    /** Field must not be empty and must fit in its database column. Returns the trimmed value. */
    static String required(String value, String fieldName, int maxLength) throws ServiceException {
        if (value == null || value.trim().isEmpty()) {
            throw new ServiceException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ServiceException(fieldName + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    /** Digits only (an optional leading +), 7 to 15 digits, e.g. 09171234567. */
    static String contactNumber(String value) throws ServiceException {
        String trimmed = required(value, "Contact number", 20);
        if (!trimmed.matches("\\+?\\d{7,15}")) {
            throw new ServiceException("Contact number must contain 7 to 15 digits only (example: 09171234567).");
        }
        return trimmed;
    }

    /** Money amount: a number, zero or more, at most 2 decimal places. */
    static BigDecimal price(String value, String fieldName) throws ServiceException {
        String trimmed = required(value, fieldName, 20);
        BigDecimal amount;
        try {
            amount = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new ServiceException(fieldName + " must be a number (example: 85.50).");
        }
        if (amount.signum() < 0) {
            throw new ServiceException(fieldName + " cannot be negative.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {   // 10.500 is fine, 10.555 is not
            throw new ServiceException(fieldName + " can have at most 2 decimal places.");
        }
        amount = amount.setScale(2);                        // store as 10.50
        if (amount.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ServiceException(fieldName + " is too large.");
        }
        return amount;
    }

    /** A record must be selected (IDs from the database are always 1 or more). */
    static void selected(int id, String recordName) throws ServiceException {
        if (id <= 0) {
            throw new ServiceException("Please select a " + recordName + " first.");
        }
    }

    /** Quantity in kg typed as text: a number greater than 0, at most 3 decimal places. */
    static BigDecimal quantity(String value, String fieldName) throws ServiceException {
        String trimmed = required(value, fieldName, 20);
        BigDecimal amount;
        try {
            amount = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new ServiceException(fieldName + " must be a number (example: 12.5).");
        }
        return positiveQuantity(amount, fieldName);
    }

    /** Quantity already parsed: greater than 0, at most 3 decimals, fits DECIMAL(12,3). */
    static BigDecimal positiveQuantity(BigDecimal amount, String fieldName) throws ServiceException {
        if (amount == null) {
            throw new ServiceException(fieldName + " is required.");
        }
        if (amount.signum() <= 0) {
            throw new ServiceException(fieldName + " must be greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 3) {
            throw new ServiceException(fieldName + " can have at most 3 decimal places.");
        }
        amount = amount.setScale(3);
        if (amount.compareTo(new BigDecimal("999999999.999")) > 0) {
            throw new ServiceException(fieldName + " is too large.");
        }
        return amount;
    }
}

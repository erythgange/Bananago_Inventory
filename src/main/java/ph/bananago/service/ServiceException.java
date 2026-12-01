package ph.bananago.service;

import java.sql.SQLException;

/**
 * Thrown by the Service layer when a rule is broken or the database refuses a change.
 * The message is written for the user, so the UI can show it directly:
 *
 *     catch (ServiceException ex) {
 *         JOptionPane.showMessageDialog(this, ex.getMessage());
 *     }
 */
public class ServiceException extends Exception {
    private static final long serialVersionUID = 1L;

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Turns a raw database error into a message a user can understand. */
    public static ServiceException fromDatabase(SQLException ex, String action) {
        switch (ex.getErrorCode()) {
            case 1062: // duplicate unique value
                return new ServiceException("Cannot " + action + ": a record with the same name already exists.", ex);
            case 1451: // row is still used by another table (ON DELETE RESTRICT)
                return new ServiceException("Cannot " + action + ": this record is already used in inventory transactions.", ex);
            case 1452: // foreign key points to a missing record
                return new ServiceException("Cannot " + action + ": a selected product, supplier, or employee no longer exists.", ex);
            case 3819: // MySQL CHECK constraint
            case 4025: // MariaDB (XAMPP) CHECK constraint
                return new ServiceException("Cannot " + action + ": the values break a database rule (for example, a negative quantity).", ex);
            default:
                return new ServiceException("Cannot " + action + " because of a database error: " + ex.getMessage(), ex);
        }
    }
}

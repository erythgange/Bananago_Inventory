package ph.bananago.service;

import ph.bananago.dao.InsufficientStockException;
import ph.bananago.dao.IssuanceDAO;
import ph.bananago.model.Issuance;
import ph.bananago.model.IssuanceItem;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Business rules for Stock Issuance.
 *
 *  - an order reference (max 30 characters), an employee and a date are required
 *  - the date cannot be in the future
 *  - at least one product line
 *  - every quantity must be greater than 0 (max 3 decimals, in kg)
 *  - the same product cannot appear on two lines of one issuance
 *  - a line cannot be more than the stock on hand (checked inside the transaction)
 *
 * On success the DAO saves the issuance AND decreases each product's stock
 * in a single transaction. The UI never calls the DAO directly.
 */
public class IssuanceService {
    private final IssuanceDAO issuanceDAO;

    public IssuanceService() {
        this(new IssuanceDAO());
    }

    public IssuanceService(IssuanceDAO issuanceDAO) {
        this.issuanceDAO = issuanceDAO;
    }

    /** Turns the text typed in the Quantity field into a checked BigDecimal (call on "Add item"). */
    public static BigDecimal parseQuantity(String text) throws ServiceException {
        return Validator.quantity(text, "Quantity");
    }

    public Issuance issue(String orderReference, int employeeId, LocalDate date, List<IssuanceItem> items)
            throws ServiceException {
        String reference = Validator.required(orderReference, "Order reference", 30);
        Validator.selected(employeeId, "employee");
        if (date == null) {
            throw new ServiceException("Issuance date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ServiceException("Issuance date cannot be in the future.");
        }
        if (items == null || items.isEmpty()) {
            throw new ServiceException("Add at least one product to the issuance.");
        }

        Set<Integer> seenProducts = new HashSet<>();
        for (IssuanceItem item : items) {
            Validator.selected(item.getProductId(), "product");
            item.setQuantity(Validator.positiveQuantity(item.getQuantity(), "Quantity"));
            if (!seenProducts.add(item.getProductId())) {
                throw new ServiceException("Each product can appear only once per issuance. "
                        + "Combine duplicate lines into one.");
            }
        }

        Issuance issuance = new Issuance();
        issuance.setOrderReference(reference);
        issuance.setEmployeeId(employeeId);
        issuance.setIssuanceDate(date);
        issuance.setItems(items);
        try {
            issuanceDAO.insert(issuance);
            return issuance;
        } catch (InsufficientStockException ex) {
            throw new ServiceException(ex.getMessage(), ex);   // already a user-friendly message
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "save the issuance");
        }
    }

    /** Pre-fills the Order Reference box (e.g. BGO-0003). */
    public String suggestNextReference() throws ServiceException {
        try {
            return issuanceDAO.suggestNextReference();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "suggest an order reference");
        }
    }

    public List<Issuance> getAllIssuances() throws ServiceException {
        try {
            return issuanceDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load issuances");
        }
    }

    public List<IssuanceItem> getIssuanceItems(int issuanceId) throws ServiceException {
        Validator.selected(issuanceId, "issuance");
        try {
            return issuanceDAO.findItems(issuanceId);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load issuance items");
        }
    }
}

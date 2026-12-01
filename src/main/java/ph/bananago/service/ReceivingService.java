package ph.bananago.service;

import ph.bananago.dao.ReceivingDAO;
import ph.bananago.model.Receiving;
import ph.bananago.model.ReceivingItem;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Business rules for Goods Receiving.
 *
 *  - a supplier, an employee and a date are required (picked from the registries)
 *  - the date cannot be in the future
 *  - at least one product line
 *  - every quantity must be greater than 0 (max 3 decimals, in kg)
 *  - the same product cannot appear on two lines of one receipt
 *
 * On success the DAO saves the receipt AND increases each product's stock
 * in a single transaction. The UI never calls the DAO directly.
 */
public class ReceivingService {
    private final ReceivingDAO receivingDAO;

    public ReceivingService() {
        this(new ReceivingDAO());
    }

    public ReceivingService(ReceivingDAO receivingDAO) {
        this.receivingDAO = receivingDAO;
    }

    /**
     * Turns the text typed in the Quantity field into a checked BigDecimal.
     * Call this when the user clicks "Add item" so mistakes show up right away.
     */
    public static BigDecimal parseQuantity(String text) throws ServiceException {
        return Validator.quantity(text, "Quantity");
    }

    public Receiving receive(int supplierId, int employeeId, LocalDate date, List<ReceivingItem> items)
            throws ServiceException {
        Validator.selected(supplierId, "supplier");
        Validator.selected(employeeId, "employee");
        if (date == null) {
            throw new ServiceException("Receiving date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ServiceException("Receiving date cannot be in the future.");
        }
        if (items == null || items.isEmpty()) {
            throw new ServiceException("Add at least one product to the receipt.");
        }

        Set<Integer> seenProducts = new HashSet<>();
        for (ReceivingItem item : items) {
            Validator.selected(item.getProductId(), "product");
            item.setQuantity(Validator.positiveQuantity(item.getQuantity(), "Quantity"));
            if (!seenProducts.add(item.getProductId())) {
                throw new ServiceException("Each product can appear only once per receipt. "
                        + "Combine duplicate lines into one.");
            }
        }

        Receiving receiving = new Receiving();
        receiving.setSupplierId(supplierId);
        receiving.setEmployeeId(employeeId);
        receiving.setReceivingDate(date);
        receiving.setItems(items);
        try {
            receivingDAO.insert(receiving);
            return receiving;
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "save the receipt");
        }
    }

    public List<Receiving> getAllReceivings() throws ServiceException {
        try {
            return receivingDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load receipts");
        }
    }

    public List<ReceivingItem> getReceivingItems(int receivingId) throws ServiceException {
        Validator.selected(receivingId, "receipt");
        try {
            return receivingDAO.findItems(receivingId);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load receipt items");
        }
    }
}

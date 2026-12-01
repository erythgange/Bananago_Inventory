package ph.bananago.service;

import ph.bananago.dao.InsufficientStockException;
import ph.bananago.dao.StockAdjustmentDAO;
import ph.bananago.model.StockAdjustment;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Business rules for Stock Adjustment.
 *
 *  - a product, an employee, a type (Increase or Decrease) and a date are required
 *  - the date cannot be in the future
 *  - quantity must be greater than 0 (max 3 decimals, in kg)
 *  - a reason is required (max 255 characters)
 *  - a Decrease cannot take stock below 0 (checked inside the transaction)
 *
 * On success the DAO saves the adjustment AND changes the product's stock
 * in a single transaction. The UI never calls the DAO directly.
 */
public class StockAdjustmentService {
    private final StockAdjustmentDAO adjustmentDAO;

    public StockAdjustmentService() {
        this(new StockAdjustmentDAO());
    }

    public StockAdjustmentService(StockAdjustmentDAO adjustmentDAO) {
        this.adjustmentDAO = adjustmentDAO;
    }

    /**
     * @param type     StockAdjustment.INCREASE or StockAdjustment.DECREASE (the combo box text)
     * @param quantity the Quantity text field, exactly as typed
     */
    public StockAdjustment adjust(int productId, int employeeId, String type, String quantity,
                                  String reason, LocalDate date) throws ServiceException {
        Validator.selected(productId, "product");
        Validator.selected(employeeId, "employee");
        if (!StockAdjustment.INCREASE.equals(type) && !StockAdjustment.DECREASE.equals(type)) {
            throw new ServiceException("Please choose an adjustment type: Increase or Decrease.");
        }
        BigDecimal amount = Validator.quantity(quantity, "Quantity");
        String cleanReason = Validator.required(reason, "Reason", 255);
        if (date == null) {
            throw new ServiceException("Adjustment date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ServiceException("Adjustment date cannot be in the future.");
        }

        StockAdjustment adjustment = new StockAdjustment();
        adjustment.setProductId(productId);
        adjustment.setEmployeeId(employeeId);
        adjustment.setAdjustmentType(type);
        adjustment.setQuantity(amount);
        adjustment.setReason(cleanReason);
        adjustment.setAdjustmentDate(date);
        try {
            adjustmentDAO.insert(adjustment);
            return adjustment;
        } catch (InsufficientStockException ex) {
            throw new ServiceException(ex.getMessage(), ex);   // already a user-friendly message
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "save the adjustment");
        }
    }

    public List<StockAdjustment> getAllAdjustments() throws ServiceException {
        try {
            return adjustmentDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load adjustments");
        }
    }
}

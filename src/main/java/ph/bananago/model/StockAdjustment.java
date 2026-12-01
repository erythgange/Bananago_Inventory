package ph.bananago.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One stock correction for one product (spoiled, damaged, missing, recount...). */
public class StockAdjustment {
    public static final String INCREASE = "Increase";
    public static final String DECREASE = "Decrease";

    private int adjustmentId;
    private int productId;
    private String productName;      // display only
    private int employeeId;
    private String employeeName;     // display only
    private String adjustmentType;   // INCREASE or DECREASE
    private BigDecimal quantity;
    private String reason;
    private LocalDate adjustmentDate;

    public StockAdjustment() {}

    public int getAdjustmentId() { return adjustmentId; }
    public void setAdjustmentId(int adjustmentId) { this.adjustmentId = adjustmentId; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getAdjustmentType() { return adjustmentType; }
    public void setAdjustmentType(String adjustmentType) { this.adjustmentType = adjustmentType; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDate getAdjustmentDate() { return adjustmentDate; }
    public void setAdjustmentDate(LocalDate adjustmentDate) { this.adjustmentDate = adjustmentDate; }
}

package ph.bananago.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Goods Receiving header (the "one" side of one-to-many).
 * Each Receiving owns many ReceivingItem lines.
 */
public class Receiving {
    private int receivingId;
    private int supplierId;
    private String supplierName;     // display only
    private int employeeId;
    private String employeeName;     // display only
    private LocalDate receivingDate;
    private BigDecimal totalQuantity = BigDecimal.ZERO;   // display only (sum of items)
    private List<ReceivingItem> items = new ArrayList<>();

    public Receiving() {}

    public int getReceivingId() { return receivingId; }
    public void setReceivingId(int receivingId) { this.receivingId = receivingId; }
    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public LocalDate getReceivingDate() { return receivingDate; }
    public void setReceivingDate(LocalDate receivingDate) { this.receivingDate = receivingDate; }
    public BigDecimal getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(BigDecimal totalQuantity) { this.totalQuantity = totalQuantity; }
    public List<ReceivingItem> getItems() { return items; }
    public void setItems(List<ReceivingItem> items) { this.items = items; }
}

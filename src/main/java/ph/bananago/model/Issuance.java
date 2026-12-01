package ph.bananago.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Stock Issuance header (the "one" side of one-to-many).
 * Each Issuance owns many IssuanceItem lines.
 */
public class Issuance {
    private int issuanceId;
    private String orderReference;   // e.g. BGO-0001
    private int employeeId;
    private String employeeName;     // display only
    private LocalDate issuanceDate;
    private BigDecimal totalQuantity = BigDecimal.ZERO;   // display only (sum of items)
    private List<IssuanceItem> items = new ArrayList<>();

    public Issuance() {}

    public int getIssuanceId() { return issuanceId; }
    public void setIssuanceId(int issuanceId) { this.issuanceId = issuanceId; }
    public String getOrderReference() { return orderReference; }
    public void setOrderReference(String orderReference) { this.orderReference = orderReference; }
    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public LocalDate getIssuanceDate() { return issuanceDate; }
    public void setIssuanceDate(LocalDate issuanceDate) { this.issuanceDate = issuanceDate; }
    public BigDecimal getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(BigDecimal totalQuantity) { this.totalQuantity = totalQuantity; }
    public List<IssuanceItem> getItems() { return items; }
    public void setItems(List<IssuanceItem> items) { this.items = items; }
}

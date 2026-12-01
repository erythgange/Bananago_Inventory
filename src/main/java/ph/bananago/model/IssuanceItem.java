package ph.bananago.model;

import java.math.BigDecimal;

/** One line of a stock issuance: a product and how many kg were issued. */
public class IssuanceItem {
    private int issuanceItemId;
    private int issuanceId;
    private int productId;
    private String productName;      // display only (filled by joins / the UI)
    private BigDecimal quantity;

    public IssuanceItem() {}

    public IssuanceItem(int productId, String productName, BigDecimal quantity) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
    }

    public int getIssuanceItemId() { return issuanceItemId; }
    public void setIssuanceItemId(int issuanceItemId) { this.issuanceItemId = issuanceItemId; }
    public int getIssuanceId() { return issuanceId; }
    public void setIssuanceId(int issuanceId) { this.issuanceId = issuanceId; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}

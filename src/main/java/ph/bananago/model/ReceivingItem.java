package ph.bananago.model;

import java.math.BigDecimal;

/** One line of a goods receipt: a product and how many kg were received. */
public class ReceivingItem {
    private int receivingItemId;
    private int receivingId;
    private int productId;
    private String productName;      // display only (filled by joins / the UI)
    private BigDecimal quantity;

    public ReceivingItem() {}

    public ReceivingItem(int productId, String productName, BigDecimal quantity) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
    }

    public int getReceivingItemId() { return receivingItemId; }
    public void setReceivingItemId(int receivingItemId) { this.receivingItemId = receivingItemId; }
    public int getReceivingId() { return receivingId; }
    public void setReceivingId(int receivingId) { this.receivingId = receivingId; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}

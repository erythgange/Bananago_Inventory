package ph.bananago.model;

import java.math.BigDecimal;

public class Product {
    private int productId;
    private String variety;
    private String productName;
    private String unit;
    private BigDecimal sellingPrice;
    private BigDecimal currentStock;

    public Product() {}

    public Product(int productId, String variety, String productName, String unit,
                   BigDecimal sellingPrice, BigDecimal currentStock) {
        this.productId = productId;
        this.variety = variety;
        this.productName = productName;
        this.unit = unit;
        this.sellingPrice = sellingPrice;
        this.currentStock = currentStock;
    }

    public Product(String variety, String productName, String unit,
                   BigDecimal sellingPrice, BigDecimal currentStock) {
        this(0, variety, productName, unit, sellingPrice, currentStock);
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getVariety() { return variety; }
    public void setVariety(String variety) { this.variety = variety; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public BigDecimal getCurrentStock() { return currentStock; }
    public void setCurrentStock(BigDecimal currentStock) { this.currentStock = currentStock; }

    // Used by JComboBox in the Receiving/Issuance/Adjustment forms.
    @Override
    public String toString() {
        return productId + " - " + productName + " (" + currentStock + " " + unit + ")";
    }
}

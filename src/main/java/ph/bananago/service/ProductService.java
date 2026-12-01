package ph.bananago.service;

import ph.bananago.dao.ProductDAO;
import ph.bananago.model.Product;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Business rules for the Product Registry.
 * The UI passes the raw text from the form; this class checks it,
 * then calls ProductDAO. The UI never calls the DAO directly.
 */
public class ProductService {
    /** Allowed banana varieties. Use this list to fill the Variety JComboBox. */
    public static final List<String> VARIETIES = List.of("Lakatan", "Latundan", "Saba", "Cavendish");

    /** Every product is stocked in kilograms. */
    public static final String UNIT = "kg";

    private final ProductDAO productDAO;

    public ProductService() {
        this(new ProductDAO());
    }

    public ProductService(ProductDAO productDAO) {
        this.productDAO = productDAO;
    }

    public List<Product> getAllProducts() throws ServiceException {
        try {
            return productDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load products");
        }
    }

    /** New products always start with 0 kg. Stock is added through Goods Receiving. */
    public Product addProduct(String variety, String productName, String priceText) throws ServiceException {
        Product product = validate(variety, productName, priceText);
        product.setCurrentStock(BigDecimal.ZERO);
        try {
            productDAO.insert(product);
            return product;
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "add product");
        }
    }

    /** Changes variety, name, and price only. Stock is never edited here. */
    public void updateProduct(int productId, String variety, String productName, String priceText)
            throws ServiceException {
        Validator.selected(productId, "product");
        Product product = validate(variety, productName, priceText);
        product.setProductId(productId);
        try {
            if (!productDAO.update(product)) {
                throw new ServiceException("Product not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "update product");
        }
    }

    public void deleteProduct(int productId) throws ServiceException {
        Validator.selected(productId, "product");
        try {
            if (!productDAO.delete(productId)) {
                throw new ServiceException("Product not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "delete product");
        }
    }

    private Product validate(String variety, String productName, String priceText) throws ServiceException {
        String cleanVariety = Validator.required(variety, "Variety", 30);
        if (!VARIETIES.contains(cleanVariety)) {
            throw new ServiceException("Variety must be one of: " + String.join(", ", VARIETIES) + ".");
        }
        String cleanName = Validator.required(productName, "Product name", 100);
        BigDecimal price = Validator.price(priceText, "Selling price");

        Product product = new Product();
        product.setVariety(cleanVariety);
        product.setProductName(cleanName);
        product.setUnit(UNIT);
        product.setSellingPrice(price);
        return product;
    }
}

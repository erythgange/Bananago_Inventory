package ph.bananago.service;

import ph.bananago.dao.SupplierDAO;
import ph.bananago.model.Supplier;
import java.sql.SQLException;
import java.util.List;

/** Business rules for the Supplier Registry. */
public class SupplierService {
    private final SupplierDAO supplierDAO;

    public SupplierService() {
        this(new SupplierDAO());
    }

    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    public List<Supplier> getAllSuppliers() throws ServiceException {
        try {
            return supplierDAO.findAll();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load suppliers");
        }
    }

    public Supplier addSupplier(String name, String contactNumber, String address) throws ServiceException {
        Supplier supplier = validate(name, contactNumber, address);
        try {
            supplierDAO.insert(supplier);
            return supplier;
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "add supplier");
        }
    }

    public void updateSupplier(int supplierId, String name, String contactNumber, String address)
            throws ServiceException {
        Validator.selected(supplierId, "supplier");
        Supplier supplier = validate(name, contactNumber, address);
        supplier.setSupplierId(supplierId);
        try {
            if (!supplierDAO.update(supplier)) {
                throw new ServiceException("Supplier not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "update supplier");
        }
    }

    public void deleteSupplier(int supplierId) throws ServiceException {
        Validator.selected(supplierId, "supplier");
        try {
            if (!supplierDAO.delete(supplierId)) {
                throw new ServiceException("Supplier not found. It may have been deleted.");
            }
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "delete supplier");
        }
    }

    private Supplier validate(String name, String contactNumber, String address) throws ServiceException {
        return new Supplier(
            Validator.required(name, "Supplier name", 100),
            Validator.contactNumber(contactNumber),
            Validator.required(address, "Address", 255)
        );
    }
}

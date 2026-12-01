package ph.bananago.service;

import ph.bananago.dao.ReportDAO;
import ph.bananago.model.ReportTable;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Builds the reports for the UI. Rules:
 *  - the "from" and "to" dates are optional (null = no limit)
 *  - "from" cannot be after "to"
 *  - a stock card needs a selected product
 * Every method returns a ReportTable; the form just calls table.setModel(report.toTableModel()).
 */
public class ReportService {
    private final ReportDAO reportDAO;

    public ReportService() {
        this(new ReportDAO());
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    public ReportTable receivingReport(LocalDate from, LocalDate to) throws ServiceException {
        checkRange(from, to);
        try {
            return reportDAO.receiving(from, to);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load the receiving report");
        }
    }

    public ReportTable issuanceReport(LocalDate from, LocalDate to) throws ServiceException {
        checkRange(from, to);
        try {
            return reportDAO.issuance(from, to);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load the issuance report");
        }
    }

    public ReportTable adjustmentReport(LocalDate from, LocalDate to) throws ServiceException {
        checkRange(from, to);
        try {
            return reportDAO.adjustments(from, to);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load the adjustment report");
        }
    }

    public ReportTable stockOnHandReport() throws ServiceException {
        try {
            return reportDAO.stockOnHand();
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load the stock-on-hand report");
        }
    }

    public ReportTable stockCardReport(int productId, LocalDate from, LocalDate to) throws ServiceException {
        Validator.selected(productId, "product");
        checkRange(from, to);
        try {
            return reportDAO.stockCard(productId, from, to);
        } catch (SQLException ex) {
            throw ServiceException.fromDatabase(ex, "load the stock card");
        }
    }

    private void checkRange(LocalDate from, LocalDate to) throws ServiceException {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ServiceException("The 'from' date cannot be after the 'to' date.");
        }
    }
}

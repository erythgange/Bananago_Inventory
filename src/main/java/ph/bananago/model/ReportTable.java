package ph.bananago.model;

import java.util.List;
import javax.swing.table.DefaultTableModel;

/** A finished report: a title, column headings, and rows. The UI only has to show it. */
public class ReportTable {
    private final String title;
    private final List<String> columns;
    private final List<Object[]> rows;

    public ReportTable(String title, List<String> columns, List<Object[]> rows) {
        this.title = title;
        this.columns = columns;
        this.rows = rows;
    }

    public String getTitle() { return title; }
    public List<String> getColumns() { return columns; }
    public List<Object[]> getRows() { return rows; }

    /** Read-only model: jTable1.setModel(report.toTableModel()); */
    public DefaultTableModel toTableModel() {
        DefaultTableModel model = new DefaultTableModel(columns.toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        return model;
    }
}

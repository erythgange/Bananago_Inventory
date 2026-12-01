/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ph.bananago.test;

import ph.bananago.model.ReportTable;
import ph.bananago.service.ReportService;

public class ReportServiceTest {
    public static void main(String[] args) throws Exception {
        ReportService s = new ReportService();
        print(s.receivingReport(null, null));
        print(s.issuanceReport(null, null));
        print(s.adjustmentReport(null, null));
        print(s.stockOnHandReport());
        print(s.stockCardReport(1, null, null)); // use a real product_id
    }

    static void print(ReportTable t) {
        System.out.println("== " + t.getTitle() + " ==");
        System.out.println(t.getColumns());
        for (Object[] row : t.getRows()) {
            System.out.println(java.util.Arrays.toString(row));
        }
    }
}
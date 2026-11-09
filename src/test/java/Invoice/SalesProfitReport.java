/* شرح الملف: يحدد صف الربح الصحيح في تقارير الفاتورة والصنف والعميل، ويطابق التكلفة والربح وإجمالي التقرير. */
package Invoice;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.ReportTableAssertions;
import java.util.List;
import java.util.Optional;

public enum SalesProfitReport {
    INVOICE(
            "تقرير الارباح للفواتير",
            "invoiceProfitReport",
            "الصافي قبل الضريبة",
            "التكلفة",
            "الاجمالي"),
    ITEM(
            "تقرير الارباح للأصناف",
            "itemProfitReport",
            "اجمالي البيع",
            "اجمالي التكلفة",
            "الاجمالي العام"),
    CUSTOMER(
            "تقرير الارباح للعملاء",
            "customerProfitReport",
            "المبيعات بدون الضريبة",
            "اجمالي التكلفة",
            "الاجمالي العام");

    public record Sale(String code, String date, String customer, String item, String barcode) {}

    private final String title;
    private final String key;
    private final String revenueColumn;
    private final String costColumn;
    private final String totalRow;

    SalesProfitReport(
            String title, String key, String revenueColumn, String costColumn, String totalRow) {
        this.title = title;
        this.key = key;
        this.revenueColumn = revenueColumn;
        this.costColumn = costColumn;
        this.totalRow = totalRow;
    }

    public String title() {
        return title;
    }

    public String key() {
        return key;
    }

    @Override
    public String toString() {
        return title;
    }

    public void verify(
            List<Cell> cells, Sale sale, String cost, String profit, Optional<String> revenue) {
        var row =
                switch (this) {
                    case INVOICE -> {
                        String date = sale.date().replace('-', '/');
                        var invoice =
                                ReportTableAssertions.row(
                                        cells, sale.code(), "الكود", "تاريخ الحركة", date);
                        ReportTableAssertions.text(cells, invoice, "تاريخ الحركة", date);
                        yield invoice;
                    }
                    case ITEM -> {
                        var item = ReportTableAssertions.row(cells, sale.item(), "الصنف");
                        ReportTableAssertions.text(cells, item, "الباركود", sale.barcode());
                        ReportTableAssertions.amount(cells, item, "الكمية", "1");
                        yield item;
                    }
                    case CUSTOMER -> ReportTableAssertions.row(cells, sale.customer(), "العميل");
                };
        revenue.ifPresent(value -> ReportTableAssertions.amount(cells, row, revenueColumn, value));
        ReportTableAssertions.amount(cells, row, costColumn, cost);
        ReportTableAssertions.amount(cells, row, "الربح", profit);
        ReportTableAssertions.total(cells, totalRow, "الربح", profit);
    }
}

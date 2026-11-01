/* شرح الملف: ينشئ فاتورة معلومة وعميل مقارنة، ثم يراجع كل تقرير مبيعات في حالة مستقلة: صف الصنف أو الفاتورة، القيم والإجماليات، واستبعاد بيانات العميل الآخر. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.annotations.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

public final class SalesReportContentTest extends SalesScenarioTest {
    enum Report {
        DETAIL("تقرير المبيعات", "invoiceReport", "استعراض تفصيلي"),
        DUE_DATE("تقرير المبيعات بتاريخ الاستحقاق", "invoiceByDueDateReport", "استعراض"),
        PAYMENTS(
                "تقرير المبيعات بطرق الدفع", "invoiceDetailsReport", "استعراض المبيعات بطرق الدفع"),
        INVOICE_PROFIT("تقرير الارباح للفواتير", "invoiceProfitReport", "استعراض"),
        ITEM_PROFIT("تقرير الارباح للأصناف", "itemProfitReport", "استعراض"),
        CUSTOMER_PROFIT("تقرير الارباح للعملاء", "customerProfitReport", "استعراض");
        final String title, key, button;

        Report(String title, String key, String button) {
            this.title = title;
            this.key = key;
            this.button = button;
        }

        public String toString() {
            return title + " — " + button;
        }
    }

    @DataProvider
    public Object[][] salesReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "salesReports")
    public void filteredReportMatchesOwnedInvoiceAndIndependentTotals(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        String date = page.slListFixtureDate();
        var invoice = data.seedInvoice(1, "Sales", date, "1", "0");
        String code = data.read(invoice).get("code").toString();
        String partyName = data.customer().name(), itemName = data.item(1).name();
        String barcode = data.item(1).values().get("mainUnitBarcode").toString();
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "owned-report-line",
                                        BigDecimal.ONE,
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        true)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        data.beginScenario();
        data.seedInvoice(2, "Sales", date, "2", "0");
        String excludedParty = data.customer().name();
        String excludedItem = data.item(1).name();
        Allure.step(
                "تجهيز فاتورة بكمية 1 وسعر 100 وتكلفة 80 وعميل مستقل، وفاتورة مقارنة بكمية 2 لعميل"
                        + " آخر");
        try (var report = new ReportCataloguePage(driver)) {
            report.open("sales-reports", "تقارير المبيعات", kind.title, kind.key);
            report.choose("العميل", partyName);
            report.show(kind.button);
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, excludedParty);
            ReportTableAssertions.excludes(cells, excludedItem);
            String net = expected.getNet().toPlainString();
            String base = expected.getBeforeTax().toPlainString();
            String profit = expected.getBeforeTax().subtract(new BigDecimal("80")).toPlainString();
            switch (kind) {
                case DETAIL -> {
                    var row = ReportTableAssertions.row(cells, itemName, "اسم الصنف");
                    ReportTableAssertions.text(cells, row, "الباركود", barcode);
                    ReportTableAssertions.amount(cells, row, "الكمية", "1");
                    ReportTableAssertions.amount(cells, row, "السعر", "100");
                    ReportTableAssertions.amount(cells, row, "الصافي", net);
                    ReportTableAssertions.total(cells, "الاجمالي العام :", "الصافي", net);
                    ReportTableAssertions.total(
                            cells,
                            "الاجمالي العام :",
                            "الضريبة",
                            expected.getTax().toPlainString());
                }
                case DUE_DATE -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "كود الفاتورة", "العميل", partyName);
                    ReportTableAssertions.text(cells, row, "العميل", partyName);
                    ReportTableAssertions.text(cells, row, "تاريخ الفاتورة", date);
                    ReportTableAssertions.text(cells, row, "تاريخ الاستحقاق", date);
                    ReportTableAssertions.amount(cells, row, "مبلغ الفاتورة", net);
                    ReportTableAssertions.total(cells, "الإجمالي", "مبلغ الفاتورة", net);
                }
                case PAYMENTS -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "رقم الحركة", "ملاحظات", invoice.name());
                    ReportTableAssertions.text(cells, row, "ملاحظات", invoice.name());
                    ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                    ReportTableAssertions.text(cells, row, "نوع السداد", "آجل");
                    ReportTableAssertions.amount(cells, row, "القيمة", net);
                    ReportTableAssertions.total(cells, "الاجمالي العام", "القيمة", net);
                }
                case INVOICE_PROFIT -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "الكود", "تاريخ الحركة", date.replace('-', '/'));
                    ReportTableAssertions.text(cells, row, "تاريخ الحركة", date.replace('-', '/'));
                    profit(cells, row, "الصافي قبل الضريبة", "التكلفة", base, profit);
                    ReportTableAssertions.total(cells, "الاجمالي", "الربح", profit);
                }
                case ITEM_PROFIT -> {
                    var row = ReportTableAssertions.row(cells, itemName, "الصنف");
                    ReportTableAssertions.text(cells, row, "الباركود", barcode);
                    ReportTableAssertions.amount(cells, row, "الكمية", "1");
                    profit(cells, row, "اجمالي البيع", "اجمالي التكلفة", base, profit);
                    ReportTableAssertions.total(cells, "الاجمالي العام", "الربح", profit);
                }
                case CUSTOMER_PROFIT -> {
                    var row = ReportTableAssertions.row(cells, partyName, "العميل");
                    profit(cells, row, "المبيعات بدون الضريبة", "اجمالي التكلفة", base, profit);
                    ReportTableAssertions.total(cells, "الاجمالي العام", "الربح", profit);
                }
            }
        }
    }

    private void profit(
            List<Cell> cells,
            Cell row,
            String revenueColumn,
            String costColumn,
            String revenue,
            String profit) {
        ReportTableAssertions.amount(cells, row, revenueColumn, revenue);
        ReportTableAssertions.amount(cells, row, costColumn, "80");
        ReportTableAssertions.amount(cells, row, "الربح", profit);
    }
}

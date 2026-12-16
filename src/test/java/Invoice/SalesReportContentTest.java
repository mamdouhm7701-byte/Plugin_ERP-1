/* شرح الملف: يراجع صفوف تقارير المبيعات وأرقامها، ويتأكد أن تكلفة البيع التاريخية تظل ثابتة بعد تغيير تكلفة الصنف. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class SalesReportContentTest extends SalesScenarioTest {
    enum Report {
        DETAIL("تقرير المبيعات", "invoiceReport", "استعراض تفصيلي"),
        DUE_DATE("تقرير المبيعات بتاريخ الاستحقاق", "invoiceByDueDateReport", "استعراض"),
        PAYMENTS(
                "تقرير المبيعات بطرق الدفع", "invoiceDetailsReport", "استعراض المبيعات بطرق الدفع"),
        INVOICE_PROFIT(SalesProfitReport.INVOICE),
        ITEM_PROFIT(SalesProfitReport.ITEM),
        CUSTOMER_PROFIT(SalesProfitReport.CUSTOMER);
        final String title, key, button;
        final SalesProfitReport profit;

        Report(String title, String key, String button) {
            this(title, key, button, null);
        }

        Report(SalesProfitReport profit) {
            this(profit.title(), profit.key(), "استعراض", profit);
        }

        Report(String title, String key, String button, SalesProfitReport profit) {
            this.title = title;
            this.key = key;
            this.button = button;
            this.profit = profit;
        }

        public String toString() {
            return title + " — " + button;
        }
    }

    @DataProvider
    public Object[][] salesReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] profitReports() {
        return Arrays.stream(SalesProfitReport.values())
                .map(report -> new Object[] {report})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "profitReports")
    @io.qameta.allure.Story("الربح يحتفظ بتكلفة الصنف وقت البيع")
    @io.qameta.allure.Description(
            "نبيع وحدة قيمتها قبل الضريبة 100 وتكلفتها 80. نراجع أن الربح 20، ثم نغير تكلفة الصنف"
                    + " الحالية إلى 90 ونراجع بقاء تكلفة الفاتورة 80 وربحها 20.")
    public void profitReportRetainsSaleTimeCostAfterCurrentCostChanges(SalesProfitReport kind) {
        Allure.parameter("التقرير", kind.toString());
        prepare("Credit");
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        String price = policy == TaxPolicy.PRICE_INCLUDED ? "115" : "100";
        add(item, "picker");
        if (policy == TaxPolicy.PRICE_INCLUDED) page.slSetLine(item.name(), "السعر", price);
        page.slWaitNet(salesTax.net(price, true));
        var invoice = save(false);
        var stored = data.read(invoice);
        var sale =
                new SalesProfitReport.Sale(
                        stored.get("code").toString(),
                        stored.get("transactionDate").toString().substring(0, 10),
                        customer.name(),
                        item.name(),
                        item.values().get("mainUnitBarcode").toString());
        sameNumber(firstLine(stored).get("costPrice"), "80");
        assertStock("1");
        Allure.step(
                "مراجعة تكلفة 80 وربح 20 قبل تغيير التكلفة الحالية", () -> showProfit(kind, sale));
        Allure.step(
                "تغيير تكلفة صنف الاختبار الحالية إلى 90 والتأكد من حفظها",
                () -> new SalesItemCostFixture(data, item, data.store(1).id()).change("80", "90"));
        Allure.step(
                "إعادة فتح التقرير ومراجعة بقاء تكلفة البيع 80 وربحه 20",
                () -> showProfit(kind, sale));
        sameNumber(firstLine(data.read(invoice)).get("costPrice"), "80");
        assertStock("1");
    }

    private void showProfit(SalesProfitReport kind, SalesProfitReport.Sale sale) {
        try (var report = new ReportCataloguePage(driver)) {
            report.open("sales-reports", "تقارير المبيعات", kind.title(), kind.key());
            report.choose("العميل", customer.name());
            report.show("استعراض");
            kind.verify(report.cells(), sale, "80", "20", Optional.of("100"));
        }
    }

    @Test(dataProvider = "salesReports")
    public void filteredReportMatchesOwnedInvoiceAndIndependentTotals(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        String date = page.slListFixtureDate();
        var invoice = new SalesSeedInvoices(data).forList(1, "Sales", date, "1", "0");
        String code = data.read(invoice).get("code").toString();
        String partyName = data.customer().name(), itemName = data.itemInPrimaryStore().name();
        String barcode = data.itemInPrimaryStore().values().get("mainUnitBarcode").toString();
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
        new SalesSeedInvoices(data).forList(2, "Sales", date, "2", "0");
        String excludedParty = data.customer().name();
        String excludedItem = data.itemInPrimaryStore().name();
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
                case INVOICE_PROFIT, ITEM_PROFIT, CUSTOMER_PROFIT ->
                        kind.profit.verify(
                                cells,
                                new SalesProfitReport.Sale(
                                        code, date, partyName, itemName, barcode),
                                "80",
                                profit,
                                Optional.of(base));
            }
        }
    }
}

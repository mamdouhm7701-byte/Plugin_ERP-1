/* شرح الملف: أربع حالات مستقلة للسداد الجزئي والكامل للعميل والمورد. يخصص السند لنفس الفاتورة ثم يراجع المتبقي وفئات العمر والإجماليات، أو غياب الدين بعد السداد الكامل مع بقاء التقرير صالحًا. يحذف السند قبل الفاتورة وباقي بيانات التجربة. */
package FinancialMovementsTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerDebtPartialPaymentTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @DataProvider
    public Object[][] dealerKinds() {
        return new Object[][] {{false}, {true}};
    }

    @Test(dataProvider = "dealerKinds")
    public void allocatedPartialPaymentMatchesRemainingDebtAndReportTotals(boolean supplier) {
        reviewPayment(supplier, false);
    }

    @Test(dataProvider = "dealerKinds")
    public void allocatedFullPaymentLeavesNoOutstandingDealerDebt(boolean supplier) {
        reviewPayment(supplier, true);
    }

    private void reviewPayment(boolean supplier, boolean full) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        var invoice = data.invoice(supplier, new BigDecimal("50"));
        var dealer = supplier ? data.supplier(1) : data.customer(1);
        var source = data.read(invoice);
        String date = source.get("transactionDate").toString().substring(0, 10);
        Assert.assertEquals(date, LocalDate.now().toString(), "فاتورة حديثة لهذه المراجعة");
        Assert.assertEquals(source.get("paymentType"), "Credit");
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .taxPolicy();
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "partial-debt-line",
                                        BigDecimal.ONE,
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        true)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        TestSupport.DecimalAmountAssertions.amount(
                source.get("net"), expected.getNet().toPlainString());
        String paid = full ? expected.getNet().toPlainString() : "25";
        String remaining = expected.getNet().subtract(new BigDecimal(paid)).toPlainString();
        prepare(false);
        Assert.assertEquals(party.id(), dealer.id(), "السند لنفس متعامل الفاتورة");
        fill(paid, false, false);
        allocateOwnInvoice(paid);
        Assert.assertEquals(
                allocationInvoice.id(), invoice.id(), "تخصيص السند للفاتورة الأصلية نفسها");
        var payment = persist(false, paid);
        // Existing persistence checks verify the saved allocation ID and its exact value.
        TestSupport.DecimalAmountAssertions.amount(data.read(payment).get("value"), paid);
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("قيمة الفاتورة", expected.getNet().toPlainString());
        Allure.parameter("السداد المخصص", paid);
        Allure.parameter("الدين المتبقي", remaining);
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير أعمار ديون الموردين" : "تقرير أعمار ديون العملاء",
                    supplier ? "supplierDebtAgingReport" : "customerDebtAgingReport");
            report.choose(supplier ? "المورد" : "العميل", dealer.name());
            boolean period = report.asOfDate(date, date);
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), dealer.id());
            Assert.assertEquals(filters.get("toDate"), date);
            if (period) Assert.assertEquals(filters.get("fromDate"), date);
            var cells = report.allPages(10);
            if (full) {
                ReportTableAssertions.excludes(cells, dealer.name());
                var headers = cells.stream().filter(c -> c.text().equals("الرصيد الحالي")).toList();
                var totals = cells.stream().filter(c -> c.text().equals("الإجمالي")).toList();
                Assert.assertEquals(headers.size(), 1, "عنوان الرصيد ظاهر في التقرير المسدد");
                Assert.assertEquals(totals.size(), 1, "صف الإجمالي ظاهر رغم عدم وجود ديون");
                var header = headers.getFirst();
                var total = totals.getFirst();
                Assert.assertEquals(header.page(), total.page());
                Assert.assertTrue(total.y() > header.y());
                Assert.assertFalse(
                        cells.stream()
                                .anyMatch(
                                        c ->
                                                c.page().equals(header.page())
                                                        && c.y() > header.y() + header.height()
                                                        && c.y() <= total.y() + total.height()
                                                        && c.text()
                                                                .replace(",", "")
                                                                .matches(
                                                                        "[+-]?[0-9]+(?:\\.[0-9]+)?")),
                        "التقرير المسدد لا يعرض مبلغ دين تحت عناوين الأعمار أو الإجمالي");
                return;
            }
            var row =
                    ReportTableAssertions.row(cells, dealer.name(), supplier ? "المورد" : "العميل");
            ReportTableAssertions.amount(cells, row, "الرصيد الحالي", remaining);
            ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", remaining);
            for (String heading : DealerDebtAgeBuckets.columns(supplier)) {
                String value = heading.equals("من1_30") ? remaining : "0";
                ReportTableAssertions.amount(cells, row, heading, value);
                ReportTableAssertions.total(cells, "الإجمالي", heading, value);
            }
        }
    }
}

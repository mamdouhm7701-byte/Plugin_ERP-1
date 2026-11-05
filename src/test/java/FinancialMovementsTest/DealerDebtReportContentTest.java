/* شرح الملف: حالتان مستقلتان لأعمار ديون العميل والمورد بفاتورة آجلة حديثة معلومة القيمة، مع فاتورة متعامل آخر خارج الفلتر. يراجع الرصيد الحالي وفئات العمر وإجمالياتها دون افتراض تاريخ استحقاق غير محفوظ، وينظف بيانات التجربة بعد المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerDebtReportContentTest extends FinancialScenarioTest {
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
    public void currentUnpaidInvoiceMatchesDebtBucketsAndExcludesOtherDealer(boolean supplier) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        var invoice = data.invoice(supplier, new BigDecimal("50"));
        var target = supplier ? data.supplier(1) : data.customer(1);
        var stored = data.read(invoice);
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .taxPolicy();
        var totals =
                Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.calculate(
                        List.of(
                                new Plugin_ERP.Business.Calculator.PolicyInvoiceLine(
                                        "debt-line",
                                        BigDecimal.ONE,
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        Plugin_ERP.Models.DiscountType.VALUE,
                                        true)),
                        policy,
                        2,
                        Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.TaxRounding.INVOICE);
        String net = totals.getNet().toPlainString();
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), net);
        Assert.assertEquals(stored.get("paymentType"), "Credit", "الفاتورة المحفوظة آجلة");
        Assert.assertEquals(invoice.values().get("payments"), List.of(), "التجهيز لا يرسل دفعات");
        if (stored.get("paid") != null)
            TestSupport.DecimalAmountAssertions.amount(stored.get("paid"), "0");
        String date = stored.get("transactionDate").toString().substring(0, 10);
        Assert.assertEquals(date, LocalDate.now().toString(), "فاتورة حديثة في يوم التجربة");
        data.beginScenario();
        data.invoice(supplier, new BigDecimal("20"));
        var control = supplier ? data.supplier(1) : data.customer(1);
        Assert.assertNotEquals(target.id(), control.id());
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.step(
                "فاتورة آجلة حديثة بأساس سعر100 وصافي مستقل "
                        + net
                        + " غير مسدد؛ فاتورة مقارنة بأساس40 لمتعامل آخر");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير أعمار ديون الموردين" : "تقرير أعمار ديون العملاء",
                    supplier ? "supplierDebtAgingReport" : "customerDebtAgingReport");
            report.choose(supplier ? "المورد" : "العميل", target.name());
            boolean period = report.asOfDate(date, date);
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), target.id());
            Assert.assertEquals(filters.get("toDate"), date);
            if (period) Assert.assertEquals(filters.get("fromDate"), date);
            var cells = report.allPages(10);
            ReportTableAssertions.excludes(cells, control.name());
            var row =
                    ReportTableAssertions.row(cells, target.name(), supplier ? "المورد" : "العميل");
            for (String heading : List.of("الرصيد الحالي", "من1_30")) {
                ReportTableAssertions.amount(cells, row, heading, net);
                ReportTableAssertions.total(cells, "الإجمالي", heading, net);
            }
            var zeroColumns =
                    supplier
                            ? List.of("من30_45", "من45_60", "من60_90", "من90_120", "من120+السابق")
                            : List.of("من30_60", "من60_90", "من90_120", "من120+السابق");
            for (String heading : zeroColumns) {
                ReportTableAssertions.amount(cells, row, heading, "0");
                ReportTableAssertions.total(cells, "الإجمالي", heading, "0");
            }
        }
    }
}

/* شرح الملف: أربع حالات مستقلة لتقارير السندات والفواتير المخصصة للعملاء والموردين. يطابق سند25 وفاتورته وتاريخهما، وقيمة الفاتورة والمخصص والمتبقي والإجماليات، ويستبعد متعامل المقارنة. ينظف السندات قبل الفواتير والمراجع بعد المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.BranchInvoiceCalculator;
import Plugin_ERP.Business.Calculator.PolicyInvoiceLine;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

public final class AllocationReportContentTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    private record Source(
            FinancialTestData.Record dealer,
            String invoiceCode,
            String invoiceDate,
            String paymentCode,
            String paymentDate) {}

    @DataProvider
    public Object[][] dealers() {
        return new Object[][] {{false}, {true}};
    }

    @Test(dataProvider = "dealers")
    public void allocatedInvoiceReportMatchesIndependentNetAllocatedAndRemaining(boolean supplier) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        var source = create(supplier, "25");
        String dealerCode = data.read(source.dealer()).get("code").toString();
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        var net =
                BranchInvoiceCalculator.calculate(
                                List.of(
                                        new PolicyInvoiceLine(
                                                "allocation-invoice-line",
                                                BigDecimal.ONE,
                                                new BigDecimal("100"),
                                                BigDecimal.ZERO,
                                                DiscountType.VALUE,
                                                true)),
                                policy,
                                2,
                                BranchInvoiceCalculator.TaxRounding.INVOICE)
                        .getNet();
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        allocationInvoice = null;
        var control = create(supplier, "40");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير المشتريات المخصصة" : "تقرير المبيعات المخصصة",
                    supplier ? "allocatedPurchReport" : "allocatedSalesReport");
            report.choose(supplier ? "المورد" : "العميل", source.dealer().name());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.dealer().name());
            ReportTableAssertions.labeledText(
                    cells,
                    supplier ? "المورد" : "العميل",
                    dealerCode + " - " + source.dealer().name());
            var row =
                    ReportTableAssertions.row(
                            cells,
                            source.invoiceCode(),
                            "كود الفاتورة",
                            "تاريخ الفاتورة",
                            source.invoiceDate());
            ReportTableAssertions.text(cells, row, "تاريخ الفاتورة", source.invoiceDate());
            String remaining = net.subtract(new BigDecimal("25")).toPlainString();
            for (var column :
                    Map.of(
                                    "القيمة قبل التخصيص",
                                    net.toPlainString(),
                                    "القيمة المخصصة",
                                    "25",
                                    "المتبقي",
                                    remaining)
                            .entrySet()) {
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الإجمالي", column.getKey(), column.getValue());
            }
        }
    }

    private Source create(boolean supplier, String amount) {
        var invoice = data.invoice(supplier, new BigDecimal("50"));
        var invoiceData = data.read(invoice);
        prepare(false);
        fill(amount, false, false);
        allocateOwnInvoice(amount);
        Assert.assertEquals(allocationInvoice.id(), invoice.id());
        var payment = persist(false, amount);
        var saved = data.read(payment);
        return new Source(
                party,
                invoiceData.get("code").toString(),
                invoiceData.get("transactionDate").toString().substring(0, 10),
                saved.get("code").toString(),
                saved.get("transactionDate").toString().substring(0, 10));
    }

    @Test(dataProvider = "dealers")
    public void allocatedReportMatchesExactPaymentInvoiceAmountAndExcludesOtherDealer(
            boolean supplier) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        var source = create(supplier, "25");
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        allocationInvoice = null;
        var control = create(supplier, "40");
        String dealerCode = data.read(source.dealer()).get("code").toString();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير سندات الصرف المخصصة" : "تقرير سندات القبض المخصصة",
                    supplier ? "paymentAllocationReport" : "collectionAllocationReport");
            report.choose(supplier ? "المورد" : "العميل", source.dealer().name());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.dealer().name());
            ReportTableAssertions.labeledText(
                    cells,
                    supplier ? "المورد" : "العميل",
                    dealerCode + " - " + source.dealer().name());
            ReportTableAssertions.labeledText(cells, "رقم الإيصال", source.paymentCode());
            ReportTableAssertions.labeledText(cells, "تاريخ الإيصال", source.paymentDate());
            ReportTableAssertions.labeledText(cells, "قيمة الإيصال", "25.00");
            var row =
                    ReportTableAssertions.row(
                            cells,
                            source.invoiceCode(),
                            "رقم الفاتورة",
                            "تاريخ الفاتورة",
                            source.invoiceDate());
            ReportTableAssertions.text(cells, row, "تاريخ الفاتورة", source.invoiceDate());
            ReportTableAssertions.amount(cells, row, "القيمة المخصصة للفاتورة", "25");
            ReportTableAssertions.total(cells, "الإجمالي", "القيمة المخصصة للفاتورة", "25");
        }
    }
}

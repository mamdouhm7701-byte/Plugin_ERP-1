/* شرح الملف: يراجع مبيعات عميل واحد موزعة على أشهر السنة، ويطابق المبلغ والمندوب والكود والإجماليات، ويستبعد مبيعات عميل آخر. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

public final class CustomerMonthlySalesContentTest extends SalesScenarioTest {
    private String date, customerName, customerCode, agentName, otherCustomer, otherAgent;
    private BigDecimal expectedNet;
    private Object controlAgentId;

    private void prepareReports() {
        if (otherCustomer != null) return;
        date = page.slListFixtureDate();
        data.seedInvoice(1, "Sales", date, "3", "0");
        customerName = data.customer().name();
        customerCode = data.read(data.customer()).get("code").toString();
        agentName = data.agent().name();
        boolean itemTaxExempt = !Boolean.TRUE.equals(data.item(1).values().get("isTaxable"));
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "monthly-owned-line",
                                        new BigDecimal("3"),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        itemTaxExempt)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        expectedNet = expected.getNet();
        data.beginScenario();
        data.seedInvoice(2, "Sales", date, "2", "0");
        otherCustomer = data.customer().name();
        otherAgent = data.agent().name();
        controlAgentId = data.agent().id();
    }

    private ReportCataloguePage open() {
        prepareReports();
        var report = new ReportCataloguePage(driver);
        report.open(
                "customers-and-suppliers",
                "تقارير العملاء والموردين",
                "تقرير مبيعات العملاء بالشهور",
                "customerMonthlySalesReport");
        report.choose("العميل", customerName);
        return report;
    }

    private void verify(ReportCataloguePage report) {
        var cells = report.cells();
        ReportTableAssertions.excludes(cells, otherCustomer);
        ReportTableAssertions.excludes(cells, otherAgent);
        var row = ReportTableAssertions.row(cells, customerName, "العميل");
        ReportTableAssertions.text(cells, row, "الكود", customerCode);
        ReportTableAssertions.text(cells, row, "المندوب", agentName);
        List<String> months =
                List.of(
                        "يناير", "فبراير", "مارس", "ابريل", "مايو", "يونيو", "يوليو", "اغسطس",
                        "سبتمبر", "اكتوبر", "نوفمبر", "ديسمبر");
        int invoiceMonth = LocalDate.parse(date).getMonthValue();
        for (int month = 1; month <= 12; month++) {
            String amount = month == invoiceMonth ? expectedNet.toPlainString() : "0";
            ReportTableAssertions.amount(cells, row, months.get(month - 1), amount);
            ReportTableAssertions.total(cells, "الاجمالي", months.get(month - 1), amount);
        }
        ReportTableAssertions.labeledText(cells, "الاجمالي العام", expectedNet.toPlainString());
    }

    @Test
    public void customerMonthMatchesIndependentNetAndOtherMonthsAreZero() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void matchingAgentKeepsOwnCustomerAndAllMonthlyTotals() {
        try (var report = open()) {
            report.choose("مندوب", agentName);
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void conflictingAgentRemovesPreviouslyVisibleCustomer() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.choose("مندوب", otherAgent);
            report.show("استعراض");
            var filters = (java.util.Map<?, ?>) report.requestedFilters().get("filters");
            org.testng.Assert.assertEquals(
                    filters.get("agentId"),
                    controlAgentId,
                    "معرف المندوب المختلف المرسل للتقرير الشهري");
            io.qameta.allure.Allure.addAttachment(
                    "Monthly report outgoing filters",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(report.requestedFilters()),
                    ".json");
            ReportTableAssertions.excludes(report.cells(), customerName);
            ReportTableAssertions.excludes(report.cells(), otherCustomer);
        }
    }

    @Test
    public void earlierEndDateRemovesPreviouslyVisibleMonthlySale() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.text("الي تاريخ", LocalDate.parse(date).minusDays(1) + " 23:59");
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), customerName);
            ReportTableAssertions.excludes(report.cells(), otherCustomer);
        }
    }
}

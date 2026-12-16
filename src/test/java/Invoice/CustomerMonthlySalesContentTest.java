/* شرح الملف: يراجع مبيعات عميل واحد موزعة على أشهر السنة، ويطابق المبلغ والمندوب والكود والإجماليات، ويستبعد مبيعات عميل آخر. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.testng.annotations.Test;

public final class CustomerMonthlySalesContentTest extends SalesScenarioTest {
    private String date, customerName, customerCode, agentName, otherCustomer, otherAgent;
    private BigDecimal expectedNet;
    private Object controlAgentId;

    private void excludesOwnedCustomerRow(ReportCataloguePage report) {
        ReportTableAssertions.excludesRow(
                report.cells(), customerCode, "الكود", "العميل", customerName);
        ReportTableAssertions.excludes(report.cells(), otherCustomer);
    }

    private void sentDayMatches(ReportCataloguePage report, String key, String expected) {
        var filters = (java.util.Map<?, ?>) report.requestedFilters().get("filters");
        org.testng.Assert.assertNotNull(filters, "Monthly report request filters are unavailable");
        Object value = filters.get(key);
        org.testng.Assert.assertTrue(
                value instanceof String && value.toString().length() >= 10,
                "Monthly report request omitted date filter: " + key);
        org.testng.Assert.assertEquals(value.toString().substring(0, 10), expected, key);
    }

    private void prepareReports() {
        if (otherCustomer != null) return;
        date = page.slListFixtureDate();
        new SalesSeedInvoices(data).forList(1, "Sales", date, "3", "0");
        customerName = data.customer().name();
        customerCode = data.read(data.customer()).get("code").toString();
        agentName = data.agent().name();
        boolean itemTaxExempt =
                !Boolean.TRUE.equals(data.itemInPrimaryStore().values().get("isTaxable"));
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
        new SalesSeedInvoices(data).forList(2, "Sales", date, "2", "0");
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
            excludesOwnedCustomerRow(report);
        }
    }

    @Test
    public void invoiceDayIsIncludedAtBothDateBoundaries() {
        try (var report = open()) {
            report.period(date, date);
            report.show("استعراض");
            sentDayMatches(report, "dateFrom", date);
            sentDayMatches(report, "dateTo", date);
            verify(report);
        }
    }

    @Test
    public void laterStartDateRemovesPreviouslyVisibleMonthlySale() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            String afterInvoice = LocalDate.parse(date).plusDays(1).toString();
            report.date("من تاريخ", afterInvoice);
            report.show("استعراض");
            sentDayMatches(report, "dateFrom", afterInvoice);
            excludesOwnedCustomerRow(report);
        }
    }

    @Test
    public void earlierEndDateRemovesPreviouslyVisibleMonthlySale() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            String beforeInvoice = LocalDate.parse(date).minusDays(1).toString();
            report.date("الي تاريخ", beforeInvoice);
            report.show("استعراض");
            sentDayMatches(report, "dateTo", beforeInvoice);
            excludesOwnedCustomerRow(report);
        }
    }
}

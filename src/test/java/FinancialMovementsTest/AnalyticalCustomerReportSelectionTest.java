package FinancialMovementsTest;

import Plugin_ERP.BranchProfiles.BranchProfileScope;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind;
import Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementPage;

import TestSupport.AnalyticalReportAssertions;
import TestSupport.DecimalAmountAssertions;
import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;
import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/** Native customer selection, independent receipt indicators and complete report output. */
public final class AnalyticalCustomerReportSelectionTest extends FinancialScenarioTest {
    private record Receipt(
            FinancialTestData.Record document, FinancialTestData.Record customer, String amount) {}

    private Receipt first, second;

    protected FinancialMovementKind kind() {
        return FinancialMovementKind.RECEIPT;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    private Receipt saveReceipt(String amount) {
        prepare(false);
        fill(amount, false, false);
        return new Receipt(persist(false, amount), party, amount);
    }

    private void preparedReceipts() {
        if (first == null) {
            first = saveReceipt("100.25");
            data.beginScenario();
            marker = "QA-FM-" + java.util.UUID.randomUUID().toString().substring(0, 12);
            expectedNotes = marker;
            second = saveReceipt("40");
        }
        Assert.assertNotNull(second, "Owned customer selection controls are incomplete");
        Assert.assertNotEquals(first.customer().id(), second.customer().id());
        unchanged();
    }

    private void unchanged() {
        for (var receipt : List.of(first, second)) {
            var saved = data.read(receipt.document());
            Assert.assertEquals(saved.get("id"), receipt.document().id());
            Assert.assertEquals(saved.get("dealerId"), receipt.customer().id());
            Assert.assertEquals(saved.get("notes"), receipt.document().name());
            DecimalAmountAssertions.amount(saved.get("value").toString(), receipt.amount());
        }
    }

    private ReportCataloguePage open(Receipt receipt) {
        var report = new ReportCataloguePage(driver);
        report.open(
                "analytical-customers-and-suppliers",
                "تقارير العملاء والموردين",
                "تقرير كشف حساب العملاء",
                "customerAccountStatement");
        report.choose("العميل", receipt.customer().name());
        return report;
    }

    private void selectedReport(ReportCataloguePage report, Receipt selected, Receipt excluded) {
        report.show("استعراض");
        var request = report.requestedFilters();
        Assert.assertEquals(request.get("reportName"), "DealerAccountStatementTotal-Analytical-ar");
        var filters = (Map<?, ?>) request.get("filters");
        Assert.assertNotNull(filters);
        Assert.assertEquals(filters.get("dealerId"), selected.customer().id());
        Assert.assertEquals(
                filters.get("branchIdList"),
                BranchProfileScope.currentOrSelected().orElseThrow().expected().branchId());
        Assert.assertTrue(report.renderingErrors().isEmpty(), "Analytical report rendering failed");
        report.goToPage(1);
        var indicators = report.cells();
        String closing = new java.math.BigDecimal(selected.amount()).negate().toPlainString();
        AnalyticalReportAssertions.amount(indicators, "عدد العملاء", "CUSTOMERS", "1");
        AnalyticalReportAssertions.amount(indicators, "عدد الحركات", "TRANSACTIONS", "1");
        AnalyticalReportAssertions.amount(indicators, "الرصيد الافتتاحي", "OPENING BALANCE", "0");
        AnalyticalReportAssertions.amount(indicators, "إجمالي المبيعات", "SALES", "0");
        AnalyticalReportAssertions.amount(indicators, "إجمالي المرتجعات", "RETURNS", "0");
        AnalyticalReportAssertions.amount(
                indicators, "إجمالي المتحصلات", "COLLECTIONS", selected.amount());
        AnalyticalReportAssertions.amount(indicators, "الرصيد الختامي", "CLOSING BALANCE", closing);
        AnalyticalReportAssertions.amount(
                indicators, "متوسط سند القبض", "AVG. RECEIPT", selected.amount());
        AnalyticalReportAssertions.amount(indicators, "متوسط قيمة الفاتورة", "AVG. INVOICE", "0");
        AnalyticalReportAssertions.amount(indicators, "صافي حركة الفترة", "NET MOVEMENT", closing);
        var cells = report.allPages(10);
        Allure.addAttachment(
                "Analytical customer selection cells",
                "application/json",
                new org.json.JSONArray(
                                cells.stream()
                                        .map(
                                                c ->
                                                        Map.of(
                                                                "text",
                                                                c.text(),
                                                                "x",
                                                                c.x(),
                                                                "y",
                                                                c.y(),
                                                                "width",
                                                                c.width(),
                                                                "height",
                                                                c.height()))
                                        .toList())
                        .toString(),
                ".json");
        Assert.assertTrue(
                cells.stream().anyMatch(c -> c.text().contains(selected.customer().name())),
                "Selected owned customer must appear in the generated report");
        ReportTableAssertions.excludes(cells, excluded.customer().name());
    }

    @Test
    @Story("اختيار العميل في التقرير التحليلي يرسل هويته وفرع التشغيل ويستبعد العميل الآخر")
    public void selectedCustomerAndOwnedBranchReachAnalyticalReport() {
        preparedReceipts();
        try (var report = open(first)) {
            selectedReport(report, first, second);
        }
        unchanged();
    }

    @Test
    @Story("تغيير العميل في التقرير التحليلي يستبدل التقرير السابق دون تعديل سندي الاستلام")
    public void changingCustomerReplacesPreviouslySelectedCustomer() {
        preparedReceipts();
        try (var report = open(first)) {
            selectedReport(report, first, second);
            report.close();
            report.choose("العميل", second.customer().name());
            selectedReport(report, second, first);
        }
        unchanged();
    }
}

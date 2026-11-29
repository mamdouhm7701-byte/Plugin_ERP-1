/* شرح الملف: يطبق مراجعة حركة البيع واستبعاد مخزن آخر على تقرير حركة الأصناف التحليلي بنفس البيانات والأرصدة المستقلة. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.AnalyticalReportAssertions;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class AnalyticalStockMovementReportContentTest extends StockMovementReportScenario {
    @Override
    protected String reportRoute() {
        return "analytical-items-reports";
    }

    @Override
    @DataProvider
    public Object[][] movementReports() {
        return new Object[][] {{Report.DETAIL}};
    }

    private ReportCataloguePage openReport(Report kind, MovementFacts facts) {
        var report = new ReportCataloguePage(driver);
        report.open(reportRoute(), "تقارير الأصناف", kind.title, kind.key);
        report.addItem(facts.itemName());
        report.choose("المخزن", data.store(1).name());
        return report;
    }

    private void filtersMatch(ReportCataloguePage report, MovementFacts facts, int store) {
        var request = report.requestedFilters();
        Assert.assertEquals(request.get("reportName"), "ItemTransactionsDetails-Analytical-ar");
        var filters = (java.util.Map<?, ?>) request.get("filters");
        Assert.assertNotNull(filters);
        Assert.assertEquals(filters.get("itemId"), facts.itemId());
        Assert.assertEquals(filters.get("storeId"), data.store(store).id());
    }

    private void saleIndicators(ReportCataloguePage report) {
        var cells = report.cells();
        AnalyticalReportAssertions.amount(cells, "عدد الأصناف", "ITEMS", "1");
        AnalyticalReportAssertions.amount(cells, "عدد الحركات", "TRANSACTIONS", "1");
        AnalyticalReportAssertions.amount(cells, "صافي المبيعات", "NET SALES", "300");
        AnalyticalReportAssertions.amount(cells, "تكلفة المبيعات", "COST OF SALES", "240");
        AnalyticalReportAssertions.amount(cells, "مجمل الربح", "GROSS PROFIT", "60");
        AnalyticalReportAssertions.percentage(cells, "هامش الربح", "GROSS MARGIN", "20");
        AnalyticalReportAssertions.amount(cells, "كمية الصادر", "QTY OUT", "3");
        AnalyticalReportAssertions.amount(cells, "كمية الوارد", "QTY IN", "0");
        AnalyticalReportAssertions.amount(cells, "صافي المشتريات", "NET PURCHASES", "0");
        AnalyticalReportAssertions.amount(cells, "مرتجعات المبيعات", "SALES RETURNS", "0");
        AnalyticalReportAssertions.amount(cells, "إجمالي الخصومات", "DISCOUNTS", "0");
        AnalyticalReportAssertions.amount(cells, "عجز وتوالف (بالتكلفة)", "SHORTAGE & DAMAGE", "0");
    }

    @Override
    @Test(dataProvider = "movementReports")
    public void stockMovementReportMatchesSavedSaleAndKnownRemainingBalance(Report kind) {
        var facts = preparedMovement();
        verifyKnownBalances();
        try (var report = openReport(kind, facts)) {
            report.show("استعراض");
            filtersMatch(report, facts, 1);
            saleIndicators(report);
        }
        verifyKnownBalances();
    }

    @Override
    @Test(dataProvider = "movementReports")
    public void changingStoreExcludesPreviouslyVisibleSaleWithoutChangingBalances(Report kind) {
        var facts = preparedMovement();
        try (var report = openReport(kind, facts)) {
            report.show("استعراض");
            filtersMatch(report, facts, 1);
            saleIndicators(report);
            report.close();
            report.choose("المخزن", data.store(2).name());
            report.show("استعراض");
            filtersMatch(report, facts, 2);
            var cells = report.cells();
            AnalyticalReportAssertions.amount(cells, "عدد الحركات", "TRANSACTIONS", "0");
            AnalyticalReportAssertions.amount(cells, "صافي المبيعات", "NET SALES", "0");
            AnalyticalReportAssertions.amount(cells, "تكلفة المبيعات", "COST OF SALES", "0");
            AnalyticalReportAssertions.amount(cells, "مجمل الربح", "GROSS PROFIT", "0");
            AnalyticalReportAssertions.amount(cells, "كمية الصادر", "QTY OUT", "0");
        }
        verifyKnownBalances();
    }
}

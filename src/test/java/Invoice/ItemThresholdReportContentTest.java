/* شرح الملف: ثلاث حالات مستقلة لبيانات الأصناف وحدود المخزون. يطابق الباركود والاسم والفئة والوحدة، ثم الأرصدة والحد الأدنى، ثم الصنف الناقص وفرق500. تستخدم الحالات نفس بيانات القراءة وتنظفها بعد المجموعة. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.ReportTableAssertions;
import java.util.List;
import org.testng.annotations.Test;

public final class ItemThresholdReportContentTest extends SalesScenarioTest {
    private SalesTestData.Record below, above, atMinimum, control;

    private SalesTestData.Record create(String key, int store, int balance, int minimum) {
        var recipe = data.itemValues();
        recipe.put(
                "stores",
                List.of(
                        SalesTestData.fields(
                                "storeId",
                                data.store(store).id(),
                                "openingBalance",
                                balance,
                                "currentBalance",
                                balance,
                                "costPrice",
                                80,
                                "minimumLimit",
                                minimum,
                                "reorderLimit",
                                1700,
                                "isActive",
                                true,
                                "itemPlace",
                                "QA")));
        return data.fixture(key, "Items", recipe);
    }

    private void prepareReports() {
        if (below == null) {
            below = create("report-below", 1, 1000, 1500);
            above = create("report-above", 1, 2000, 1500);
            atMinimum = create("report-at-minimum", 1, 1500, 1500);
            control = create("report-other-store", 2, 17, 0);
        }
    }

    private ReportCataloguePage openReport(String title, String key) {
        var report = new ReportCataloguePage(driver);
        report.open("items-reports", "تقارير الأصناف", title, key);
        report.choose("المخزن", data.store(1).name());
        report.show("استعراض");
        return report;
    }

    private void scope(List<Cell> cells, String storeValueColumn) {
        ReportTableAssertions.excludes(cells, control.name());
        ReportTableAssertions.excludes(cells, data.store(2).name());
        var storeRow = ReportTableAssertions.row(cells, "المخزن", "الباركود");
        ReportTableAssertions.text(cells, storeRow, storeValueColumn, data.store(1).name());
    }

    private Cell itemRow(List<Cell> cells, SalesTestData.Record item) {
        var row = ReportTableAssertions.row(cells, item.name(), "الصنف");
        ReportTableAssertions.text(
                cells, row, "الباركود", item.values().get("mainUnitBarcode").toString());
        return row;
    }

    @Test
    public void itemCatalogueMatchesBothBarcodesNamesCategoriesAndUnits() {
        prepareReports();
        String category = data.category().name(), unit = data.unit(1).name();
        try (var report = openReport("تقرير الاصناف", "itemReport")) {
            var cells = report.cells();
            scope(cells, "الوحدة");
            for (var item : List.of(below, above, atMinimum)) {
                var row = itemRow(cells, item);
                ReportTableAssertions.text(cells, row, "الفئة", category);
                ReportTableAssertions.text(cells, row, "الوحدة", unit);
            }
        }
    }

    @Test
    public void minimumReportMatchesBothKnownBalancesAndMinimumLimits() {
        prepareReports();
        try (var report = openReport("تقرير الحد الأدني للأصناف", "itemsMinimumReport")) {
            var cells = report.cells();
            scope(cells, "حد ادنى");
            var low = itemRow(cells, below);
            var high = itemRow(cells, above);
            ReportTableAssertions.amount(cells, low, "رصيد", "1000");
            ReportTableAssertions.amount(cells, high, "رصيد", "2000");
            ReportTableAssertions.amount(cells, low, "حد ادنى", "1500");
            ReportTableAssertions.amount(cells, high, "حد ادنى", "1500");
            var equal = itemRow(cells, atMinimum);
            ReportTableAssertions.amount(cells, equal, "رصيد", "1500");
            ReportTableAssertions.amount(cells, equal, "حد ادنى", "1500");
        }
    }

    @Test
    public void shortageReportShowsOnlyBelowMinimumAndIndependentDifference() {
        prepareReports();
        try (var report =
                openReport("تقرير الأصناف التي تعدت الحد الأدني", "itemsWithLimitExceededReport")) {
            var cells = report.cells();
            scope(cells, "حد ادنى");
            ReportTableAssertions.excludes(cells, above.name());
            ReportTableAssertions.excludes(cells, atMinimum.name());
            var row = itemRow(cells, below);
            ReportTableAssertions.amount(cells, row, "رصيد", "1000");
            ReportTableAssertions.amount(cells, row, "حد ادنى", "1500");
            ReportTableAssertions.amount(cells, row, "الفرق", "500");
        }
    }
}

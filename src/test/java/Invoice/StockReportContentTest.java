/* شرح الملف: ست حالات مستقلة لمراجعة رصيد وتقييم المخزن وأسعار الأصناف، برصيد معلوم وسعر وتكلفة معلومين، مع صنف مقارنة في مخزن آخر للتأكد من صحة الفلتر. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.annotations.*;

import java.util.*;

public final class StockReportContentTest extends SalesScenarioTest {
    private SalesTestData.Record primary, control;

    enum Report {
        BALANCE("تقرير رصيد المخزن", "storeBalanceReport", "استعراض"),
        EVALUATION("تقرير تقييم المخزن", "storeEvalutionReport", "استعراض"),
        SALE_VALUE("تقرير تقييم المخزن", "storeEvalutionReport", "استعراض تقييم المخزن بسعر البيع"),
        COST_VALUE(
                "تقرير تقييم المخزن", "storeEvalutionReport", "استعراض تقييم المخزن بسعر التكلفة"),
        TOTAL_BALANCE(
                "تقرير اجمالي ارصدة الأصناف بالمخزن", "StoreItemsTotalBalanceReport", "استعراض"),
        PRICES("تقرير اجمالي سعر الصنف", "itemPriceOverallReport", "استعراض");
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
    public Object[][] stockReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "stockReports")
    public void stockReportMatchesKnownBalanceAndValuationAndExcludesOtherStore(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        if (primary == null) primary = data.item(1);
        if (control == null) {
            var recipe = data.itemValues();
            recipe.put(
                    "stores",
                    List.of(
                            SalesTestData.fields(
                                    "storeId",
                                    data.store(2).id(),
                                    "openingBalance",
                                    17,
                                    "currentBalance",
                                    17,
                                    "costPrice",
                                    80,
                                    "minimumLimit",
                                    0,
                                    "reorderLimit",
                                    0,
                                    "isActive",
                                    true,
                                    "itemPlace",
                                    "QA")));
            control = data.fixture("stock-report-control", "Items", recipe);
        }
        sameNumber(data.balance(primary, 1), "1000");
        sameNumber(data.balance(control, 2), "17");
        String barcode = primary.values().get("mainUnitBarcode").toString();
        Allure.step(
                "تجهيز صنف برصيد 1000 وسعر بيع 100 وتكلفة 80، وصنف مقارنة برصيد 17 في مخزن آخر");
        try (var report = new ReportCataloguePage(driver)) {
            report.open("items-reports", "تقارير الأصناف", kind.title, kind.key);
            report.choose("المخزن", data.store(1).name());
            report.show(kind.button);
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.name());
            ReportTableAssertions.excludes(cells, data.store(2).name());
            var row =
                    kind == Report.PRICES
                            ? ReportTableAssertions.row(cells, data.store(1).name(), "المخزن")
                            : ReportTableAssertions.row(cells, primary.name(), "الصنف");
            if (kind != Report.PRICES) ReportTableAssertions.text(cells, row, "الباركود", barcode);
            switch (kind) {
                case BALANCE -> {
                    ReportTableAssertions.amount(cells, row, "رصيد اول الفترة", "1000");
                    ReportTableAssertions.amount(cells, row, "البضاعة المباعة", "0");
                    ReportTableAssertions.amount(cells, row, "رصيد اخر الفترة", "1000");
                    ReportTableAssertions.amountLeftOf(
                            cells, row, "القيمة", "رصيد اول الفترة", "100000");
                    ReportTableAssertions.amountLeftOf(
                            cells, row, "القيمة", "رصيد اخر الفترة", "100000");
                    ReportTableAssertions.total(cells, "الاجمالي العام", "رصيد اخر الفترة", "1000");
                }
                case TOTAL_BALANCE -> {
                    ReportTableAssertions.amount(cells, row, "الرصيد الإفتتاحي", "1000");
                    ReportTableAssertions.amount(cells, row, "اجمالي الوارد", "0");
                    ReportTableAssertions.amount(cells, row, "اجمالي الصادر", "0");
                    ReportTableAssertions.amount(cells, row, "الرصيد (بالوحدة الصغرى)", "1000");
                    ReportTableAssertions.total(
                            cells, "إجمالى عام", "الرصيد (بالوحدة الصغرى)", "1000");
                }
                case EVALUATION, SALE_VALUE, COST_VALUE -> {
                    ReportTableAssertions.amount(cells, row, "رصيد", "1000");
                    if (kind != Report.COST_VALUE) {
                        ReportTableAssertions.amount(cells, row, "بيع", "100");
                        ReportTableAssertions.amount(cells, row, "اجمالي بيع", "100000");
                        ReportTableAssertions.total(cells, "إجمالى عام", "اجمالي بيع", "100000");
                    }
                    if (kind != Report.SALE_VALUE) {
                        ReportTableAssertions.amount(cells, row, "تكلفة", "80");
                        ReportTableAssertions.amount(cells, row, "اجمالي تكلفه", "80000");
                        ReportTableAssertions.total(cells, "إجمالى عام", "اجمالي تكلفه", "80000");
                    }
                }
                case PRICES -> {
                    ReportTableAssertions.labeledText(cells, "الصنف", primary.name());
                    ReportTableAssertions.text(cells, row, "الوحدة", data.unit(1).name());
                    ReportTableAssertions.amount(cells, row, "الرصيد", "1000");
                    ReportTableAssertions.amount(cells, row, "سعر البيع", "100");
                    ReportTableAssertions.amount(cells, row, "سعر التكلفه", "80");
                    ReportTableAssertions.amount(cells, row, "القيمة بالبيع", "100000");
                    ReportTableAssertions.amount(cells, row, "القيمة بالتكلفة", "80000");
                    ReportTableAssertions.total(cells, "الإجمالى العام", "الرصيد", "1000");
                }
            }
        }
        sameNumber(data.balance(primary, 1), "1000");
        sameNumber(data.balance(control, 2), "17");
    }
}

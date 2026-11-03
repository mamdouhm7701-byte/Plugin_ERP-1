/* شرح الملف: إحدى عشرة حالة مستقلة لمراجعة رصيد وتقييم المخزن وأسعار الأصناف، برصيد معلوم وسعر وتكلفة معلومين، مع صنف مقارنة في مخزن آخر للتأكد من صحة الفلتر. */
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

    private void prepareStock() {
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
    }

    @Test(dataProvider = "stockReports")
    public void stockReportMatchesKnownBalanceAndValuationAndExcludesOtherStore(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        prepareStock();
        Allure.step(
                "تجهيز صنف برصيد 1000 وسعر بيع 100 وتكلفة 80، وصنف مقارنة برصيد 17 في مخزن آخر");
        try (var report = new ReportCataloguePage(driver)) {
            report.open("items-reports", "تقارير الأصناف", kind.title, kind.key);
            report.choose("المخزن", data.store(1).name());
            report.show(kind.button);
            verifyPrimary(kind, report);
        }
        sameNumber(data.balance(primary, 1), "1000");
        sameNumber(data.balance(control, 2), "17");
    }

    private void verifyPrimary(Report kind, ReportCataloguePage report) {
        ReportTableAssertions.excludes(report.cells(), control.name());
        ReportTableAssertions.excludes(report.cells(), data.store(2).name());
        verifyKnownItem(kind, report, primary, 1, "1000");
    }

    private void verifyKnownItem(
            Report kind,
            ReportCataloguePage report,
            SalesTestData.Record record,
            int storeIndex,
            String balance) {
        String saleValue =
                new java.math.BigDecimal(balance)
                        .multiply(new java.math.BigDecimal("100"))
                        .toPlainString();
        String costValue =
                new java.math.BigDecimal(balance)
                        .multiply(new java.math.BigDecimal("80"))
                        .toPlainString();
        String barcode = record.values().get("mainUnitBarcode").toString();
        var cells = report.cells();
        var row =
                kind == Report.PRICES
                        ? ReportTableAssertions.row(cells, data.store(storeIndex).name(), "المخزن")
                        : ReportTableAssertions.row(cells, record.name(), "الصنف");
        if (kind != Report.PRICES) ReportTableAssertions.text(cells, row, "الباركود", barcode);
        switch (kind) {
            case BALANCE -> {
                ReportTableAssertions.amount(cells, row, "رصيد اول الفترة", balance);
                ReportTableAssertions.amount(cells, row, "البضاعة المباعة", "0");
                ReportTableAssertions.amount(cells, row, "رصيد اخر الفترة", balance);
                ReportTableAssertions.amountLeftOf(
                        cells, row, "القيمة", "رصيد اول الفترة", saleValue);
                ReportTableAssertions.amountLeftOf(
                        cells, row, "القيمة", "رصيد اخر الفترة", saleValue);
                ReportTableAssertions.total(cells, "الاجمالي العام", "رصيد اخر الفترة", balance);
            }
            case TOTAL_BALANCE -> {
                ReportTableAssertions.amount(cells, row, "الرصيد الإفتتاحي", balance);
                ReportTableAssertions.amount(cells, row, "اجمالي الوارد", "0");
                ReportTableAssertions.amount(cells, row, "اجمالي الصادر", "0");
                ReportTableAssertions.amount(cells, row, "الرصيد (بالوحدة الصغرى)", balance);
                ReportTableAssertions.total(
                        cells, "إجمالى عام", "الرصيد (بالوحدة الصغرى)", balance);
            }
            case EVALUATION, SALE_VALUE, COST_VALUE -> {
                ReportTableAssertions.amount(cells, row, "رصيد", balance);
                if (kind != Report.COST_VALUE) {
                    ReportTableAssertions.amount(cells, row, "بيع", "100");
                    ReportTableAssertions.amount(cells, row, "اجمالي بيع", saleValue);
                    ReportTableAssertions.total(cells, "إجمالى عام", "اجمالي بيع", saleValue);
                }
                if (kind != Report.SALE_VALUE) {
                    ReportTableAssertions.amount(cells, row, "تكلفة", "80");
                    ReportTableAssertions.amount(cells, row, "اجمالي تكلفه", costValue);
                    ReportTableAssertions.total(cells, "إجمالى عام", "اجمالي تكلفه", costValue);
                }
            }
            case PRICES -> {
                ReportTableAssertions.labeledText(cells, "الصنف", record.name());
                ReportTableAssertions.text(cells, row, "الوحدة", data.unit(1).name());
                ReportTableAssertions.amount(cells, row, "الرصيد", balance);
                ReportTableAssertions.amount(cells, row, "سعر البيع", "100");
                ReportTableAssertions.amount(cells, row, "سعر التكلفه", "80");
                ReportTableAssertions.amount(cells, row, "القيمة بالبيع", saleValue);
                ReportTableAssertions.amount(cells, row, "القيمة بالتكلفة", costValue);
                ReportTableAssertions.total(cells, "الإجمالى العام", "الرصيد", balance);
            }
        }
    }

    @DataProvider
    public Object[][] stockSwitchReports() {
        return Arrays.stream(Report.values())
                .filter(kind -> kind != Report.PRICES)
                .map(kind -> new Object[] {kind})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "stockSwitchReports")
    public void changingStoreReplacesPrimaryItemWithOtherStoresKnownBalance(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        prepareStock();
        try (var report = new ReportCataloguePage(driver)) {
            report.open("items-reports", "تقارير الأصناف", kind.title, kind.key);
            report.choose("المخزن", data.store(1).name());
            report.checkbox("اخفاء الارصدة الصفرية", true);
            report.show(kind.button);
            verifyPrimary(kind, report);
            report.close();
            report.choose("المخزن", data.store(2).name());
            report.show(kind.button);
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, primary.name());
            ReportTableAssertions.excludes(cells, data.store(1).name());
            verifyKnownItem(kind, report, control, 2, "17");
        }
        sameNumber(data.balance(primary, 1), "1000");
        sameNumber(data.balance(control, 2), "17");
    }
}

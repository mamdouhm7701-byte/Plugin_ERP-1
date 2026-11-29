/* شرح الملف: حالتان مستقلتان لمحتوى حركة الأصناف الإجمالي والتفصيلي. يحفظ بيع 3 وحدات بسعر 100 ويتأكد من نقص الرصيد من 1000 إلى 997، ثم يراجع صف الحركة وإجمالياتها ويستبعد صنف مخزن آخر. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.annotations.*;

import java.util.*;

public abstract class StockMovementReportScenario extends SalesScenarioTest {
    protected abstract String reportRoute();

    protected record MovementFacts(String itemId, String itemName) {}

    protected final MovementFacts preparedMovement() {
        prepareReadOnlyMovements();
        return new MovementFacts(soldItem.id().toString(), soldItem.name());
    }

    protected final void verifyKnownBalances() {
        sameNumber(data.balance(soldItem, 1), "997");
        sameNumber(data.balance(soldItem, 2), "0");
        sameNumber(data.balance(controlItem, 2), "17");
    }

    private SalesTestData.Record soldItem, controlItem;
    private String code, date, customerName, barcode;

    enum Report {
        TOTAL("تقرير اجمالي الحركات علي الأصناف", "itemTransactionsTotalsReport"),
        DETAIL("تقرير حركة الأصناف تفصيلي", "itemTransactionsDetailsReport");
        final String title, key;

        Report(String title, String key) {
            this.title = title;
            this.key = key;
        }

        public String toString() {
            return title;
        }
    }

    @DataProvider
    public Object[][] movementReports() {
        return Arrays.stream(Report.values())
                .map(report -> new Object[] {report})
                .toArray(Object[][]::new);
    }

    private void prepareReadOnlyMovements() {
        if (soldItem != null) {
            if (controlItem == null)
                throw new AssertionError(
                        "لم يكتمل تجهيز صنف المقارنة؛ لا يمكن مراجعة التقرير ببيانات ناقصة");
            return;
        }
        Allure.step(
                "إنشاء صنف برصيد 1000، وحفظ فاتورة بيع 3 وحدات بسعر 100؛ الرصيد المطلوب بعد الحفظ"
                        + " 997");
        prepare("Credit");
        fill("picker");
        var invoice = save(false);
        assertStock("3");
        soldItem = item;
        var stored = data.read(invoice);
        code = stored.get("code").toString();
        date = stored.get("transactionDate").toString().substring(0, 10);
        customerName = customer.name();
        barcode = soldItem.values().get("mainUnitBarcode").toString();
        var values = data.itemValues();
        values.put(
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
        controlItem = data.fixture("movement-report-control", "Items", values);
    }

    @Test(dataProvider = "movementReports")
    public void changingStoreExcludesPreviouslyVisibleSaleWithoutChangingBalances(Report kind) {
        prepareReadOnlyMovements();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(reportRoute(), "تقارير الأصناف", kind.title, kind.key);
            report.choose("المخزن", data.store(1).name());
            report.show("استعراض");
            if (kind == Report.TOTAL) {
                var row = ReportTableAssertions.row(report.cells(), soldItem.name(), "الصنف");
                ReportTableAssertions.amount(report.cells(), row, "كمية المبيعات", "3");
            } else {
                ReportTableAssertions.row(
                        report.cells(), code, "رقم الحركة", "نوع الحركة", "مبيعات");
            }
            report.close();
            report.choose("المخزن", data.store(2).name());
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            org.testng.Assert.assertNotNull(
                    filters, "Stock movement request filters are unavailable");
            org.testng.Assert.assertEquals(filters.get("storeId"), data.store(2).id());
            if (kind == Report.TOTAL) {
                ReportTableAssertions.excludes(report.cells(), soldItem.name());
            } else {
                // Detail reports retain item headings even when the selected store has no sale.
                ReportTableAssertions.excludesRow(
                        report.cells(), code, "رقم الحركة", "نوع الحركة", "مبيعات");
            }
            ReportTableAssertions.excludes(report.cells(), customerName);
        }
        sameNumber(data.balance(soldItem, 1), "997");
        sameNumber(data.balance(soldItem, 2), "0");
        sameNumber(data.balance(controlItem, 2), "17");
    }

    @Test(dataProvider = "movementReports")
    public void stockMovementReportMatchesSavedSaleAndKnownRemainingBalance(Report kind) {
        Allure.parameter("التقرير", kind.title);
        prepareReadOnlyMovements();
        sameNumber(data.balance(soldItem, 1), "997");
        sameNumber(data.balance(controlItem, 2), "17");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(reportRoute(), "تقارير الأصناف", kind.title, kind.key);
            report.choose("المخزن", data.store(1).name());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, controlItem.name());
            if (kind == Report.TOTAL) {
                var row = ReportTableAssertions.row(cells, soldItem.name(), "الصنف");
                ReportTableAssertions.text(cells, row, "الباركود", barcode);
                ReportTableAssertions.amount(cells, row, "كمية المبيعات", "3");
                ReportTableAssertions.amount(cells, row, "قيمةالمبيعات", "300");
                for (String heading :
                        List.of(
                                "كمية المشتريات",
                                "قيمة المشتريات",
                                "كمية م المبيعات",
                                "قيمة م المبيعات",
                                "كمية م المشتريات",
                                "قيمة م المشتريات")) {
                    ReportTableAssertions.amount(cells, row, heading, "0");
                }
                var total = ReportTableAssertions.nextRow(cells, row, "كمية المبيعات");
                ReportTableAssertions.amount(cells, total, "كمية المبيعات", "3");
                ReportTableAssertions.amount(cells, total, "قيمةالمبيعات", "300");
            } else {
                ReportTableAssertions.labeledText(cells, "الصنف", soldItem.name());
                ReportTableAssertions.labeledText(cells, "باركود الصنف", barcode);
                var row =
                        ReportTableAssertions.row(
                                cells, code, "رقم الحركة", "نوع الحركة", "مبيعات");
                ReportTableAssertions.text(cells, row, "المتعامل", customerName);
                ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                ReportTableAssertions.amount(cells, row, "الصادر", "-3");
                ReportTableAssertions.amount(cells, row, "الوارد", "0");
                ReportTableAssertions.amount(cells, row, "السعر", "100");
                ReportTableAssertions.amount(cells, row, "الصافي", "-300");
                ReportTableAssertions.amount(cells, row, "الرصيد الحالي", "997");
                ReportTableAssertions.total(cells, "الإجمالي", "الصادر", "-3");
                ReportTableAssertions.total(cells, "الإجمالي", "الوارد", "0");
                ReportTableAssertions.total(cells, "الإجمالي", "الصافي", "-300");
                ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", "997");
            }
        }
        sameNumber(data.balance(soldItem, 1), "997");
        sameNumber(data.balance(controlItem, 2), "17");
    }
}

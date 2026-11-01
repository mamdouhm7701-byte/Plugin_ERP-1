/* شرح الملف: يراجع خمسة تقارير مشتريات كل منها في حالة مستقلة، بفاتورة آجلة محفوظة من الشاشة لمورد غير خاضع للضريبة، مع مطابقة الصفوف والمبالغ واستبعاد فاتورة مورد المقارنة. */
package Purches;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.DecimalAmountAssertions;
import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class PurchaseReportContentTest extends PurchaseScenarioTest {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    enum Report {
        DETAIL("تقرير المشتريات", "purchaseReport", "استعراض"),
        TOTAL("تقرير المشتريات", "purchaseReport", "استعراض اجمالي"),
        PAYMENTS(
                "تقرير المشتريات بطرق الدفع",
                "purchaseDetailsReport",
                "استعراض المشتريات بطرق الدفع"),
        ITEMS("تقرير مشتريات الأصناف", "purchItemBySupplierReport", "استعراض"),
        SUPPLIERS("تقرير مشتريات الموردين", "supplierPurchaseReport", "استعراض");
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
    public Object[][] purchaseReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "purchaseReports")
    public void filteredReportMatchesSavedUntaxablePurchaseAndExcludesOtherSupplier(Report kind) {
        Allure.parameter("التقرير", kind.toString());
        var invoice = create("picker", "Credit", false);
        var stored = data.read(invoice);
        Assert.assertEquals(
                data.read(supplier).get("isTaxable"), false, "مورد الحالة غير خاضع للضريبة");
        DecimalAmountAssertions.amount(stored.get("net"), "300");
        DecimalAmountAssertions.amount(stored.get("totalTaxes"), "0");
        String code = stored.get("code").toString(), partyName = supplier.name();
        String itemName = item.name(), itemCode = data.read(item).get("code").toString();
        String agentName = agent.name();
        String date = invoice.values().get("transactionDate").toString().substring(0, 10);
        data.beginScenario();
        data.seedPurchase(2, "Purchases", date, "2", "0");
        String otherSupplier = data.supplier().name(), otherItem = data.item(1).name();
        Allure.step(
                "مراجعة فاتورة محفوظة بكمية 3 وسعر 100 وصافي 300 وضريبة صفر، مع استبعاد مورد"
                    + " المقارنة");
        try (var report = new ReportCataloguePage(driver)) {
            report.open("purchase-reports", "تقارير المشتريات", kind.title, kind.key);
            report.choose("المورد", partyName);
            report.show(kind.button);
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, otherSupplier);
            ReportTableAssertions.excludes(cells, otherItem);
            switch (kind) {
                case DETAIL -> {
                    var row = ReportTableAssertions.row(cells, itemName, "اسم الصنف");
                    ReportTableAssertions.text(cells, row, "كود الصنف", itemCode);
                    ReportTableAssertions.amount(cells, row, "الكمية", "3");
                    ReportTableAssertions.amount(cells, row, "السعر", "100");
                    ReportTableAssertions.amount(cells, row, "الصافي", "300");
                    ReportTableAssertions.amount(cells, row, "الضريبة", "0");
                    ReportTableAssertions.total(cells, "الاجمالي العام:", "الصافي", "300");
                    ReportTableAssertions.total(cells, "الاجمالي العام:", "الضريبة", "0");
                }
                case TOTAL -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "رقم الحركة", "المورد", partyName);
                    ReportTableAssertions.text(cells, row, "المندوب", agentName);
                    ReportTableAssertions.text(cells, row, "التاريخ", date);
                    ReportTableAssertions.amount(cells, row, "الكمية", "3");
                    ReportTableAssertions.amount(cells, row, "الصافي", "300");
                    ReportTableAssertions.amount(cells, row, "الضريبة", "0");
                    ReportTableAssertions.total(cells, "الاجمالي العام:", "الصافي", "300");
                }
                case PAYMENTS -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "رقم الحركة", "ملاحظات", invoice.name());
                    ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                    ReportTableAssertions.text(cells, row, "نوع السداد", "آجل");
                    ReportTableAssertions.amount(cells, row, "القيمة", "300");
                    ReportTableAssertions.total(cells, "الاجمالي العام", "القيمة", "300");
                }
                case ITEMS -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, itemName, "الصنف", "المورد", partyName);
                    ReportTableAssertions.text(cells, row, "كود الحركة", code);
                    ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                    ReportTableAssertions.amount(cells, row, "الكمية", "3");
                    ReportTableAssertions.amount(cells, row, "السعر", "100");
                    ReportTableAssertions.amount(cells, row, "الضريبة", "0");
                    ReportTableAssertions.amount(cells, row, "صافي", "300");
                    ReportTableAssertions.total(cells, "الإجمالى العام", "صافي", "300");
                }
                case SUPPLIERS -> {
                    var row =
                            ReportTableAssertions.row(
                                    cells, code, "الكود", "ملاحظات", invoice.name());
                    ReportTableAssertions.text(cells, row, "التاريخ", date);
                    ReportTableAssertions.amount(cells, row, "صافي", "300");
                    ReportTableAssertions.amount(cells, row, "ضريبه", "0");
                    ReportTableAssertions.total(cells, "الأجمالى العام", "صافي", "300");
                }
            }
        }
    }
}

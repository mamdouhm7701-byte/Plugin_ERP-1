/* شرح الملف: ثلاث حالات مستقلة لتقرير مسودة الجرد: الكميات، وقيمة العجز بسعر البيع، وقيمته بسعر التكلفة. تراجع رصيد١٠٠٠ وفعلي١٫٢٥ وعجز٩٩٨٫٧٥ وفائض صفر، وقيمة بيع٩٩٨٧٥ وتكلفة٧٩٩٠٠ وإجمالياتهما. تحذف كل مسودة دون إقفال أو تغيير المخزون. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class InventoryReportContentTest extends InventoryCoverageScenario {
    protected String endpoint() {
        return "Stocktakings";
    }

    protected String route() {
        return "inventory";
    }

    protected String title() {
        return "انشاء محضر جديد";
    }

    protected int stockDirection() {
        return 0;
    }

    @Test
    public void draftQuantityReportMatchesBookActualShortageAndZeroOverflow() {
        review(null);
    }

    @Test
    public void draftSaleValueReportMatchesIndependentShortageValueAndTotals() {
        review("البيع");
    }

    @Test
    public void draftCostValueReportMatchesIndependentShortageValueAndTotals() {
        review("التكلفة");
    }

    private void review(String valuation) {
        prepare("1.25");
        Assert.assertEquals(before.compareTo(new BigDecimal("1000")), 0, "رصيد التجهيز ١٠٠٠");
        var owned = save();
        var saved = documents.read(owned);
        Assert.assertEquals(saved.get("isComplete"), false, "المحضر ما زال مسودة");
        var line = (Map<?, ?>) ((List<?>) saved.get("lines")).getFirst();
        Assert.assertEquals(
                new BigDecimal(line.get("actualQuantity").toString())
                        .compareTo(new BigDecimal("1.25")),
                0,
                "الرصيد الفعلي المحفوظ");
        balance(new BigDecimal("1000"));
        String code = saved.get("code").toString();
        String itemCode = refs.read(item).get("code").toString();
        String store = refs.store(1).name();
        try (var report = new ReportCataloguePage(driver)) {
            report.open("items-reports", "تقارير الأصناف", "تقرير الجرد", "inventoryReport");
            report.code(code);
            report.choose("المخزن", store);
            report.show("تقرير العجز والفائض" + (valuation == null ? "" : " بسعر " + valuation));
            var cells = report.cells();
            ReportTableAssertions.labeledText(cells, "رقم المحضر :", code);
            ReportTableAssertions.labeledText(cells, "المخزن :", store);
            ReportTableAssertions.labeledText(cells, "حالة المحضر", "مفتوح");
            var row = ReportTableAssertions.row(cells, item.name(), "اسم الصنف");
            ReportTableAssertions.text(cells, row, "كود الصنف", itemCode);
            ReportTableAssertions.amount(cells, row, "الرصيد الحالي", "1000");
            ReportTableAssertions.amount(cells, row, "الرصيد الفعلي", "1.25");
            ReportTableAssertions.amount(cells, row, "العجز", "998.75");
            ReportTableAssertions.amount(cells, row, "الفائض", "0");
            if (valuation != null) {
                String shortage = "العجز بسعر " + valuation;
                String overflow = "الفائض بسعر " + valuation;
                String expected =
                        new BigDecimal("998.75")
                                .multiply(new BigDecimal(valuation.equals("البيع") ? "100" : "80"))
                                .toPlainString();
                ReportTableAssertions.amount(cells, row, shortage, expected);
                ReportTableAssertions.amount(cells, row, overflow, "0");
                for (String total : List.of("الاجمالي", "الاجمالي العام")) {
                    ReportTableAssertions.total(cells, total, shortage, expected);
                    ReportTableAssertions.total(cells, total, overflow, "0");
                }
            }
        }
        balance(new BigDecimal("1000"));
    }
}

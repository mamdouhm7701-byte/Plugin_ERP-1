/* شرح الملف: يراجع تقرير مسودة الجرد في حالتي العجز والفائض. يطابق الكميات والقيمة بسعر البيع والتكلفة والإجماليات، ويتأكد من ثبات المخزون قبل تنظيف المسودة. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.DecimalAmountComparison;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.ReportTableAssertions;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class InventoryReportContentTest extends InventoryCoverageScenario {
    private static final BigDecimal BOOK_QUANTITY = new BigDecimal("1000");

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
        review(null, "1.25");
    }

    @Test
    public void draftSaleValueReportMatchesIndependentShortageValueAndTotals() {
        review("البيع", "1.25");
    }

    @Test
    public void draftCostValueReportMatchesIndependentShortageValueAndTotals() {
        review("التكلفة", "1.25");
    }

    @Test
    public void draftQuantityReportMatchesOverflowWithZeroShortage() {
        review(null, "1001.25");
    }

    @Test
    public void draftSaleValueReportMatchesIndependentOverflowAndTotals() {
        review("البيع", "1001.25");
    }

    @Test
    public void draftCostValueReportMatchesIndependentOverflowAndTotals() {
        review("التكلفة", "1001.25");
    }

    private void review(String valuation, String countedQuantity) {
        var actual = new BigDecimal(countedQuantity);
        var variance = actual.subtract(BOOK_QUANTITY);
        var shortage = variance.negate().max(BigDecimal.ZERO);
        var overflow = variance.max(BigDecimal.ZERO);
        prepare(countedQuantity);
        Assert.assertEquals(before.compareTo(BOOK_QUANTITY), 0, "رصيد التجهيز ١٠٠٠");
        var owned = save();
        var saved = documents.read(owned);
        Assert.assertEquals(saved.get("isComplete"), false, "المحضر ما زال مسودة");
        Assert.assertEquals(saved.get("isPosted"), false, "المحضر غير مرحل");
        var line = (Map<?, ?>) ((List<?>) saved.get("lines")).getFirst();
        Assert.assertEquals(
                new BigDecimal(line.get("actualQuantity").toString()).compareTo(actual),
                0,
                "الرصيد الفعلي المحفوظ");
        balance(BOOK_QUANTITY);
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
            exactQuantity(cells, row, "الرصيد الحالي", BOOK_QUANTITY);
            exactQuantity(cells, row, "الرصيد الفعلي", actual);
            exactQuantity(cells, row, "العجز", shortage);
            exactQuantity(cells, row, "الفائض", overflow);
            if (valuation != null) {
                String shortageColumn = "العجز بسعر " + valuation;
                String overflowColumn = "الفائض بسعر " + valuation;
                var unitPrice = new BigDecimal(valuation.equals("البيع") ? "100" : "80");
                String shortageValue = shortage.multiply(unitPrice).toPlainString();
                String overflowValue = overflow.multiply(unitPrice).toPlainString();
                ReportTableAssertions.amount(cells, row, shortageColumn, shortageValue);
                ReportTableAssertions.amount(cells, row, overflowColumn, overflowValue);
                for (String total : List.of("الاجمالي", "الاجمالي العام")) {
                    ReportTableAssertions.total(cells, total, shortageColumn, shortageValue);
                    ReportTableAssertions.total(cells, total, overflowColumn, overflowValue);
                }
            }
        }
        balance(BOOK_QUANTITY);
    }

    private static void exactQuantity(
            List<Cell> cells, Cell row, String heading, BigDecimal expected) {
        var displayed =
                DecimalAmountComparison.decimal(ReportTableAssertions.column(cells, row, heading));
        Assert.assertEquals(
                displayed.compareTo(expected),
                0,
                heading
                        + " المتوقع "
                        + expected.toPlainString()
                        + " والمعروض "
                        + displayed.toPlainString());
    }
}

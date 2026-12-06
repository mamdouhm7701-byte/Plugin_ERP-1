/* شرح الملف: يختار صنفًا محددًا لتقرير الباركود، ويطابق اسم الصنف والوحدة وسعر ١٠٠ في الملصق، ويستبعد صنف المقارنة. قراءة الرمز نفسه بالماسح ليست ضمن هذه الحالة. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ItemBarcodeReportContentTest extends SalesScenarioTest {
    @Test
    public void selectedItemLabelMatchesNameUnitAndPriceAndExcludesOtherItem() {
        var selected = data.itemInPrimaryStore(1);
        var control = data.itemInPrimaryStore(2);
        String unit = data.unit(1).name();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "items-reports", "تقارير الأصناف", "تقرير باركود الأصناف", "itemBarCodeReport");
            report.choose("المخزن", data.store(1).name());
            report.addItem(selected.name());
            report.show("استعراض");
            var cells = report.cells();
            var texts = cells.stream().map(c -> c.text().strip()).toList();
            Assert.assertEquals(
                    texts.stream().filter(selected.name()::equals).count(),
                    1L,
                    "اسم صنف التجربة يظهر مرة واحدة في الملصق");
            Assert.assertEquals(
                    texts.stream().filter(unit::equals).count(),
                    1L,
                    "وحدة الصنف تظهر مرة واحدة في الملصق");
            Assert.assertEquals(
                    texts.stream().filter("100.00"::equals).count(), 1L, "سعر الصنف في الملصق ١٠٠");
            TestSupport.ReportTableAssertions.excludes(cells, control.name());
        }
    }
}

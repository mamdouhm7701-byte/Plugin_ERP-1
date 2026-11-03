/* شرح الملف: يراجع قراءة نوع وتاريخ وسداد الفاتورة من بطاقتها تحت العنوان الصحيح، ويرفض غياب العناوين أو تكرارها أو انتقال قيمة من عنوان آخر. لا يفتح البرنامج. */
package Plugin_ERP.System_Modules.Login.Invoice;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesActionsPageTest {
    @Test
    public void matchesValuesToTheirOwnLabels() {
        var summary =
                SalesActionsPage.summaryText(
                        "1\n"
                                + "نوع الحركة\n"
                                + "فاتورة مبيعات\n"
                                + "تاريخ الحركة\n"
                                + "2026-11-02\n"
                                + "نوع السداد\n"
                                + "آجل\n"
                                + "copy");
        Assert.assertEquals(summary.get("نوع الحركة"), "فاتورة مبيعات");
        Assert.assertEquals(summary.get("تاريخ الحركة"), "2026-11-02");
        Assert.assertEquals(summary.get("نوع السداد"), "آجل");
    }

    @Test
    public void missingOrRepeatedLabelsCannotUseAnotherFieldsValue() {
        Assert.expectThrows(
                AssertionError.class,
                () -> SalesActionsPage.summaryText("نوع الحركة\nفاتورة مبيعات\nنوع السداد\nآجل"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        SalesActionsPage.summaryText(
                                "نوع الحركة\nفاتورة مبيعات\nتاريخ الحركة\nنوع السداد\nآجل"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        SalesActionsPage.summaryText(
                                "نوع الحركة\n"
                                        + "فاتورة مبيعات\n"
                                        + "تاريخ الحركة\n"
                                        + "2026-11-02\n"
                                        + "تاريخ الحركة\n"
                                        + "2026-10-01\n"
                                        + "نوع السداد\n"
                                        + "آجل"));
    }
}

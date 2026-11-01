/* شرح الملف: يرفض غياب عمود السند أو رجوع اسم مندوب أو طريقة دفع من سند آخر. */
package FinancialMovementsTest;

import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FinancialListAssertionsTest {
    @Test
    public void exactExpectedValuePasses() {
        TestSupport.DisplayedRowAssertions.text(
                Map.of("المندوب", "مندوب الاختبار"), "مندوب الاختبار", "المندوب");
    }

    @Test
    public void anotherAgentFails() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.text(
                                Map.of("المندوب", "مندوب آخر"), "مندوب الاختبار", "المندوب"));
    }

    @Test
    public void missingAndAmbiguousColumnsFail() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.column(
                                Map.of("العميل", "عميل"), "المندوب"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.column(
                                Map.of("القيمة", "100", "المبلغ", "200"), "القيمة", "المبلغ"));
    }

    @Test
    public void methodMustNotMatchAnUnrelatedColumn() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.text(
                                Map.of("طريقة الدفع", "طريقة أخرى", "الملاحظات", "طريقة الاختبار"),
                                "طريقة الاختبار",
                                "طريقة الدفع"));
    }
}

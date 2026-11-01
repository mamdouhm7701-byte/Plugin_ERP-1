/* شرح الملف: يراجع عقد بيانات نوع الخصم: الحقول المطلوبة للحفظ، واسم حقل النسبة الصحيح، وبقاء التجهيز العادي بلا خصم مالي غير مقصود. */
package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class DiscountTypeFixtureValuesTest {
    @Test
    public void defaultsSatisfyRequiredServerFieldsWithoutAddingAnInvoiceDiscountOrAccount() {
        var values = DiscountTypeFixtureValues.defaults();
        Assert.assertFalse(values.get("secretCode").toString().isBlank());
        Assert.assertEquals(values.get("users"), List.of());
        Assert.assertEquals(values.get("percentage"), 0);
        Assert.assertEquals(values.get("isActive"), true);
        Assert.assertEquals(values.get("hangingTimeApplied"), false);
        Assert.assertFalse(values.containsKey("accountId"));
        Assert.assertFalse(
                values.containsKey("discountPercentage"), "اسم خانة الشاشة ليس اسم حقل الحفظ");
    }

    @Test
    public void separateFixturesKeepDistinctSecretsAndExplicitDecimalPercentagesAndFlags() {
        var first = DiscountTypeFixtureValues.values(new java.math.BigDecimal("12.5"), false, true);
        var second = DiscountTypeFixtureValues.defaults();
        Assert.assertNotEquals(first.get("secretCode"), second.get("secretCode"));
        Assert.assertEquals(first.get("percentage"), new java.math.BigDecimal("12.5"));
        Assert.assertEquals(first.get("isActive"), false);
        Assert.assertEquals(first.get("hangingTimeApplied"), true);
        first.put("percentage", 50);
        Assert.assertEquals(second.get("percentage"), 0);
    }
}

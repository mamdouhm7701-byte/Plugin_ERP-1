/* شرح الملف: مراجعة المبالغ بسماح الكسور المحدد في الإعدادات، مع تطابق المبلغ الصحيح تمامًا.
 */
package TestSupport;

import java.math.*;
import org.testng.Assert;

public final class DecimalAmountAssertions {
    private DecimalAmountAssertions() {}

    public static void atDisplayedPrecision(Object value, BigDecimal expected) {
        matchesExpected(value, expected);
    }

    public static void matchesExpected(Object value, BigDecimal expected) {
        BigDecimal actual = decimal(value);
        boolean matched = Plugin_ERP.Util.DecimalAmountComparison.matches(actual, expected);
        AssertionError failure =
                matched
                        ? null
                        : new AssertionError(
                                "المبلغ غير مطابق: المتوقع "
                                        + expected
                                        + "، الفعلي "
                                        + value
                                        + "؛ السماح للعشري ±"
                                        + Plugin_ERP.Util.DecimalAmountComparison.tolerance()
                                        + "، والمبلغ الصحيح مطابق تمامًا");
        Plugin_ERP.Util.Allur.ScenarioAssertions.recordComparison(
                actual, expected, "مطابقة المبلغ", failure);
        if (failure != null) throw failure;
    }

    public static void amount(Object value, String expected) {
        matchesExpected(value, new BigDecimal(expected.replace(",", "")));
    }

    private static BigDecimal decimal(Object value) {
        if (value == null) Assert.assertNotNull(value, "Required amount is missing");
        return Plugin_ERP.Util.DecimalAmountComparison.decimal(value);
    }
}

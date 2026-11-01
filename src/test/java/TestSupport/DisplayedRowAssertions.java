/* شرح الملف: يطابق النص والمبلغ تحت عنوان العمود الصحيح، ويرفض العمود الغائب أو الملتبس بدل البحث عن القيمة في أي مكان بالصف. */
package TestSupport;

import java.util.*;
import org.testng.Assert;

public final class DisplayedRowAssertions {
    private DisplayedRowAssertions() {}

    public static String column(Map<String, String> row, String... labels) {
        var matches =
                row.entrySet().stream()
                        .filter(
                                e ->
                                        Arrays.stream(labels)
                                                .anyMatch(label -> e.getKey().equals(label)))
                        .toList();
        Assert.assertEquals(
                matches.size(),
                1,
                "يجب ظهور عمود واحد واضح باسم "
                        + Arrays.toString(labels)
                        + "؛ الأعمدة الموجودة: "
                        + row.keySet());
        return matches.getFirst().getValue();
    }

    @io.qameta.allure.Step("التحقق أن عمود {label} يعرض القيمة المدخلة: {expected}")
    public static void text(
            Map<String, String> row, String expected, String label, String... aliases) {
        var names = new ArrayList<String>();
        names.add(label);
        names.addAll(List.of(aliases));
        Assert.assertEquals(
                column(row, names.toArray(String[]::new)),
                expected,
                "القيمة المعروضة في عمود " + label + " لا تطابق القيمة المدخلة");
    }

    public static void amount(Map<String, String> row, String expected, String... labels) {
        DecimalAmountAssertions.amount(column(row, labels), expected);
    }
}

/* شرح الملف: يفتح ملف الإكسيل الناتج ويطابق صف التجربة وكل أعمدته بالبيانات المعروفة، ويرفض الاكتفاء بوجود ملف أو قراءة مبلغ من عمود آخر. */
package HumanResourcesTest;

import java.io.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.testng.Assert;

final class HrExportAssertions {
    private HrExportAssertions() {}

    static void workbookRow(byte[] bytes, String code, Map<String, String> expected)
            throws Exception {
        workbookRow(bytes, "الكود", code, expected);
    }

    static void workbookRow(
            byte[] bytes, String codeTitle, String code, Map<String, String> expected)
            throws Exception {
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            var format = new DataFormatter(Locale.ROOT);
            var matches = new ArrayList<Map<String, String>>();
            for (var sheet : workbook) {
                Map<Integer, String> headers = null;
                for (var row : sheet) {
                    var values = new LinkedHashMap<Integer, String>();
                    for (var cell : row)
                        values.put(cell.getColumnIndex(), format.formatCellValue(cell).strip());
                    if (values.containsValue(codeTitle)) {
                        headers = values;
                        continue;
                    }
                    if (headers == null) continue;
                    var actual = new LinkedHashMap<String, String>();
                    for (var entry : headers.entrySet())
                        if (!entry.getValue().isBlank())
                            actual.put(entry.getValue(), values.getOrDefault(entry.getKey(), ""));
                    if (code.equals(actual.get(codeTitle))) matches.add(actual);
                }
            }
            Assert.assertEquals(
                    matches.size(), 1, "ملف الإكسيل لم يعرض صفًا واحدًا بكود التجربة " + code);
            for (var entry : expected.entrySet())
                Assert.assertEquals(
                        matches.getFirst().get(entry.getKey()),
                        entry.getValue(),
                        "قيمة العمود في الإكسيل لا تطابق بيانات التجربة: " + entry.getKey());
            var unchecked = new HashSet<>(matches.getFirst().keySet());
            unchecked.removeAll(expected.keySet());
            unchecked.removeAll(Set.of("actions", "الإجراءات", "العمليات"));
            Assert.assertTrue(unchecked.isEmpty(), "أعمدة إكسيل لم تراجع: " + unchecked);
        }
    }
}

/* شرح الملف: يراجع قراءة الفترة من التقويم الجديد، بما فيها الأرقام العربية والسنة الكبيسة، ويرفض القيم غير الواضحة. */
package Plugin_ERP.Util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AppDatePickerTest {
    @Test
    public void readsBothDisplayedEndpointsWithArabicMonthNames() {
        Assert.assertEquals(
                AppDatePicker.parseRange("١ يناير ٢٠٢٦ - ٣١ ديسمبر ٢٠٢٦"),
                List.of(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        Assert.assertEquals(
                AppDatePicker.parseRange("29 فبراير 2024 - 1 مارس 2024"),
                List.of(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 1)));
        Assert.assertEquals(
                AppDatePicker.parseRange("2026-01-01 - 2026-12-31"),
                List.of(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
    }

    @Test
    public void rejectsMissingAndImpossibleDisplayedDates() {
        Assert.expectThrows(
                IllegalArgumentException.class, () -> AppDatePicker.parseRange("اختر الفترة"));
        Assert.expectThrows(
                DateTimeParseException.class,
                () -> AppDatePicker.parseRange("30 فبراير 2026 - 1 مارس 2026"));
    }
}

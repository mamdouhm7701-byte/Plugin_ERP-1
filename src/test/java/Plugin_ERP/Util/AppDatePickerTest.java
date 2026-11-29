/* شرح الملف: يراجع قراءة الفترة من التقويم الجديد، بما فيها الأرقام العربية والسنة الكبيسة، ويرفض القيم غير الواضحة. */
package Plugin_ERP.Util;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AppDatePickerTest {
    @Test
    public void readsTimestampedRangeCaptionsAndPartialEndpoints() {
        Assert.assertEquals(
                AppDatePicker.parseRange("2026-01-01 00:00 - 2026-12-31 23:59:59"),
                List.of(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        Assert.assertEquals(
                AppDatePicker.parseRange("١ يناير ٢٠٢٦ ٠٠:٠٠ - ٣١ ديسمبر ٢٠٢٦ ٢٣:٥٩"),
                List.of(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        Assert.assertEquals(
                AppDatePicker.partialRange("... - 2026-12-31 23:59"),
                List.of(
                        java.util.Optional.empty(),
                        java.util.Optional.of(LocalDate.of(2026, 12, 31))));
    }

    @Test
    public void rejectsInvalidTimeInsteadOfSilentlyTakingTheDate() {
        for (String invalid : List.of("24:00", "23:60", "23:59:60")) {
            Assert.expectThrows(
                    java.time.DateTimeException.class,
                    () ->
                            AppDatePicker.parseRange(
                                    "2026-01-01 " + invalid + " - 2026-12-31 23:59"));
        }
    }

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

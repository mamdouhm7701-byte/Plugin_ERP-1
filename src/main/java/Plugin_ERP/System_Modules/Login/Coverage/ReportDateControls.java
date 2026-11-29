/* شرح الملف: يختار تاريخ التقرير من الفترة الجديدة أو من الحقل المنفرد، ويقرأ القيمة الظاهرة قبل عرض التقرير. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.AppDatePicker;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.*;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

final class ReportDateControls {
    private ReportDateControls() {}

    static String calendarDate(String label, String value) {
        if (!AppDatePicker.isBoundary(label))
            throw new IllegalArgumentException("حقل تاريخ غير معروف: " + label);
        if (value.matches("\\d{4}-\\d{2}-\\d{2}")) return LocalDate.parse(value).toString();
        LocalDateTime dateTime = LocalDateTime.parse(value.replace(' ', 'T'));
        boolean start = Set.of("من تاريخ", "fromDate", "from date").contains(label);
        LocalTime time = dateTime.toLocalTime();
        if (start
                ? !time.equals(LocalTime.MIDNIGHT)
                : !time.equals(LocalTime.of(23, 59)) && !time.equals(LocalTime.of(23, 59, 59)))
            throw new IllegalArgumentException(
                    "التقويم الجديد يختار يومًا كاملًا؛ لا يمكن تجاهل وقت داخل اليوم");
        return dateTime.toLocalDate().toString();
    }

    static void text(
            WebDriver driver,
            ScreenPage screen,
            WebDriverWait ready,
            Map<String, String> choices,
            String label,
            String value) {
        if (AppDatePicker.isBoundary(label) && AppDatePicker.hasRange(driver)) {
            String selected = calendarDate(label, value);
            new AppDatePicker(driver).selectBoundary(label, selected);
            choices.put(label, selected);
            return;
        }
        By field =
                By.xpath(
                        "//*[self::label or self::legend][normalize-space(.)="
                                + ScreenPage.literal(label)
                                + "]/following::input[not(@type='hidden')][1]");
        screen.type(field, value);
        ready.withMessage("حقل التقرير لم يحتفظ بالقيمة المطلوبة: " + label)
                .until(d -> value.equals(screen.value(field)));
    }

    static boolean select(WebDriver driver, String label, String date) {
        var picker = new AppDatePicker(driver);
        if (AppDatePicker.isBoundary(label) && AppDatePicker.hasRange(driver)) {
            picker.selectBoundary(label, date);
            return true;
        }
        return picker.selectField(label, date);
    }

    static String value(WebDriver driver, String label, Supplier<String> legacy) {
        var picker = new AppDatePicker(driver);
        if (AppDatePicker.isBoundary(label) && AppDatePicker.hasRange(driver))
            return picker.boundary(label);
        String value = picker.fieldValue(label);
        return value == null ? legacy.get() : value;
    }

    static void period(
            WebDriver driver,
            Map<String, String> choices,
            String from,
            String to,
            java.util.function.BiConsumer<String, String> legacy) {
        LocalDate start = LocalDate.parse(from), end = LocalDate.parse(to);
        if (end.isBefore(start))
            throw new IllegalArgumentException("Report period ends before it starts");
        if (AppDatePicker.hasRange(driver)) {
            new AppDatePicker(driver).selectRange(start.toString(), end.toString());
            choices.put("من تاريخ", start.toString());
            choices.put("الي تاريخ", end.toString());
        } else {
            legacy.accept("من تاريخ", start.toString());
            legacy.accept("الي تاريخ", end.toString());
        }
    }

    static boolean asOf(
            WebDriver driver,
            String start,
            String end,
            Map<String, String> choices,
            Runnable legacy) {
        if (!AppDatePicker.hasRange(driver)) {
            legacy.run();
            return false;
        }
        new AppDatePicker(driver).selectRange(start, end);
        choices.put("من تاريخ", start);
        choices.put("الي تاريخ", end);
        return true;
    }
}

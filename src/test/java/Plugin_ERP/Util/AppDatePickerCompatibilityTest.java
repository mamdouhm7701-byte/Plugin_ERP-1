/* شرح الملف: يتأكد أن اختيار وقراءة التاريخ يعملان مع الشكل الجديد، وأن الشاشات القديمة تظل تستخدم حقولها، دون تغيير تاريخ آخر أو إخفاء خطأ حقيقي. لا يتصل ببرنامج ERP. */
package Plugin_ERP.Util;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AppDatePickerCompatibilityTest {
    @Test
    public void retainsLegacyReadAndLetsExistingInputEntryHandleOldScreens() {
        Harness h = new Harness();
        h.modern = false;
        Assert.assertEquals(AppDatePicker.readField(h.driver(), "date", h.legacy), "2026-01-10");
        Assert.assertFalse(AppDatePicker.selectForLocator(h.driver(), h.legacy, "2026-02-11"));
        Assert.assertEquals(h.legacyReads, 1);
        Assert.assertEquals(h.clicks, 0);
    }

    @Test
    public void usesVisibleNewFieldEvenWhenOldMarkupAlsoExists() {
        Harness h = new Harness();
        Assert.assertEquals(AppDatePicker.readField(h.driver(), "date", h.legacy), "2026-01-10");
        Assert.assertEquals(h.legacyReads, 0);
        Assert.assertTrue(AppDatePicker.selectForLocator(h.driver(), h.legacy, "11/02/2026"));
        Assert.assertEquals(h.single, LocalDate.of(2026, 2, 11));
        Assert.assertEquals(h.legacyReads, 0);
    }

    @Test
    public void recognizesBothLegacyPlaceholderSelectorForms() {
        for (By locator :
                List.of(
                        By.cssSelector("form input[placeholder='YYYY-MM-DD']"),
                        By.xpath("//input[@placeholder='YYYY-MM-DD']"))) {
            Harness h = new Harness();
            Assert.assertTrue(AppDatePicker.selectForLocator(h.driver(), locator, "2026-01-11"));
            Assert.assertEquals(h.single, LocalDate.of(2026, 1, 11));
        }
    }

    @Test
    public void ignoresHiddenNewMarkupAndRejectsAmbiguousVisibleFields() {
        Harness hidden = new Harness();
        hidden.visible = false;
        Assert.assertEquals(
                AppDatePicker.readField(hidden.driver(), "date", hidden.legacy), "2026-01-10");
        Harness duplicate = new Harness();
        duplicate.duplicates = true;
        Assert.expectThrows(
                IllegalStateException.class,
                () -> AppDatePicker.readField(duplicate.driver(), "date", duplicate.legacy));
        Assert.assertEquals(duplicate.legacyReads, 0);
    }

    @Test
    public void doesNotHideInvalidNewDateByReadingTheOldInput() {
        Harness h = new Harness();
        h.displayOverride = "not a date";
        Assert.expectThrows(
                java.time.DateTimeException.class,
                () -> AppDatePicker.readField(h.driver(), "date", h.legacy));
        Assert.assertEquals(h.legacyReads, 0);
    }

    @Test
    public void readsEmptyNewFieldWithoutInventingADate() {
        Harness h = new Harness();
        h.displayOverride = "اختر التاريخ";
        Assert.assertEquals(new AppDatePicker(h.driver()).fieldValue("date"), "");
    }

    @Test
    public void changingRangeBoundaryPreservesTheOtherEndpointAcrossMonths() {
        Harness h = new Harness();
        h.ranged = true;
        new AppDatePicker(h.driver()).selectBoundary("من تاريخ", "2026-02-11");
        Assert.assertEquals(h.start, LocalDate.of(2026, 2, 11));
        Assert.assertEquals(h.end, LocalDate.of(2026, 12, 31));
        new AppDatePicker(h.driver()).selectBoundary("الي تاريخ", "2026-03-10");
        Assert.assertEquals(h.start, LocalDate.of(2026, 2, 11));
        Assert.assertEquals(h.end, LocalDate.of(2026, 3, 10));
    }

    @Test
    public void readsPartialRangeAndLeavesAlreadyCorrectEndAlone() {
        Harness h = new Harness();
        h.ranged = true;
        h.start = null;
        AppDatePicker picker = new AppDatePicker(h.driver());
        Assert.assertEquals(picker.boundary("من تاريخ"), "");
        Assert.assertEquals(picker.boundary("الي تاريخ"), "2026-12-31");
        picker.selectBoundary("الي تاريخ", "2026-12-31");
        Assert.assertEquals(h.clicks, 0);
        Assert.expectThrows(
                IllegalStateException.class,
                () -> picker.selectBoundary("الي تاريخ", "2026-11-05"));
        Assert.assertNull(h.start, "Missing start must never be invented by the helper");
        picker.selectRange("2026-01-10", "2026-02-09");
        Assert.assertEquals(h.start, LocalDate.of(2026, 1, 10));
        Assert.assertEquals(h.end, LocalDate.of(2026, 2, 9));
    }

    @Test
    public void exercisesUiNormalizationRatherThanThrowingBeforeTheNegativeCase() {
        Harness h = new Harness();
        h.ranged = true;
        AppDatePicker picker = new AppDatePicker(h.driver());
        picker.selectRangeInClickOrder("2026-02-12", "2026-02-10");
        Assert.assertEquals(
                h.dayClicks, List.of(LocalDate.of(2026, 2, 12), LocalDate.of(2026, 2, 10)));
        Assert.assertEquals(h.start, LocalDate.of(2026, 2, 10));
        Assert.assertEquals(h.end, LocalDate.of(2026, 2, 12));
        int before = h.clicks;
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> picker.selectRange("2026-02-12", "2026-02-10"));
        Assert.assertEquals(h.clicks, before);
    }

    @Test
    public void sameDayRangeStillRequiresBothUiSelections() {
        Harness h = new Harness();
        h.ranged = true;
        new AppDatePicker(h.driver()).selectRange("2026-01-10", "2026-01-10");
        Assert.assertEquals(h.start, h.end);
        Assert.assertEquals(h.dayClicks.size(), 2);
    }

    @Test
    public void ordinaryTextFieldsNeverUseCalendarDetection() {
        Assert.assertFalse(
                AppDatePicker.selectForLocator(
                        null, By.cssSelector("input[name='amount']"), "123"));
        Assert.assertFalse(
                AppDatePicker.selectForLocator(
                        null,
                        By.cssSelector("input[placeholder='YYYY-MM-DD HH:mm']"),
                        "2026-01-10 12:30"));
    }

    @Test
    public void waitsForCompletedRangeWhileTheUiStillDisplaysADraftEndpoint() {
        Harness h = new Harness();
        h.ranged = true;
        h.delayUpdates = true;
        new AppDatePicker(h.driver()).selectRange("2026-01-10", "2026-02-09");
        Assert.assertEquals(h.end, LocalDate.of(2026, 2, 9));
        Assert.assertEquals(h.delayedReads, 0);
    }

    @Test
    public void newFieldValidityIncludesItsVisibleValidationMessage() {
        Harness h = new Harness();
        AppDatePicker picker = new AppDatePicker(h.driver());
        Assert.assertEquals(picker.fieldValidity("date"), Boolean.TRUE);
        h.validationError = true;
        Assert.assertEquals(picker.fieldValidity("date"), Boolean.FALSE);
        h.displayOverride = "اختر التاريخ";
        Assert.assertEquals(picker.fieldValidity("date"), Boolean.FALSE);
        h.modern = false;
        Assert.assertNull(picker.fieldValidity("date"));
    }

    private interface Answer {
        Object call(String method, Object[] args);
    }

    private static WebElement element(Answer answer) {
        return (WebElement)
                Proxy.newProxyInstance(
                        AppDatePickerCompatibilityTest.class.getClassLoader(),
                        new Class<?>[] {WebElement.class},
                        (p, method, args) -> {
                            if (method.getName().equals("isDisplayed")
                                    || method.getName().equals("isEnabled")) return true;
                            return answer.call(method.getName(), args);
                        });
    }

    private static final class Harness {
        final By legacy = By.cssSelector("input[placeholder='YYYY-MM-DD']");
        boolean modern = true, visible = true, duplicates, ranged, open;
        int legacyReads, clicks, delayedReads;
        boolean delayUpdates, validationError;
        String displayOverride;
        LocalDate single = LocalDate.of(2026, 1, 10);
        LocalDate start = LocalDate.of(2026, 1, 1), end = LocalDate.of(2026, 12, 31), pending;
        YearMonth month = YearMonth.of(2026, 1);
        final List<LocalDate> dayClicks = new ArrayList<>();

        WebDriver driver() {
            return (WebDriver)
                    Proxy.newProxyInstance(
                            getClass().getClassLoader(),
                            new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                            (p, method, args) -> {
                                switch (method.getName()) {
                                    case "findElements":
                                        String selector = args[0].toString();
                                        if (!modern || !visible) return List.of();
                                        if (selector.contains("fieldset.app-date-picker-group"))
                                            return duplicates
                                                    ? List.of(group(), group())
                                                    : List.of(group());
                                        if (selector.contains("--range"))
                                            return ranged ? List.of(picker()) : List.of();
                                        throw new AssertionError("Unexpected search: " + selector);
                                    case "findElement":
                                        Assert.assertEquals(args[0], legacy);
                                        legacyReads++;
                                        return element(
                                                (m, a) -> {
                                                    Assert.assertEquals(m, "getDomProperty");
                                                    return "2026-01-10";
                                                });
                                    case "executeScript":
                                        Assert.assertTrue(
                                                args[0].toString().contains("scrollIntoView"),
                                                "Only scrolling is allowed");
                                        return null;
                                    default:
                                        throw new UnsupportedOperationException(method.getName());
                                }
                            });
        }

        WebElement group() {
            return element(
                    (m, a) ->
                            switch (m) {
                                case "getDomAttribute" -> "date";
                                case "findElements" ->
                                        validationError && a[0].toString().contains(".text-danger")
                                                ? List.of(element((n, b) -> "تاريخ غير مسموح"))
                                                : List.of();
                                case "findElement" ->
                                        a[0].toString().contains("__value") ? value() : picker();
                                default -> throw new UnsupportedOperationException(m);
                            });
        }

        WebElement value() {
            return element(
                    (m, a) -> {
                        Assert.assertEquals(m, "getText");
                        if (displayOverride != null) return displayOverride;
                        if (delayedReads > 0) {
                            delayedReads--;
                            return start + " - ...";
                        }
                        return ranged
                                ? Objects.toString(start, "...")
                                        + " - "
                                        + Objects.toString(end, "...")
                                : single.toString();
                    });
        }

        WebElement picker() {
            return element(
                    (m, a) -> {
                        String selector = a[0].toString();
                        if (m.equals("findElement")) {
                            if (selector.contains("__value")) return value();
                            if (selector.contains("__trigger"))
                                return element(
                                        (n, b) -> {
                                            Assert.assertEquals(n, "click");
                                            clicks++;
                                            open = true;
                                            pending = null;
                                            month =
                                                    YearMonth.from(
                                                            ranged
                                                                    ? start != null ? start : end
                                                                    : single);
                                            return null;
                                        });
                            if (selector.contains("__panel")) {
                                Assert.assertTrue(open);
                                return element((n, b) -> null);
                            }
                            if (selector.contains("__month-label"))
                                return element(
                                        (n, b) ->
                                                new String[] {
                                                                    "يناير", "فبراير", "مارس",
                                                                    "أبريل", "مايو", "يونيو",
                                                                    "يوليو", "أغسطس", "سبتمبر",
                                                                    "أكتوبر", "نوفمبر", "ديسمبر"
                                                                }
                                                                [month.getMonthValue() - 1]
                                                        + " "
                                                        + month.getYear());
                        }
                        if (m.equals("findElements")) {
                            if (selector.contains("__nav-btn")) return List.of(nav(-1), nav(1));
                            if (selector.contains("__day")) {
                                List<WebElement> days = new ArrayList<>();
                                for (int day = 1; day <= month.lengthOfMonth(); day++)
                                    days.add(day(month.atDay(day)));
                                return days;
                            }
                        }
                        throw new AssertionError("Unexpected picker call: " + m + " " + selector);
                    });
        }

        WebElement nav(int delta) {
            return element(
                    (m, a) -> {
                        month = month.plusMonths(delta);
                        clicks++;
                        return null;
                    });
        }

        WebElement day(LocalDate chosen) {
            return element(
                    (m, a) -> {
                        if (m.equals("getText")) return Integer.toString(chosen.getDayOfMonth());
                        Assert.assertEquals(m, "click");
                        clicks++;
                        dayClicks.add(chosen);
                        if (!ranged) {
                            single = chosen;
                            open = false;
                        } else if (pending == null) pending = chosen;
                        else {
                            start = pending.isBefore(chosen) ? pending : chosen;
                            end = pending.isAfter(chosen) ? pending : chosen;
                            pending = null;
                            open = false;
                            if (delayUpdates) delayedReads = 2;
                        }
                        return null;
                    });
        }
    }
}

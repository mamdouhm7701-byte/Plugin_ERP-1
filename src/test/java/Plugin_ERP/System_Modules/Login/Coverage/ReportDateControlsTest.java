/* شرح الملف: يتأكد أن تقرير الديون في الشكل القديم يظل يختار تاريخ النهاية فقط، من غير إضافة بداية غير موجودة أو تغيير اختيارات التقرير. لا يفتح البرنامج. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.lang.reflect.Proxy;
import java.time.DateTimeException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class ReportDateControlsTest {
    @DataProvider
    public Object[][] wholeDayBoundaries() {
        return new Object[][] {
            {"من تاريخ", "2026-11-06 00:00", "2026-11-06"},
            {"fromDate", "2026-11-06T00:00:00", "2026-11-06"},
            {"الي تاريخ", "2026-11-04 23:59", "2026-11-04"},
            {"إلى تاريخ", "2026-11-04T23:59:59", "2026-11-04"},
            {"toDate", "2026-11-04", "2026-11-04"}
        };
    }

    @Test(dataProvider = "wholeDayBoundaries")
    public void mapsOnlyWholeDayBoundariesToTheNewCalendar(
            String label, String value, String expected) {
        Assert.assertEquals(ReportDateControls.calendarDate(label, value), expected);
    }

    @Test
    public void neverSilentlyDropsAnIntradayTimeOrAcceptsAnImpossibleDate() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> ReportDateControls.calendarDate("الي تاريخ", "2026-11-04 12:30"));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> ReportDateControls.calendarDate("من تاريخ", "2026-11-04 23:59"));
        Assert.expectThrows(
                DateTimeException.class,
                () -> ReportDateControls.calendarDate("الي تاريخ", "2026-02-30 23:59"));
    }

    @Test
    public void legacyDateTimeTextKeepsItsExactValueAndVerification() {
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "findElements");
                                    return List.of();
                                });
        List<String> typed = new ArrayList<>();
        ScreenPage screen =
                new ScreenPage(driver) {
                    @Override
                    public void type(By locator, String value) {
                        typed.add(value);
                    }

                    @Override
                    public String value(By locator) {
                        return typed.getLast();
                    }
                };
        Map<String, String> choices = new HashMap<>();
        ReportDateControls.text(
                driver,
                screen,
                new WebDriverWait(driver, Duration.ofSeconds(1)),
                choices,
                "الي تاريخ",
                "2026-11-04 23:59");
        Assert.assertEquals(typed, List.of("2026-11-04 23:59"));
        Assert.assertTrue(
                choices.isEmpty(),
                "Legacy date-time values must not be registered as date-only choices");
    }

    @Test
    public void newCalendarTextRouteRecordsTheDateWithoutSearchingForAnOldInput() {
        WebElement displayed =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "getText");
                                    return "2026-01-01 - 2026-12-31";
                                });
        WebElement range =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (p, method, args) ->
                                        switch (method.getName()) {
                                            case "isDisplayed" -> true;
                                            case "findElement" -> displayed;
                                            default -> throw new AssertionError(method.getName());
                                        });
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "findElements");
                                    Assert.assertTrue(
                                            args[0].toString().contains("app-date-picker--range"));
                                    return List.of(range);
                                });
        Map<String, String> choices = new HashMap<>();
        ReportDateControls.text(
                driver,
                new ScreenPage(driver),
                new WebDriverWait(driver, Duration.ofSeconds(1)),
                choices,
                "الي تاريخ",
                "2026-12-31 23:59");
        Assert.assertEquals(choices, Map.of("الي تاريخ", "2026-12-31"));
    }

    @Test
    public void legacyAsOfReportKeepsItsEndOnlySelection() {
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "findElements");
                                    Assert.assertTrue(
                                            args[0].toString().contains("app-date-picker--range"));
                                    return List.of();
                                });
        AtomicInteger calls = new AtomicInteger();
        Map<String, String> choices = new LinkedHashMap<>();
        choices.put("الي تاريخ", "2026-02-09");
        Assert.assertFalse(
                ReportDateControls.asOf(
                        driver, "2026-01-10", "2026-02-09", choices, calls::incrementAndGet));
        Assert.assertEquals(calls.get(), 1);
        Assert.assertEquals(choices, Map.of("الي تاريخ", "2026-02-09"));
    }
}

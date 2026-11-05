/* شرح الملف: يختار تاريخًا من تقويم شاشة HR بالسنة والشهر واليوم الصحيحين، دون خلط يوم من الشهر المجاور أو تعديل بيانات الشاشة مباشرة. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrCalendar {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrCalendar(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    private WebElement calendar() {
        return driver.findElements(By.cssSelector(".b-calendar")).stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("تقويم التاريخ المطلوب غير ظاهر"));
    }

    private YearMonth month() {
        var counts = new HashMap<YearMonth, Integer>();
        for (var day : calendar().findElements(By.cssSelector("[data-date]"))) {
            String raw = day.getDomAttribute("data-date");
            if (raw == null || raw.isBlank()) continue;
            var month = YearMonth.from(LocalDate.parse(raw));
            counts.merge(month, 1, Integer::sum);
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    public void select(String pickerId, String isoDate) {
        String field = pickerId.replaceFirst("-datepicker$", "");
        if (Plugin_ERP.Util.AppDatePicker.hasRange(driver)
                && Plugin_ERP.Util.AppDatePicker.isBoundary(field)) {
            new Plugin_ERP.Util.AppDatePicker(driver).selectBoundary(field, isoDate);
            return;
        }
        if (new Plugin_ERP.Util.AppDatePicker(driver).selectField(field, isoDate)) return;
        LocalDate target = LocalDate.parse(isoDate);
        YearMonth targetMonth = YearMonth.from(target);
        var picker = wait.until(ExpectedConditions.elementToBeClickable(By.id(pickerId)));
        ((JavascriptExecutor) driver)
                .executeScript(
                        "arguments[0].scrollIntoView({block:'center',behavior:'instant'})", picker);
        picker.click();
        wait.until(
                d ->
                        d.findElements(By.cssSelector(".b-calendar")).stream()
                                .anyMatch(WebElement::isDisplayed));
        for (int attempts = 0; attempts < 240; attempts++) {
            YearMonth shown = month();
            if (shown.equals(targetMonth)) break;
            var nav =
                    calendar().findElements(By.cssSelector(".b-calendar-nav button")).stream()
                            .filter(WebElement::isDisplayed)
                            .toList();
            if (nav.size() < 3)
                throw new IllegalStateException("أزرار تنقل التقويم لم تطابق الشكل المتوقع");
            nav.get(nav.size() / 2 + (targetMonth.isBefore(shown) ? -1 : 1)).click();
            wait.ignoring(StaleElementReferenceException.class).until(d -> !month().equals(shown));
        }
        if (!month().equals(targetMonth))
            throw new IllegalStateException("تعذر الوصول لشهر التاريخ المطلوب");
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            for (var button :
                                    calendar()
                                            .findElements(
                                                    By.cssSelector(
                                                            "[data-date='"
                                                                    + isoDate
                                                                    + "']:not([aria-disabled='true']) .btn")))
                                if (button.isDisplayed() && button.isEnabled()) {
                                    ((JavascriptExecutor) d)
                                            .executeScript(
                                                    "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                    button);
                                    button.click();
                                    return true;
                                }
                            return false;
                        });
    }
}

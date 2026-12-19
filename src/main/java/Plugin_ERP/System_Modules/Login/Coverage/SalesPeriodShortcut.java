/* Sales period shortcuts shared by list, reports and POS aggregation. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.AppDatePicker;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class SalesPeriodShortcut {
    private SalesPeriodShortcut() {}

    public static void choose(WebDriver driver, int days) {
        var screen = new ScreenPage(driver);
        String label =
                switch (days) {
                    case 7 -> "آخر 7 أيام";
                    case 30 -> "آخر 30 يوم";
                    default -> throw new IllegalArgumentException();
                };
        By shortcut = screen.button(label);
        if (!screen.visible(shortcut))
            screen.click(By.cssSelector(".app-date-picker--range .app-date-picker__trigger"));
        screen.click(shortcut);
        screen.settled();
        var from = java.time.LocalDate.parse(AppDatePicker.readBoundary(driver, "fromDate"));
        var to = java.time.LocalDate.parse(AppDatePicker.readBoundary(driver, "toDate"));
        if (!to.minusDays(days - 1L).equals(from) && !to.minusDays(days).equals(from))
            throw new AssertionError("Unexpected period: " + from + " / " + to);
    }
}

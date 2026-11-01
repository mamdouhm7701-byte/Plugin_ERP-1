/* شرح الملف: يختار التقرير وفلاتره من الشاشة، ويفتح نسخته المعروضة لقراءة بياناتها، ثم يغلق نافذة التقرير ويرجع لنفس الشاشة. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Bots.WaitActions;
import Plugin_ERP.Util.PrintedInvoiceAssertions;
import Plugin_ERP.Util.VueComponentAccess;

import io.qameta.allure.Step;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;

public final class ReportCataloguePage implements AutoCloseable {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final WebDriverWait ready;
    private String main;
    private final Set<String> opened = new HashSet<>();

    public ReportCataloguePage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    @Step("فتح تقرير {reportLabel} من شاشة {catalogueTitle}")
    public void open(String route, String catalogueTitle, String reportLabel, String reportKey) {
        screen.open(route, catalogueTitle);
        screen.click(
                By.xpath(
                        "//li[contains(@class,'nav-item-report')][normalize-space(.)="
                                + ScreenPage.literal(reportLabel)
                                + "]"));
        ready.withMessage("لم يظهر نموذج التقرير المختار: " + reportLabel)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "const"
                                                    + " vm=erpVue.root().$router.currentRoute.matched.at(-1).instances.default;return"
                                                    + " vm.selectedReport===arguments[0]",
                                                reportKey)));
    }

    @Step("اختيار {label} في التقرير: {value}")
    public void choose(String label, String value) {
        screen.choose(label, value);
    }

    @Step("تحديد كود المستند المطلوب في التقرير: {code}")
    public void code(String code) {
        screen.field("code", code);
    }

    @Step("عرض التقرير باستخدام زر {button}")
    public void show(String button) {
        if (main != null) throw new IllegalStateException("أغلق التقرير الحالي قبل فتح تقرير آخر");
        main = driver.getWindowHandle();
        Set<String> before = new HashSet<>(driver.getWindowHandles());
        screen.click(button);
        String window =
                ready.withMessage("لم تفتح نافذة التقرير بعد الضغط على " + button)
                        .until(
                                d -> {
                                    var created = new HashSet<>(d.getWindowHandles());
                                    created.removeAll(before);
                                    opened.addAll(created);
                                    if (created.size() > 1)
                                        throw new IllegalStateException(
                                                "فتح التقرير أكثر من نافذة؛ لا يمكن اختيار واحدة"
                                                    + " عشوائيًا");
                                    return created.isEmpty() ? null : created.iterator().next();
                                });
        driver.switchTo().window(window);
        new WaitActions(driver).waitForReportReady(60);
    }

    @Step("قراءة صفوف التقرير وأعمدته وأرقامه الظاهرة للمراجعة")
    public List<PrintedInvoiceAssertions.Cell> cells() {
        if (main == null || !opened.contains(driver.getWindowHandle()))
            throw new IllegalStateException("افتح نافذة التقرير قبل قراءة بياناته");
        var result = PrintedInvoiceAssertions.readCells(driver);
        if (result.isEmpty())
            throw new AssertionError("التقرير لم يعرض خلايا بيانات قابلة للمراجعة");
        return result;
    }

    @Override
    public void close() {
        for (var window : opened) {
            if (driver.getWindowHandles().contains(window)) {
                driver.switchTo().window(window);
                driver.close();
            }
        }
        opened.clear();
        if (main != null && driver.getWindowHandles().contains(main))
            driver.switchTo().window(main);
        main = null;
    }
}

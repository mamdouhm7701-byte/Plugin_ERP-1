/* شرح الملف: يطبق فلتر الإدارة أو القسم في إحصائيات الموظفين ويقرأ أرقام البطاقات الظاهرة بجوار أسمائها، ليمكن مقارنتها بموظفي التجربة المعروفين. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrDashboardPage {
    private final WebDriver driver;

    public HrDashboardPage(WebDriver driver) {
        this.driver = driver;
    }

    public void open() {
        new HrWorkspace(driver).open("employees-dashboard");
    }

    public void choose(String key, String value) {
        changeFilter(() -> new HrFormFields(driver).choose(key, value));
    }

    public void date(String key, String date) {
        changeFilter(() -> new HrCalendar(driver).select(key + "-datepicker", date));
    }

    public void allBranches(boolean selected) {
        changeFilter(
                () ->
                        Plugin_ERP.Util.NativeCheckbox.set(
                                driver,
                                driver.findElement(By.cssSelector("input[name='check-button']")),
                                selected));
    }

    private void changeFilter(Runnable action) {
        Plugin_ERP.Util.VueComponentAccess.execute(
                driver,
                """
            const store=erpVue.root().$store;
            if(!store.__hrDashboardReadInstalled){
                store.__hrDashboardReadInstalled=true;const original=store.dispatch.bind(store);
                store.dispatch=function(action,payload,...rest){
                    const scoped=action==='app/get'&&String(payload?.url||'').toLowerCase().startsWith('employees/dashboard/');
                    const capture=window.__hrDashboardRead;
                    if(scoped&&capture){capture.started++;capture.pending++;}
                    return Promise.resolve(original(action,payload,...rest)).then(result=>{if(scoped&&capture)capture.pending--;return result;},error=>{if(scoped&&capture){capture.pending--;capture.failed++;}throw error;});
                };
            }
            window.__hrDashboardRead={started:0,pending:0,failed:0};
            """);
        action.run();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("الإحصائيات لم تكمل تحميل بيانات الفلتر المختار")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        Plugin_ERP.Util.VueComponentAccess.execute(
                                                d,
                                                "return window.__hrDashboardRead.started>=4&&window.__hrDashboardRead.pending===0")));
        Object failures =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver, "return window.__hrDashboardRead.failed");
        if (failures instanceof Number count && count.intValue() > 0)
            throw new AssertionError("تعذر تحميل إحدى بطاقات الإحصائيات بعد تغيير الفلتر");
    }

    public String amount(String key) {
        String label = new HrTablePage(driver).label(key);
        return new WebDriverWait(driver, Duration.ofSeconds(20))
                .ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            var labels =
                                    d.findElements(
                                            By.xpath(
                                                    "//*[self::label or self::h3][normalize-space(.)="
                                                            + Plugin_ERP.System_Modules.Login
                                                                    .Coverage.ScreenPage.literal(
                                                                    label)
                                                            + "]"));
                            for (var heading : labels) {
                                if (!heading.isDisplayed()) continue;
                                var box = heading.findElement(By.xpath("parent::*"));
                                var values = box.findElements(By.cssSelector(".box-value"));
                                if (values.isEmpty())
                                    values = box.findElements(By.xpath("./label"));
                                for (var value : values)
                                    if (value.isDisplayed()
                                            && !value.getText().trim().equals(label))
                                        return value.getText().trim();
                            }
                            return null;
                        });
    }

    public void awaitAmount(String key, String expected) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("بطاقة " + new HrTablePage(driver).label(key) + " لم تعرض " + expected)
                .until(
                        d ->
                                new java.math.BigDecimal(amount(key).replace(",", ""))
                                                .compareTo(new java.math.BigDecimal(expected))
                                        == 0);
    }
}

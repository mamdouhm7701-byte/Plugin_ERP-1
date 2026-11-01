/* شرح الملف: يفتح تفاصيل راتب موظف وشهر وسنة محددين، ويقرأ الأساسي والصافي والإجمالي والبنود الظاهرة فيه. شاشة التفاصيل للمراجعة ولا يعاملها الاختبار كتعديل راتب. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrPayrollDetailsPage {
    private final WebDriver driver;

    public HrPayrollDetailsPage(WebDriver driver) {
        this.driver = driver;
    }

    public void open(Object employeeId, int year, int month) {
        new HrWorkspace(driver)
                .open(
                        "salary/edit/" + employeeId,
                        Map.of("year", Integer.toString(year), "month", Integer.toString(month)));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("تفاصيل راتب الموظف والشهر لم تكتمل")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                   const v=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                   return v?.selectedItem?.basicSalary!=null&&Number(v?.year)===Number(arguments[0])&&Number(v?.month)===Number(arguments[1]);
                   """,
                                                year,
                                                month)));
    }

    public String amount(String key) {
        return new HrFormFields(driver).value(key);
    }
}

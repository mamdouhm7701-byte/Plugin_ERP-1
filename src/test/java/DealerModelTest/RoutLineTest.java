/* شرح الملف: اختبارات خط السير: إضافة خط سير وربط المندوب بالأحداث اليومية.
 */
package DealerModelTest;

import io.qameta.allure.*;

import org.testng.annotations.Test;

public class RoutLineTest extends RouteVisitScenario {
    @Test
    @Owner("MAMDOUH")
    @Severity(SeverityLevel.CRITICAL)
    @Epic("ERP Web")
    @Feature("خطوط سير المندوبين")
    @Story("إضافة خط سير وربط المندوب بالأحداث اليومية")
    @Description("ينشئ مندوبًا وعميلًا وحالة مملوكة، ويضيف زياراتهم فقط ثم ينظف السجلات.")
    public void AddRoutLine() {
        createRoute("CALENDAR", "5", "10");
    }
}

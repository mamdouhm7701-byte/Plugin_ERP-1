/* شرح الملف: تجهيز عميل ومندوب وحالة ومنطقة للتجربة، ثم إنشاء خط سير بالعدد والأيام المطلوبة مع تسجيل ملكيته قبل الحفظ. يستخدم نفس خطوات خط السير القديمة ويحذف الزيارات قبل بياناتها المرتبطة. */
package DealerModelTest;

import static DealerModelTest.DealerTestData.fields;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.*;

import io.qameta.allure.Allure;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

import java.time.*;

abstract class RouteVisitScenario extends DealerScenarioTest {
    protected record RoutePlan(
            String title,
            DealerTestData.Record agent,
            DealerTestData.Record customer,
            DealerTestData.Record status,
            DealerTestData.Record area,
            LocalDate start) {}

    protected RoutePlan createRoute(String role, String count, String days) {
        var agent = data().agent("Sales");
        var status =
                data().fixture(
                                "route-status" + (role.equals("CALENDAR") ? "" : "-" + role),
                                "AgentItinerariesStatus",
                                fields("documentKind", null, "isRouteLocation", false));
        var area =
                role.equals("CALENDAR")
                        ? data().area()
                        : data().fixture("route-area-" + role, "Areas", fields());
        var customer =
                data().fixture(
                                "route-customer" + (role.equals("CALENDAR") ? "" : "-" + role),
                                "Customers",
                                fields(
                                        "agentId",
                                        agent.id(),
                                        "areaId",
                                        area.id(),
                                        "accountId",
                                        data().account().id(),
                                        "isActive",
                                        true,
                                        "dealersClassificationId",
                                        data().classification("Customers").id()));
        var page = new RoutLineForDealer(driver);
        String title = ownedName(page, Pages.DEALERROUTELINE, role);
        page.NavigationHelper(Pages.DEALERROUTELINE);
        page.AddRoutLine();
        page.PrepareOwnedRoute(agent.name(), customer.name(), status.name(), area.name());
        page.AddArabicRoutLine(title);
        page.AddVisitCount(count);
        page.AddDayCount(days);
        page.AssertOnlyOwnedCustomerSelected(customer.id());
        page.AddNotesForRoutLine(title);
        var start = LocalDate.parse(new RouteVisitListPage(driver).enteredStartDate());
        Assert.assertTrue(page.OwnedEventTitles(title).isEmpty());
        page.ClickToSaveButton();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> !page.OwnedEventTitles(title).isEmpty());
        Assert.assertFalse(
                page.OwnedEventTitles(title).isEmpty(),
                "Owned route visits must be visible in the calendar");
        Allure.addAttachment(
                "Owned route calendar events", String.join("\n", page.OwnedEventTitles(title)));
        return new RoutePlan(title, agent, customer, status, area, start);
    }
}

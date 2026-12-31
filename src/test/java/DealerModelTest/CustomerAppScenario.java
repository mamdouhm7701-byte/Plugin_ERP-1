/* شرح الملف: البلاغ 8503 — خطوات مشتركة لحالات ربط العميل بتطبيق العملاء: فتح التبويب،
 * تفعيل الحساب، دخول التطبيق، وتتبع أمر البيع.
 */
package DealerModelTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.CustomerAppLinkTab;
import Plugin_ERP.System_Modules.Login.DealerModel.Customers;
import io.qameta.allure.*;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

abstract class CustomerAppScenario extends DealerScenarioTest {
    static final String NEW_PASSWORD = "Qa@Customer2026";

    DealerTestData.Record customer;
    CustomerAppLinkTab tab;

    record Account(String code, String userName, String temporaryPassword) {}

    void deleteCurrentCustomer() {
        Customers customers = openCustomers();
        customers.requestDealerDeleteByName(customer.name());
        try {
            customers.confirmDealerDeleteByName(customer.name());
        } catch (TimeoutException kept) {
            Assert.fail(
                    "العميل لم يُحذف: "
                            + driver.findElement(By.cssSelector("body"))
                                    .getText()
                                    .lines()
                                    .filter(line -> line.contains("حذف"))
                                    .toList(),
                    kept);
        }
        // قراءة عميل محذوف بمعرفه ترد بخطأ 500، فالتحقق من قائمة محملة من جديد.
        Assert.assertEquals(
                openCustomers().getExactDealerNameMatchCount(customer.name()),
                0,
                "العميل ما زال في القائمة");
    }

    /** رقم الأمر في التطبيق رقمي، ومعرف الموظف هو مفتاح سطره في قائمة المبيعات. */
    DealerTestData.Record adoptAppOrder(String notes) {
        openRoute("invoice-list");
        By row =
                By.xpath(
                        "//tr[contains(@class,'plugin-trade-order-row')][td[contains(.,'"
                                + customer.name()
                                + "')]]");
        String id =
                new WebDriverWait(driver, Duration.ofSeconds(20))
                        .until(
                                d -> {
                                    var rows = d.findElements(row);
                                    return rows.size() == 1
                                            ? rows.getFirst().getDomAttribute("data-pk")
                                            : null;
                                });
        var saved = data().adopt("ItemTransactions-SalesOrder", id, notes);
        Assert.assertTrue(String.valueOf(data().read(saved).get("notes")).startsWith(notes), notes);
        return saved;
    }

    static JSONObject orderOf(JSONObject item, String notes) {
        return new JSONObject()
                .put("notes", notes)
                .put(
                        "lines",
                        new JSONArray()
                                .put(
                                        new JSONObject()
                                                .put("itemId", item.getInt("id"))
                                                .put("unitId", item.getInt("mainUnitId"))
                                                .put("quantity", 1)));
    }

    static JSONObject onlyItem(CustomerAppApi app, String token) {
        CustomerAppApi.Reply items = app.items(token);
        Assert.assertEquals(items.status(), 200, items.body());
        JSONArray rows = items.json().getJSONArray("pageData");
        Assert.assertEquals(rows.length(), 1, items.body());
        return rows.getJSONObject(0);
    }

    static double onlyPrice(CustomerAppApi app, String token) {
        return onlyItem(app, token).getDouble("salesPrice");
    }

    Customers openCustomers() {
        openRoute("");
        Customers customers = new Customers(driver);
        customers.NavigationHelper(Pages.CUSTOMERS);
        return customers;
    }

    static void assertSessionWorks(CustomerAppApi app, String token) {
        CustomerAppApi.Reply before = app.items(token);
        Assert.assertEquals(before.status(), 200, "الجلسة تعمل قبل إلغائها: " + before.body());
    }

    Account enabledAccount() {
        openCustomerTab();
        return enableCurrentCustomer();
    }

    Account enableCurrentCustomer() {
        String userName = uniqueUserName();
        saveSettings(userName, true);
        String password = tab.generatePassword();
        Assert.assertEquals(password.length(), 8, "طول الكلمة المؤقتة");
        return new Account(tab.companyCode(), userName, password);
    }

    JSONObject firstLogin(CustomerAppApi app, Account account) {
        CustomerAppApi.Reply login =
                app.login(account.code(), account.userName(), account.temporaryPassword());
        Assert.assertEquals(login.status(), 200, login.body());
        String token = login.json().getString("token");
        CustomerAppApi.Reply changed =
                app.changePassword(token, account.temporaryPassword(), NEW_PASSWORD);
        Assert.assertEquals(changed.status(), 200, changed.body());
        // تغيير الكلمة ينهي الجلسة، فيلزم دخول جديد.
        CustomerAppApi.Reply fresh = app.login(account.code(), account.userName(), NEW_PASSWORD);
        Assert.assertEquals(fresh.status(), 200, fresh.body());
        return fresh.json();
    }

    void openCustomerTab() {
        customer = data().appCustomer();
        reopenCustomerTab();
    }

    void reopenCustomerTab() {
        Customers customers = openCustomers();
        customers.openDealerForEditByName(customer.name());
        tab = new CustomerAppLinkTab(driver);
        tab.open();
    }

    void openRoute(String route) {
        driver.get(driver.getCurrentUrl().replaceAll("#.*$", "") + "#/" + route);
        driver.navigate().refresh();
    }

    void saveSettings(String userName, boolean allowed) {
        tab.allowLogin(allowed);
        tab.userName(userName);
        tab.save();
        tab.dismissPopups();
    }

    static void assertRejected(CustomerAppApi.Reply reply, String code, String arabic) {
        Assert.assertEquals(reply.status(), 400, reply.body());
        Assert.assertTrue(
                List.of(code, arabic).stream().anyMatch(reply.body()::contains), reply.body());
    }

    static String uniqueUserName() {
        return "qa." + UUID.randomUUID().toString().substring(0, 10);
    }
}

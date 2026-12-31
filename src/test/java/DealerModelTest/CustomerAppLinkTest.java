/* شرح الملف: البلاغ 8503 — ربط العميل بتطبيق العملاء: تبويب كرت العميل، دخول العميل من التطبيق،
 * تغيير الكلمة المؤقتة، طلب أمر البيع، وإيقاف الدخول. حالات CAL في docs/testing.
 */
package DealerModelTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.CustomerAppLinkTab;
import Plugin_ERP.System_Modules.Login.DealerModel.Customers;
import io.qameta.allure.*;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

@Epic("Web Cloud")
@Feature("ربط العميل بتطبيق العملاء")
@Owner("MAMDOUH")
public class CustomerAppLinkTest extends DealerScenarioTest {
    private static final String NEW_PASSWORD = "Qa@Customer2026";

    private DealerTestData.Record customer;
    private CustomerAppLinkTab tab;

    private record Account(String code, String userName, String temporaryPassword) {}

    @Test(priority = 1)
    @Severity(SeverityLevel.NORMAL)
    @Story("CAL-01 التبويب وقيمه الافتراضية")
    public void CAL_01_tabDefaultsForNewCustomerAccount() {
        Customers customers = new Customers(driver);
        customers.NavigationHelper(Pages.CUSTOMERS);
        customers.ClickNewButtonForDealer();
        Assert.assertFalse(
                new CustomerAppLinkTab(driver).isTabPresent(), "التبويب يظهر فقط بعد حفظ العميل");

        openCustomerTab();
        Assert.assertFalse(tab.isLoginAllowed(), "الدخول غير مفعل افتراضيًا");
        Assert.assertTrue(
                tab.companyCode().matches("\\d{6}"), "كود الشركة 6 أرقام: " + tab.companyCode());
        Assert.assertTrue(tab.isCompanyCodeReadOnly(), "كود الشركة للقراءة فقط");
        Assert.assertEquals(tab.userName(), "");
        Assert.assertEquals(tab.temporaryPassword(), "");
        Assert.assertEquals(tab.statusValue("عدد الطلبات من التطبيق"), "0");
        Assert.assertEquals(tab.statusValue("آخر دخول"), "—");
        Assert.assertEquals(tab.statusValue("الجهاز"), "—");
    }

    @Test(priority = 2)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-02 حفظ السماح بالدخول واسم المستخدم")
    public void CAL_02_savedSettingsSurviveReload() {
        openCustomerTab();
        String userName = uniqueUserName();
        saveSettings(userName, true);

        reopenCustomerTab();
        Assert.assertEquals(tab.userName(), userName);
        Assert.assertTrue(tab.isLoginAllowed());
    }

    @Test(priority = 3)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-03 اسم المستخدم لا يتكرر داخل الشركة")
    public void CAL_03_duplicateUserNameIsRejected() {
        openCustomerTab();
        String userName = uniqueUserName();
        saveSettings(userName, true);

        data().beginScenario();
        openCustomerTab();
        tab.allowLogin(true);
        tab.userName(userName);
        tab.save();
        tab.expectMessage("اسم مستخدم تطبيق العملاء مستخدم من قبل");
        reopenCustomerTab();
        Assert.assertEquals(tab.userName(), "", "لم يُحفظ الاسم المكرر");
    }

    @Test(priority = 4)
    @Severity(SeverityLevel.NORMAL)
    @Story("CAL-04 لا تتولد كلمة مرور دون اسم مستخدم")
    public void CAL_04_passwordRequiresUserName() {
        openCustomerTab();
        tab.clickGenerate();
        tab.expectMessage("اسم مستخدم تطبيق العملاء مطلوب");
        Assert.assertEquals(tab.temporaryPassword(), "");
    }

    @Test(priority = 5)
    @Severity(SeverityLevel.BLOCKER)
    @Story("CAL-05 الكلمة المؤقتة تُلزم العميل بتغييرها قبل رؤية الأصناف")
    public void CAL_05_temporaryPasswordOnlyOpensPasswordChange() {
        Account account = enabledAccount();
        tab.waitForStatus("كلمة المرور", "يلزم تغييرها عند أول دخول");

        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        CustomerAppApi.Reply login =
                app.login(account.code(), account.userName(), account.temporaryPassword());
        Assert.assertEquals(login.status(), 200, login.body());
        Assert.assertTrue(login.json().getBoolean("mustChangePassword"));
        Assert.assertEquals(
                login.json().getString("arabicName"), customer.name(), "العميل صاحب الحساب");
        String token = login.json().getString("token");

        assertRejected(app.items(token), "CustomerAppMustChangePassword", "يجب تغيير كلمة المرور");

        CustomerAppApi.Reply weak =
                app.changePassword(token, account.temporaryPassword(), "12345678");
        assertRejected(weak, "CustomerAppNewPasswordComplexity", "لا تقل عن 8");
        CustomerAppApi.Reply changed =
                app.changePassword(token, account.temporaryPassword(), NEW_PASSWORD);
        Assert.assertEquals(changed.status(), 200, changed.body());

        Assert.assertEquals(app.items(token).status(), 200, "التوكن الحالي يبقى صالحًا");
        assertRejected(
                app.login(account.code(), account.userName(), account.temporaryPassword()),
                "CustomerAppInvalidLogin",
                "بيانات الدخول غير صحيحة");
    }

    @Test(priority = 6)
    @Severity(SeverityLevel.BLOCKER)
    @Story("CAL-06 العميل يطلب بسعر قائمته ويظهر الطلب للشركة")
    public void CAL_06_customerOrderReachesTheCompany() {
        Account account = enabledAccount();
        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        JSONObject login = firstLogin(app, account);
        String token = login.getString("token");

        CustomerAppApi.Reply items = app.items(token);
        Assert.assertEquals(items.status(), 200, items.body());
        JSONArray rows = items.json().getJSONArray("pageData");
        Assert.assertEquals(
                rows.length(),
                1,
                "أصناف قائمة أسعار العميل فقط؛ قائمة "
                        + login.opt("priceListId")
                        + "، مخزن "
                        + login.opt("storeId")
                        + ": "
                        + items.body());
        JSONObject item = rows.getJSONObject(0);
        Assert.assertEquals(item.getDouble("salesPrice"), 125d, "السعر من قائمة العميل");

        String notes = "QA-APPORDER-" + UUID.randomUUID().toString().substring(0, 8);
        String delivery = LocalDate.now().plusDays(2).toString();
        CustomerAppApi.Reply order =
                app.createOrder(
                        token,
                        login.getInt("fiscalYear"),
                        new JSONObject()
                                .put("notes", notes)
                                .put("requestedDeliveryDate", delivery)
                                .put(
                                        "lines",
                                        new JSONArray()
                                                .put(
                                                        new JSONObject()
                                                                .put("itemId", item.getInt("id"))
                                                                .put(
                                                                        "unitId",
                                                                        item.getInt("mainUnitId"))
                                                                .put("quantity", 2))));
        Assert.assertEquals(order.status(), 200, order.body());
        data().adopt("ItemTransactions-SalesOrder", order.json().get("id"), notes);
        Assert.assertEquals(order.json().getDouble("total"), 250d, order.body());

        CustomerAppApi.Reply mine = app.orders(token);
        Assert.assertEquals(mine.status(), 200, mine.body());
        JSONArray orders = mine.json().getJSONArray("pageData");
        Assert.assertEquals(orders.length(), 1, mine.body());
        Assert.assertTrue(orders.getJSONObject(0).getString("notes").contains(notes), mine.body());
        Assert.assertTrue(
                orders.getJSONObject(0).optString("requestedDeliveryDate").startsWith(delivery),
                mine.body());

        reopenCustomerTab();
        Assert.assertEquals(tab.statusValue("عدد الطلبات من التطبيق"), "1");
        Assert.assertEquals(tab.statusValue("الجهاز"), "QA-Automation-Device");
        Assert.assertNotEquals(tab.statusValue("آخر دخول"), "—");

        openRoute("invoice-list");
        String code = String.valueOf(order.json().get("code"));
        By highlighted =
                By.xpath(
                        "//tr[contains(@class,'plugin-trade-order-row')][td[contains(.,'"
                                + customer.name()
                                + "')]]");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d -> d.findElements(highlighted).size() == 1);
        Assert.assertTrue(
                driver.findElement(highlighted).getText().contains(code),
                "سطر أمر التطبيق يحمل رقم الأمر " + code);
    }

    @Test(priority = 7)
    @Severity(SeverityLevel.BLOCKER)
    @Story("CAL-07 إيقاف الدخول يخرج العميل من كل الأجهزة")
    public void CAL_07_disableRevokesSessionsAndLogin() {
        Account account = enabledAccount();
        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        String token = firstLogin(app, account).getString("token");

        assertSessionWorks(app, token);

        reopenCustomerTab();
        tab.disableEverywhere();

        Assert.assertEquals(app.items(token).status(), 401, "الجلسة القديمة ملغاة");
        assertRejected(
                app.login(account.code(), account.userName(), NEW_PASSWORD),
                "CustomerAppInvalidLogin",
                "بيانات الدخول غير صحيحة");
        reopenCustomerTab();
        Assert.assertFalse(tab.isLoginAllowed());
    }

    @Test(priority = 8)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-08 إعادة تعيين كلمة المرور تلغي الكلمة والجلسة السابقتين")
    public void CAL_08_resetReplacesPasswordAndSession() {
        Account account = enabledAccount();
        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        String oldToken = firstLogin(app, account).getString("token");

        assertSessionWorks(app, oldToken);

        reopenCustomerTab();
        String replacement = tab.resetPassword();

        Assert.assertEquals(app.items(oldToken).status(), 401, "الجلسة القديمة ملغاة");
        assertRejected(
                app.login(account.code(), account.userName(), NEW_PASSWORD),
                "CustomerAppInvalidLogin",
                "بيانات الدخول غير صحيحة");
        CustomerAppApi.Reply again = app.login(account.code(), account.userName(), replacement);
        Assert.assertEquals(again.status(), 200, again.body());
        Assert.assertTrue(again.json().getBoolean("mustChangePassword"));
    }

    private static void assertSessionWorks(CustomerAppApi app, String token) {
        CustomerAppApi.Reply before = app.items(token);
        Assert.assertEquals(before.status(), 200, "الجلسة تعمل قبل إلغائها: " + before.body());
    }

    private Account enabledAccount() {
        openCustomerTab();
        String userName = uniqueUserName();
        saveSettings(userName, true);
        String password = tab.generatePassword();
        Assert.assertEquals(password.length(), 8, "طول الكلمة المؤقتة");
        return new Account(tab.companyCode(), userName, password);
    }

    private JSONObject firstLogin(CustomerAppApi app, Account account) {
        CustomerAppApi.Reply login =
                app.login(account.code(), account.userName(), account.temporaryPassword());
        Assert.assertEquals(login.status(), 200, login.body());
        String token = login.json().getString("token");
        CustomerAppApi.Reply changed =
                app.changePassword(token, account.temporaryPassword(), NEW_PASSWORD);
        Assert.assertEquals(changed.status(), 200, changed.body());
        // دخول جديد بعد التغيير: بقاء التوكن الأول صالحًا تغطيه CAL-05 وحدها.
        CustomerAppApi.Reply fresh = app.login(account.code(), account.userName(), NEW_PASSWORD);
        Assert.assertEquals(fresh.status(), 200, fresh.body());
        return fresh.json();
    }

    private void openCustomerTab() {
        customer = data().appCustomer();
        reopenCustomerTab();
    }

    private void reopenCustomerTab() {
        openRoute("");
        Customers customers = new Customers(driver);
        customers.NavigationHelper(Pages.CUSTOMERS);
        customers.openDealerForEditByName(customer.name());
        tab = new CustomerAppLinkTab(driver);
        tab.open();
    }

    private void openRoute(String route) {
        driver.get(driver.getCurrentUrl().replaceAll("#.*$", "") + "#/" + route);
        driver.navigate().refresh();
    }

    private void saveSettings(String userName, boolean allowed) {
        tab.allowLogin(allowed);
        tab.userName(userName);
        tab.save();
        tab.dismissPopups();
    }

    private static void assertRejected(CustomerAppApi.Reply reply, String code, String arabic) {
        Assert.assertEquals(reply.status(), 400, reply.body());
        Assert.assertTrue(
                List.of(code, arabic).stream().anyMatch(reply.body()::contains), reply.body());
    }

    private static String uniqueUserName() {
        return "qa." + UUID.randomUUID().toString().substring(0, 10);
    }
}

/* شرح الملف: البلاغ 8503 — ربط العميل بتطبيق العملاء: تبويب كرت العميل، دخول العميل من التطبيق،
 * تغيير الكلمة المؤقتة، طلب أمر البيع، وإيقاف الدخول. حالات CAL في docs/testing.
 */
package DealerModelTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.CustomerAppLinkTab;
import Plugin_ERP.System_Modules.Login.DealerModel.Customers;
import io.qameta.allure.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
public class CustomerAppLinkTest extends CustomerAppScenario {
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
    @Story("CAL-05 الكلمة المؤقتة تُلزم العميل بتغييرها ثم الدخول من جديد")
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

        Assert.assertEquals(app.items(token).status(), 401, "تغيير الكلمة ينهي الجلسة الحالية");
        CustomerAppApi.Reply again = app.login(account.code(), account.userName(), NEW_PASSWORD);
        Assert.assertEquals(again.status(), 200, again.body());
        Assert.assertFalse(again.json().getBoolean("mustChangePassword"));
        assertSessionWorks(app, again.json().getString("token"));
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
        adoptAppOrder(notes);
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

    @Test(priority = 9)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-09 حذف عميل بلا حركات بعد حفظ بيانات التطبيق")
    public void CAL_09_customerWithAppSettingsCanBeDeleted() {
        openCustomerTab();
        saveSettings(uniqueUserName(), true);
        deleteCurrentCustomer();

        data().beginScenario();
        Account account = enabledAccount();
        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        firstLogin(app, account);
        deleteCurrentCustomer();
        assertRejected(
                app.login(account.code(), account.userName(), NEW_PASSWORD),
                "CustomerAppInvalidLogin",
                "بيانات الدخول غير صحيحة");
    }

    @Test(priority = 10)
    @Severity(SeverityLevel.NORMAL)
    @Story("CAL-10 إرسال بيانات الدخول عبر واتساب")
    public void CAL_10_whatsAppMessageCarriesTheSignInDetails() {
        Account account = enabledAccount();
        String link = URLDecoder.decode(tab.sendByWhatsApp(), StandardCharsets.UTF_8);
        String phone = String.valueOf(data().read(customer).get("phone"));

        Assert.assertTrue(link.startsWith("https://wa.me/" + phone + "?text="), link);
        for (String expected :
                List.of(account.code(), account.userName(), account.temporaryPassword()))
            Assert.assertTrue(link.contains(expected), "الرسالة تحمل " + expected + ": " + link);
    }

    @Test(priority = 11)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-11 قائمة أسعار العميل ثم قائمة المندوب")
    public void CAL_11_customerPriceListComesBeforeTheAgentList() {
        var agentList = data().appPriceList("price-list-agent", 135);
        var agent = data().appAgent("agent-priced", data().store(), agentList);
        CustomerAppApi app;

        customer =
                data().appCustomer(
                                "customer-own-list",
                                data().appPriceList("price-list-own", 125),
                                agent);
        var replacement = data().appPriceList("price-list-new", 145);
        reopenCustomerTab();
        app = CustomerAppApi.usedBy(driver);
        Account own = enableCurrentCustomer();
        String ownToken = firstLogin(app, own).getString("token");
        Assert.assertEquals(onlyPrice(app, ownToken), 125d, "قائمة العميل أولًا");

        customer = data().appCustomer("customer-agent-list", null, agent);
        reopenCustomerTab();
        Account inherited = enableCurrentCustomer();
        Assert.assertEquals(
                onlyPrice(app, firstLogin(app, inherited).getString("token")),
                135d,
                "قائمة المندوب عند عدم وجود قائمة للعميل");

        customer = data().appCustomer("customer-own-list", null, agent);
        Customers customers = openCustomers();
        customers.openDealerForEditByName(customer.name());
        customers.SelectFromDropDawn(replacement.name(), "قائمة الأسعار");
        customers.ClickSaveButton();
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d -> replacement.id().equals(data().read(customer).get("priceListId")));
        CustomerAppApi.Reply again = app.login(own.code(), own.userName(), NEW_PASSWORD);
        Assert.assertEquals(again.status(), 200, again.body());
        Assert.assertEquals(
                onlyPrice(app, again.json().getString("token")),
                145d,
                "تغيير قائمة العميل يظهر في التطبيق دون إعادة حفظ تبويب الربط");
    }

    @Test(priority = 12)
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-12 مخزن المندوب وإلا المخزن الافتراضي للفرع")
    public void CAL_12_orderGoesToTheAgentStore() {
        Account account = enabledAccount();
        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        JSONObject login = firstLogin(app, account);
        String token = login.getString("token");
        JSONObject item = onlyItem(app, token);

        String notes = "QA-APPORDER-" + UUID.randomUUID().toString().substring(0, 8);
        CustomerAppApi.Reply order =
                app.createOrder(token, login.getInt("fiscalYear"), orderOf(item, notes));
        Assert.assertEquals(order.status(), 200, order.body());
        Assert.assertEquals(
                data().read(adoptAppOrder(notes)).get("storeId"),
                data().store().id(),
                "مخزن المندوب");

        // مندوب بلا مخزن: التطبيق يختار المخزن الافتراضي لفرع العميل (يظهر في كشف الحساب).
        String branchStoreId =
                String.valueOf(
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                "return erpVue.root().$store.getters['app/currentBranch']"
                                        + ".defaultStoreId"));
        var branchStore =
                data().read(new DealerTestData.Record("Stores", branchStoreId, "", Map.of()));
        customer =
                data().appCustomer(
                                "customer-no-store",
                                null,
                                data().appAgent("agent-no-store", null, null));
        reopenCustomerTab();
        JSONObject second = firstLogin(app, enableCurrentCustomer());
        CustomerAppApi.Reply statement =
                app.accountStatement(
                        second.getString("token"),
                        LocalDate.now().toString(),
                        LocalDate.now().toString(),
                        second.getInt("fiscalYear"));
        Assert.assertEquals(statement.status(), 200, statement.body());
        Assert.assertEquals(
                statement.json().getJSONObject("customer").getString("storeArabicName"),
                branchStore.get("arabicName"),
                "المخزن الافتراضي للفرع");
    }
}

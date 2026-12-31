/* شرح الملف: تجهيز الخطوات المشتركة للحالات ثم تنظيف بياناتها، ضمن المطعم ونقاط البيع.
 */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.ITestResult;
import org.testng.annotations.*;

public abstract class SpecialSalesScenario extends BaseTest {
    protected SpecialSalesPage page;
    protected SpecialSalesTestData data;
    protected SpecialSalesTestData.Record item, customer, defaults;
    private String mainWindow;

    protected abstract SpecialSalesPage createPage();

    protected boolean requiresRestaurantProfile() {
        return false;
    }

    @BeforeClass(alwaysRun = true)
    public void fixtures() {
        requirePreparedSession();
        if (requiresRestaurantProfile()) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                            .orElseThrow(
                                    () ->
                                            new IllegalStateException(
                                                    "TEST_CONFIGURATION: شغّل حالات سياسة المطعم من ERP - Business run "
                                                            + "واختر المطاعم؛ إعادة الحالة وحدها لا تسترجع إعدادات الفرع."));
            if (profile.expected().activityType()
                    != Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.RESTAURANT)
                throw new IllegalStateException(
                        "TEST_CONFIGURATION: الحالة تحتاج فرع مطاعم مختارًا.");
            String additional = System.getProperty("business.additionalTax");
            if (!Set.of("true", "false").contains(Objects.toString(additional, "")))
                throw new IllegalStateException(
                        "TEST_CONFIGURATION: حدد تفعيل الإضافية من إعدادات البيزنس.");
        }
        page = createPage();
        page.awaitSession();
        data = new SpecialSalesTestData(driver);
        mainWindow = driver.getWindowHandle();
    }

    protected boolean useDefaultDraft() {
        return true;
    }

    protected SpecialSalesTestData.Record prepareDefaultItem(java.lang.reflect.Method method) {
        return data.item(1);
    }

    @BeforeMethod(alwaysRun = true)
    public void scenario(java.lang.reflect.Method method) {
        requirePreparedSession();
        if (data == null)
            throw new org.testng.SkipException(
                    "لم تبدأ الحالة لأن تجهيز المطعم لم يكتمل؛ راجع فشل إعداد الكلاس الأصلي.");
        data.beginScenario();
        customer = data.customer();
        org.testng.Assert.assertEquals(
                data.read(customer).get("isTaxable"), Boolean.TRUE, "مطابقة تطبيق الضريبة");
        org.testng.Assert.assertEquals(
                data.read(customer).get("isOnTheFly"), Boolean.FALSE, "مطابقة نوع العميل");
        item = useDefaultDraft() ? prepareDefaultItem(method) : null;
        defaults = data.configureOwnedDefaults(customer);
        if (useDefaultDraft()) restartPage();
    }

    protected void restartPage() {
        page.open();
        page.capture("QA-SP-" + UUID.randomUUID());
        if (page instanceof PointOfSalePage pos) pos.showInvoiceDetails();
        page.notes(page.captureMarker());
    }

    void openOwnedDraft() {
        openOwnedDraft(() -> {});
    }

    void openOwnedTable(SpecialSalesTestData.Record table) {
        var restaurant = (RestaurantInvoicePage) page;
        String code = data.read(table).get("code").toString();
        openOwnedDraft(
                () -> {
                    restaurant.type("داخلية");
                    restaurant.selectTable(code);
                });
        restaurant.awaitKitchenTable(data.store(1).id(), table.id());
    }

    void openOwnedDraft(Runnable selectOrder) {
        Object store = data.store(1).id();
        for (int attempt = 0; attempt < 2; attempt++) {
            restartPage();
            selectOrder.run();
            var draft = page.document();
            if (store.equals(draft.get("storeId")) && customer.id().equals(draft.get("dealerId")))
                return;
            // A draft initialized before the branch loaded can stay blank even after the
            // session is ready. Only reopen an untouched draft, never a pending transaction.
            if (attempt != 0
                    || !canReopenDraft(page.diagnostics(), page.endpoint(), page.channel())) break;
            var branch = data.branchFor(defaults);
            if (!defaults.id().equals(branch.get("id"))
                    || !store.equals(branch.get("defaultStoreId"))
                    || !customer.id().equals(branch.get("defaultCustomerId")))
                throw new IllegalStateException("Branch defaults changed before adding the item");
            data.syncBranch(branch);
        }
        throw new IllegalStateException("Draft did not load the owned store and customer");
    }

    static boolean canReopenDraft(Map<String, Object> state, String endpoint, String channel) {
        return state.get("document") instanceof Map<?, ?> draft
                && state.get("capture") instanceof Map<?, ?> capture
                && channel.equals(draft.get("transactionChannel"))
                && endpoint.equals(capture.get("endpoint"))
                && capture.get("marker") instanceof String marker
                && marker.startsWith("QA-SP-")
                && marker.equals(draft.get("notes"))
                && draft.get("id") == null
                && draft.get("storeId") == null
                && draft.get("dealerId") == null
                && !Boolean.TRUE.equals(draft.get("isOnHold"))
                && List.of().equals(draft.get("lines"))
                && List.of().equals(draft.get("payments"))
                && capture.get("pending") instanceof Number pending
                && pending.longValue() == 0
                && List.of().equals(capture.get("attempts"))
                && List.of().equals(capture.get("saves"))
                && List.of().equals(capture.get("errors"));
    }

    protected void prepareSave() {
        data.rememberAttempts(
                List.of(
                        SpecialSalesTestData.fields(
                                "endpoint", page.endpoint(), "values", page.document())),
                page.captureMarker());
    }

    protected void add() {
        page.addItem(
                item.name(),
                String.valueOf(item.values().get("mainUnitBarcode")),
                data.category().name());
    }

    protected List<?> lines() {
        return (List<?>) page.document().get("lines");
    }

    @SuppressWarnings("unchecked")
    @io.qameta.allure.Step("التحقق من حفظ الفاتورة وقراءة بياناتها")
    protected SpecialSalesTestData.Record saved() {
        page.awaitSave();
        String marker = page.captureMarker();
        data.rememberAttempts(page.attempts(), marker);
        var save = page.saves().getLast();
        var values = (Map<String, Object>) save.get("values");
        data.track(page.endpoint(), save.get("id"), marker, values);
        return new SpecialSalesTestData.Record(page.endpoint(), save.get("id"), marker, values);
    }

    @io.qameta.allure.Step("التحقق من المبلغ أو الكمية: المتوقع {expected}، الفعلي {actual}")
    protected void number(Object actual, String expected) {
        org.testng.Assert.assertEquals(
                new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected)),
                0,
                "Actual=" + actual + ", expected=" + expected);
    }

    @io.qameta.allure.Step("التحقق من رصيد العميل المتوقع: {expected}")
    protected void customerBalance(String expected) {
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(45))
                    .until(
                            d -> {
                                var value = data.read(customer);
                                var actual =
                                        new BigDecimal(value.get("currentDebit").toString())
                                                .add(
                                                        new BigDecimal(
                                                                value.get("prevDebit").toString()))
                                                .subtract(
                                                        new BigDecimal(
                                                                value.get("currentCredit")
                                                                        .toString()))
                                                .subtract(
                                                        new BigDecimal(
                                                                value.get("prevCredit")
                                                                        .toString()));
                                return Plugin_ERP.Util.DecimalAmountComparison.matches(
                                        actual, new BigDecimal(expected));
                            });
        } catch (TimeoutException failure) {
            throw new AssertionError(
                    "Owned customer balance did not reach "
                            + expected
                            + "; actual DTO="
                            + new org.json.JSONObject(data.read(customer)),
                    failure);
        } finally {
            Allure.addAttachment(
                    "رصيد عميل الاختبار",
                    "application/json",
                    new org.json.JSONObject(data.read(customer)).toString(),
                    ".json");
        }
    }

    @SuppressWarnings("unchecked")
    @AfterMethod(alwaysRun = true)
    public void evidence(ITestResult result) {
        if (!Plugin_ERP.Util.BrowserSessionHealth.available(driver)) {
            Plugin_ERP.Bots.LogUtils.warn(
                    "Browser stopped responding; skip repeated screenshots/default queries and preserve recovery journals.");
            return;
        }
        try {
            if (page != null) {
                String marker = page.captureMarker();
                if (marker != null) data.rememberAttempts(page.attempts(), marker);
                page.settled();
                if (marker != null) {
                    data.rememberAttempts(page.attempts(), marker);
                    for (var saved : page.saves())
                        data.track(
                                (String) saved.get("endpoint"),
                                saved.get("id"),
                                marker,
                                (Map<String, Object>) saved.get("values"));
                }
                Allure.addAttachment(
                        "بيانات الشاشة والطلبات",
                        "application/json",
                        new org.json.JSONObject(page.diagnostics()).toString(2),
                        ".json");
                if (!result.isSuccess()) {
                    Allure.addAttachment(
                            "صورة الفشل",
                            "image/png",
                            new java.io.ByteArrayInputStream(
                                    ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES)),
                            ".png");
                    Allure.addAttachment(
                            "HTML الشاشة وقت الفشل", "text/html", page.markup(), ".html");
                }
            }
        } finally {
            try {
                if (defaults != null) {
                    data.restoreDefaults(defaults);
                    defaults = null;
                }
            } finally {
                if (page != null) {
                    page.closeModal();
                    page.closeExtraWindows(mainWindow);
                }
            }
        }
    }

    @AfterClass(alwaysRun = true)
    public void cleanup() {
        if (data != null) data.close();
    }
}

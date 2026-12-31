package CoverageTest;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.PropertyReader;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.OwnedBranchOptions;
import TestSupport.RunCleanupPolicy;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Opt-in review on retained ordinary Test branches. Other branches are read-only. */
public final class TestBranchPolicyReviewTest extends BaseTest {
    private boolean restorationUncertain;

    private BranchProfile owned() {
        requirePreparedSession();
        var profile = BranchProfileScope.currentOrSelected().orElseThrow();
        var expected = profile.expected();
        Assert.assertEquals(PropertyReader.getProperty("Environment"), "Test");
        Assert.assertEquals(expected.origin(), "http://test.plugin-erp.com:15055");
        Assert.assertEquals(expected.branchId(), System.getProperty("erp.active.owned.branch"));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        Assert.assertTrue(profile.name().matches("business-[a-f0-9]{16}"));
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
        return profile;
    }

    private BranchSettingsPage form() {
        var page = new BranchSettingsPage(driver, owned().expected());
        page.openForm();
        return page;
    }

    private void evidence(String name, Object value) {
        Allure.addAttachment(name, "application/json", JSONObject.valueToString(value), ".json");
    }

    @Test
    @Story("ERP-1811 ثبات سياسة التكلفة بعد التحديث")
    public void costPolicyIsVisibleAfterReload() {
        var page = form();
        String cost = CostPolicySelection.selected();
        page.awaitDisplayedPolicy("costPricePolicy", cost);
        page.discardUnsavedChanges();
        page.awaitDisplayedPolicy("costPricePolicy", cost);
    }

    @Test
    @Story("ERP-1812 استقلال تحديث رصيد الصنف في البيع والشراء")
    public void stockEffectFlagsMatchRequest() {
        var page = form();
        for (int read = 0; read < 2; read++) {
            if (read == 1) page.discardUnsavedChanges();
            var values = page.formValues();
            Assert.assertEquals(
                    values.get("immediatelyUpdateItemBalanceOnSales"),
                    Boolean.valueOf(StockEffectSelection.sales()));
            Assert.assertEquals(
                    values.get("immediatelyUpdateItemBalanceOnPurch"),
                    Boolean.valueOf(StockEffectSelection.purchases()));
        }
    }

    @Test
    @Story("ERP-1813 الضريبة الإضافية بحسب النشاط")
    public void additionalTaxMatchesRequest() {
        Assert.assertNotNull(System.getProperty("business.additionalTax"));
        var page = form();
        var tax = AdditionalTaxExpectation.capture();
        for (int read = 0; read < 2; read++) {
            if (read == 1) page.discardUnsavedChanges();
            var values = page.formValues();
            Assert.assertTrue(
                    values.get("enableAdditionalTax") instanceof Boolean,
                    "Missing additional-tax flag");
            tax.verify(
                    Boolean.TRUE.equals(values.get("enableAdditionalTax")),
                    values.get("additionalTaxPercentage"));
        }
    }

    static Map<String, Object> options(Map<String, Object> values) {
        var result = new TreeMap<String, Object>();
        values.forEach(
                (key, v) -> {
                    if (v instanceof Boolean
                            || key.endsWith("Policy")
                            || key.equals("additionalTaxPercentage")
                            || Set.of("activityType", "discountLevel", "stocktakingMethod")
                                    .contains(key)) result.put(key, v);
                });
        return result;
    }

    @Test
    @Story("ERP-1814 وERP-1911–ERP-1937 مطابقة خيارات الفرع قبل التحديث وبعده")
    public void savedOptionsSurviveReload() throws Exception {
        var fields = new LinkedHashMap<String, String>();
        for (Object value :
                new JSONArray(Files.readString(Path.of("docs/testing/test-branch-fields.json")))) {
            var field = (JSONObject) value;
            fields.put(field.getString("field"), field.getString("case"));
        }
        Assert.assertFalse(fields.isEmpty());
        var saved = BranchReviewInventory.readOptions(driver, owned().expected(), fields.keySet());
        var page = form();
        var before = options(page.formValues());
        Assert.assertEquals(before.get("enablePriceLists"), Boolean.TRUE);
        page.discardUnsavedChanges();
        var after = options(page.formValues());
        evidence("ERP-1814 options", before);
        Assert.assertEquals(after, before);
        BranchReviewInventory.compare(saved, before, fields);
        BranchReviewInventory.compare(saved, after, fields);
        owned().verify(page.current());
    }

    private SortedSet<String> routes() {
        var inventory = ActivityScreenInventory.capture(driver);
        var navigation = new JSONObject(inventory).getJSONObject("evidence");
        var result = new TreeSet<String>();
        for (Object link : navigation.getJSONArray("navigationLinks")) {
            String route = ((JSONObject) link).getString("route");
            if (route.matches("#/[a-zA-Z0-9_/-]+")) result.add(route);
        }
        return result;
    }

    @Test
    @Story("ERP-1815 ثبات قائمة الشاشات والفرع عند التحديث")
    public void navigationRetainsSelectedActivity() {
        var profile = owned();
        var page = new ScreenPage(driver);
        page.open("sales-reports", "تقارير المبيعات");
        var before = routes();
        evidence(
                "ERP-1815 menu",
                Map.of("activity", profile.expected().activityType().code(), "routes", before));
        Assert.assertFalse(before.isEmpty(), "No internal menu routes");
        driver.navigate().refresh();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
        page.settled();
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .withMessage("Menu routes changed after reload")
                .until(d -> before.equals(routes()));
    }

    @DataProvider
    public Object[][] settings() {
        var rows = new ArrayList<Object[]>();
        rows.add(new Object[] {"ERP-1816", "minSalesPricePolicy"});
        rows.add(new Object[] {"ERP-1817", "negativeItemBalancePolicy"});
        rows.add(new Object[] {"ERP-1818", "enableCostCenters"});
        rows.add(new Object[] {"ERP-1819", "enableLoyaltyPointsSystem"});
        rows.add(new Object[] {"ERP-1820", "allowBypassCreditLimit"});
        rows.add(new Object[] {"ERP-1821", "isItemTransactionLineDuplicate"});
        rows.add(new Object[] {"ERP-1822", "enableStorageTransferAcceptance"});
        if (BranchProfileScope.currentOrSelected().orElseThrow().expected().activityType()
                == ActivityType.CONCRETE) rows.add(new Object[] {"ERP-1823", "enableBlockSystem"});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "settings")
    @Story("ERP-1816–ERP-1823 تغيير خيار واحد في الفرع المملوك ثم استعادة قيمته")
    public void ownedSettingRoundTrip(String id, String field) throws Exception {
        if (restorationUncertain)
            throw new org.testng.SkipException(
                    "Unconfirmed restoration. No further option updates.");
        var page = form();
        var baseline = options(page.formValues());
        Assert.assertNotNull(baseline.get(field), "Missing option " + field);
        List<?> choices =
                field.endsWith("Policy")
                        ? List.of("None", "Warning", "Error")
                        : List.of(true, false);
        for (Object choice : choices) {
            if (Objects.equals(choice, baseline.get(field))) continue;
            var expected = new TreeMap<>(baseline);
            expected.put(field, choice);
            restorationUncertain = true;
            try (var scope = new OwnedBranchOptions(driver, Map.of(field, choice))) {
                page.openForm();
                var current = options(page.formValues());
                evidence(
                        id + " " + choice,
                        Map.of(
                                "field",
                                field,
                                "requested",
                                choice,
                                "actual",
                                String.valueOf(current.get(field))));
                Assert.assertEquals(current, expected, field + " after save");
                owned().verify(page.current());
            }
            page.openForm();
            Assert.assertEquals(options(page.formValues()), baseline, field + " after restore");
            restorationUncertain = false;
        }
    }

    @Test
    @Story("ERP-1824 مطابقة تفاصيل الفروع المتاحة مع جميع صفحات القائمة")
    public void accessibleBranchDetailsAreComplete() {
        var profile = owned();
        var inventory = BranchReviewInventory.capture(driver, profile.expected());
        evidence("ERP-1824 inventory", inventory);
        BranchReviewInventory.verify(inventory, profile.expected());
        owned().verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    @DataProvider
    public Object[][] catalogues() throws Exception {
        var rows = new ArrayList<Object[]>();
        var groups = new LinkedHashMap<String, List<JSONObject>>();
        boolean concrete =
                BranchProfileScope.currentOrSelected().orElseThrow().expected().activityType()
                        == ActivityType.CONCRETE;
        for (Object raw :
                new JSONObject(Files.readString(Path.of("docs/testing/report-tab-reference.json")))
                        .getJSONArray("reports")) {
            var tab = (JSONObject) raw;
            String route = tab.getString("route");
            if (!concrete && route.equals("concrete-reports")) continue;
            groups.computeIfAbsent(route, k -> new ArrayList<>()).add(tab);
        }
        groups.forEach(
                (route, tabs) ->
                        rows.add(new Object[] {route, tabs.getFirst().getString("screen")}));
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "catalogues")
    @Story("ERP-1831–ERP-1908 اختيار تبويبات التقارير والتحقق من الفرع دون معاينة")
    public void reportTabsAreSelectable(String route, String title) throws Exception {
        var profile = owned();
        var screen = new ScreenPage(driver);
        screen.open(route, title);
        var selector = By.cssSelector("li.nav-item-report");
        var ready = new WebDriverWait(driver, Duration.ofSeconds(15));
        var titles =
                ready.until(
                        d -> {
                            var visible =
                                    d.findElements(selector).stream()
                                            .filter(WebElement::isDisplayed)
                                            .map(e -> e.getText().strip())
                                            .filter(s -> !s.isEmpty())
                                            .toList();
                            return visible.isEmpty() ? null : visible;
                        });
        Assert.assertEquals(new HashSet<>(titles).size(), titles.size(), "Duplicate report titles");
        var results = new LinkedHashMap<String, String>();
        var keys = new HashSet<String>();
        try {
            for (String name : titles) {
                screen.click(
                        By.xpath(
                                "//li[contains(@class,'nav-item-report')][normalize-space(.)="
                                        + ScreenPage.literal(name)
                                        + "]"));
                screen.settled();
                String selected =
                        ready.withMessage("No distinct report selected for " + name)
                                .until(
                                        d -> {
                                            var value =
                                                    VueComponentAccess.execute(
                                                            d,
                                                            """
                        const vm=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                        return typeof vm?.selectedReport==='string'?vm.selectedReport:null;
                        """);
                                            return value instanceof String key
                                                            && !key.isBlank()
                                                            && !keys.contains(key)
                                                    ? key
                                                    : null;
                                        });
                keys.add(selected);
                results.put(name, selected);
            }
            profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
            Assert.assertEquals(results.size(), titles.size());
        } finally {
            evidence(
                    "Report tabs " + route,
                    Map.of("visible", titles, "selected", results, "previewed", false));
        }
    }
}

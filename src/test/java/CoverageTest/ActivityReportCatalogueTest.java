/* شرح الملف: يسجّل كتالوج تقارير النشاط الحالي وروابط الخرسانة ومسارات التحليلية دون استعراض أو حفظ، ولا يحوّل الغياب أو إعادة التوجيه إلى نجاح محتوى. */
package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.PropertyReader;
import io.qameta.allure.Story;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public final class ActivityReportCatalogueTest extends BaseTest {
    private static final String[][] CATALOGUES = {
        {"sales-reports", "تقارير المبيعات"},
        {"purchase-reports", "تقارير المشتريات"},
        {"items-reports", "تقارير الأصناف"},
        {"customers-and-suppliers", "تقارير العملاء والموردين"},
        {"accounts-reports", "تقارير الحسابات"}
    };

    @Test
    @Story("ERP-1801 يسجّل عناوين تبويبات التقارير على النشاط الحالي دون استعراض")
    public void currentActivityReportTabsAreRecordedWithoutPreview() {
        requirePreparedSession();
        var titles = new LinkedHashMap<String, List<String>>();
        var page = new ScreenPage(driver);
        for (var catalogue : CATALOGUES) {
            page.open(catalogue[0], catalogue[1]);
            titles.put(catalogue[0], visibleTabs());
        }
        openDirect("concrete-reports");
        titles.put("concrete-reports", visibleTabs());
        attach(
                "Current activity report tabs",
                Map.of(
                        "activity",
                        activity().code(),
                        "titles",
                        titles,
                        "previewed",
                        false,
                        "contentQualified",
                        false,
                        "crossActivityCompared",
                        false));
        Assert.assertFalse(
                driver.getCurrentUrl().contains("login"),
                "Recording report tabs must keep the authenticated session");
    }

    @Test
    @Story("ERP-1802 يسجّل روابط تقارير الخرسانة في القائمة حسب النشاط")
    public void concreteReportMenuLinksAreRecordedByActivity() {
        requirePreparedSession();
        attach(
                "Concrete report menu links",
                Map.of(
                        "activity",
                        activity().code(),
                        "concreteReports",
                        menuHas("concrete-reports"),
                        "analyticalConcreteReports",
                        menuHas("analytical-concrete-reports"),
                        "directRouteQualified",
                        false));
    }

    @Test
    @Story("ERP-1803 يسجّل فتح تقارير الخرسانة مباشرة خارج نشاط الخرسانة")
    public void directConcreteReportsOutsideConcreteAreRecorded() {
        requirePreparedSession();
        skipUnless(activity() != ActivityType.CONCRETE, "ERP-1803 records a non-Concrete branch");
        openDirect("concrete-reports");
        attach(
                "Direct concrete reports outside Concrete",
                Map.of(
                        "activity",
                        activity().code(),
                        "menuLink",
                        menuHas("concrete-reports"),
                        "landed",
                        landed(),
                        "tabs",
                        visibleTabs(),
                        "previewed",
                        false,
                        "menuQualified",
                        false));
    }

    @Test
    @Story("ERP-1804 يسجّل المسار النهائي للتقارير التحليلية العامة")
    public void analyticalReportsRouteIsRecordedAfterOpen() {
        requirePreparedSession();
        openDirect("analytical-reports");
        String landed = landed();
        attach(
                "Analytical reports landing",
                Map.of(
                        "activity",
                        activity().code(),
                        "requested",
                        "#/analytical-reports",
                        "landed",
                        landed,
                        "redirected",
                        !landed.contains("#/analytical-reports"),
                        "heading",
                        heading(),
                        "tabs",
                        visibleTabs(),
                        "previewButtons",
                        previewButtons(),
                        "catalogueQualified",
                        false));
        Assert.assertFalse(
                driver.getCurrentUrl().contains("login"),
                "Opening analytical-reports must keep the authenticated session");
    }

    @Test
    @Story("ERP-1805 يسجّل تبويب كشف الولاء وفلاتره دون استعراض")
    public void loyaltyStatementTabIsRecordedWithoutPreview() {
        requirePreparedSession();
        var page = new ScreenPage(driver);
        page.open("customers-and-suppliers", "تقارير العملاء والموردين");
        boolean present = visibleTabs().contains("كشف حساب نقاط ولاء");
        List<String> labels = List.of();
        boolean preview = false;
        if (present) {
            try (var report = new ReportCataloguePage(driver)) {
                report.open(
                        "customers-and-suppliers",
                        "تقارير العملاء والموردين",
                        "كشف حساب نقاط ولاء",
                        "loyaltyAccountStatementReport");
                labels = visibleLabels();
                preview = page.visible(page.button("استعراض"));
            }
        }
        attach(
                "Loyalty statement tab",
                Map.of(
                        "activity",
                        activity().code(),
                        "present",
                        present,
                        "labels",
                        labels,
                        "previewButton",
                        preview,
                        "previewed",
                        false,
                        "contentQualified",
                        false,
                        "loyaltySettingsChanged",
                        false));
    }

    @Test
    @Story("ERP-1806 يسجّل تبويب ضريبة التبغ مع حالة الضريبة الإضافية")
    public void tobaccoTaxTabIsRecordedWithAdditionalTaxSetting() {
        requirePreparedSession();
        skipUnless(activity() == ActivityType.RESTAURANT, "ERP-1806 records a Restaurant branch");
        var state = BranchProfileReader.captureState(driver, Duration.ofSeconds(30));
        var page = new ScreenPage(driver);
        page.open("sales-reports", "تقارير المبيعات");
        boolean present = visibleTabs().contains("تقرير ضريبة التبغ");
        boolean detail = false;
        boolean total = false;
        if (present) {
            try (var report = new ReportCataloguePage(driver)) {
                report.open(
                        "sales-reports",
                        "تقارير المبيعات",
                        "تقرير ضريبة التبغ",
                        "additionalTaxReport");
                detail = page.visible(page.button("استعراض تفصيلي"));
                total = page.visible(page.button("استعراض اجمالي"));
            }
        }
        attach(
                "Tobacco tax tab",
                Map.of(
                        "activity",
                        state.profile().activityType().code(),
                        "additionalEnabled",
                        state.additionalEnabled(),
                        "additionalRate",
                        String.valueOf(state.additionalRate()),
                        "present",
                        present,
                        "detailPreview",
                        detail,
                        "totalPreview",
                        total,
                        "previewed",
                        false,
                        "amountsQualified",
                        false));
    }

    @Test
    @Story("ERP-1807 يسجّل شاشة تقارير الخرسانة التحليلية دون استعراض")
    public void analyticalConcreteReportsRecordTabsAndPreviewButtons() {
        requirePreparedSession();
        skipUnless(activity() == ActivityType.CONCRETE, "ERP-1807 records a Concrete branch");
        openDirect("analytical-concrete-reports");
        attach(
                "Analytical concrete reports screen",
                Map.of(
                        "activity",
                        activity().code(),
                        "menuLink",
                        menuHas("analytical-concrete-reports"),
                        "landed",
                        landed(),
                        "heading",
                        heading(),
                        "tabs",
                        visibleTabs(),
                        "previewButtons",
                        previewButtons(),
                        "previewed",
                        false,
                        "contentQualified",
                        false));
    }

    @Test
    @Story("ERP-1808 يسجّل تبويبي خصم المطعم ورمز الطاولات خارج المطاعم")
    public void restaurantDiscountAndTableQrTabsAreRecordedOutsideRestaurant() {
        requirePreparedSession();
        skipUnless(
                activity() != ActivityType.RESTAURANT, "ERP-1808 records a non-Restaurant branch");
        var page = new ScreenPage(driver);
        page.open("sales-reports", "تقارير المبيعات");
        boolean discount = visibleTabs().contains("تقرير خصومات المطاعم");
        page.open("items-reports", "تقارير الأصناف");
        boolean qr = visibleTabs().contains("تقرير QR كود الطاولات");
        attach(
                "Restaurant report tabs outside Restaurant",
                Map.of(
                        "activity",
                        activity().code(),
                        "discountTab",
                        discount,
                        "tableQrTab",
                        qr,
                        "previewed",
                        false,
                        "contentQualified",
                        false));
    }

    private ActivityType activity() {
        return BranchProfileReader.capture(driver, Duration.ofSeconds(30)).activityType();
    }

    private void skipUnless(boolean applicable, String reason) {
        if (!applicable) throw new SkipException(reason);
    }

    private boolean menuHas(String route) {
        return driver.findElements(By.cssSelector("a[href]")).stream()
                .map(link -> link.getAttribute("href"))
                .filter(href -> href != null)
                .map(href -> href.substring(Math.max(href.indexOf("#/"), 0)).replaceAll("/+$", ""))
                .anyMatch(("#/" + route)::equals);
    }

    private void openDirect(String route) {
        driver.get(
                PropertyReader.getApplicationUrl().replaceAll("/+$", "")
                        + "/#/"
                        + route.replaceAll("^/+", ""));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> !d.getCurrentUrl().contains("login"));
        new ScreenPage(driver).settled();
    }

    private String landed() {
        String url = driver.getCurrentUrl();
        int hash = url.indexOf('#');
        return hash < 0 ? url : url.substring(hash).replaceAll("/+$", "");
    }

    private String heading() {
        return driver.findElements(By.cssSelector("h4.content-header-title")).stream()
                .filter(title -> title.isDisplayed())
                .map(title -> title.getText().replaceAll("\\s+", " ").trim())
                .findFirst()
                .orElse("");
    }

    private List<String> visibleTabs() {
        return driver.findElements(By.cssSelector("li.nav-item-report")).stream()
                .filter(tab -> tab.isDisplayed())
                .map(tab -> tab.getText().replaceAll("\\s+", " ").trim())
                .toList();
    }

    private List<String> visibleLabels() {
        return driver
                .findElements(By.cssSelector(".content-body label, .content-body legend"))
                .stream()
                .filter(label -> label.isDisplayed())
                .map(label -> label.getText().trim())
                .toList();
    }

    private List<String> previewButtons() {
        return driver.findElements(By.cssSelector(".content-body button")).stream()
                .filter(button -> button.isDisplayed())
                .map(button -> button.getText().replaceAll("\\s+", " ").trim())
                .filter(text -> text.contains("استعراض"))
                .toList();
    }

    private void attach(String name, Map<String, ?> evidence) {
        io.qameta.allure.Allure.addAttachment(
                name, "application/json", new org.json.JSONObject(evidence).toString(2), ".json");
    }
}

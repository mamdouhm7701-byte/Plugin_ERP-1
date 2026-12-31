/* شرح الملف: يراجع قائمة معرض السيارات وتقارير السيارات، ويسجّل حالة نقاط الألوان والأنواع والضرائب دون تحويل 404 أو غياب التبويب إلى نجاح. */
package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.VueComponentAccess;
import io.qameta.allure.Story;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CarShowroomCatalogueTest extends BaseTest {
    @Test
    @Story("قائمة المعرض تعرض ألوان السيارات ويسجّل ظهور أنواع السيارات والضرائب")
    public void showroomMenuShowsColorsAndRecordsBlockedMasterLinks() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        var links =
                driver.findElements(By.cssSelector("a[href]")).stream()
                        .map(link -> link.getAttribute("href"))
                        .filter(href -> href != null)
                        .toList();
        Assert.assertTrue(
                links.stream().anyMatch(href -> href.contains("#/car-colors")),
                "Car colors menu link is missing");
        io.qameta.allure.Allure.addAttachment(
                "CarShowroom master menu links",
                "application/json",
                new org.json.JSONObject(
                                Map.of(
                                        "carColors",
                                        links.stream()
                                                .anyMatch(href -> href.contains("#/car-colors")),
                                        "carTypes",
                                        links.stream()
                                                .anyMatch(href -> href.contains("#/cars-types")),
                                        "taxTypes",
                                        links.stream().anyMatch(href -> href.contains("#/taxs"))))
                        .toString(2),
                ".json");
    }

    @Test
    @Story("CS-MENU-002 يسجّل ظهور رابط السيارات في قائمة المعرض دون اعتبار الغياب منعًا")
    public void showroomMenuRecordsCarsMasterLink() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        var links =
                driver.findElements(By.cssSelector("a[href]")).stream()
                        .map(link -> link.getAttribute("href"))
                        .filter(href -> href != null)
                        .toList();
        boolean cars =
                links.stream()
                        .map(
                                href ->
                                        href.substring(Math.max(href.indexOf("#/"), 0))
                                                .replaceAll("/+$", ""))
                        .anyMatch("#/cars"::equals);
        io.qameta.allure.Allure.addAttachment(
                "CarShowroom cars menu link",
                "application/json",
                new org.json.JSONObject(Map.of("cars", cars, "directRoute", "cars")).toString(2),
                ".json");
    }

    @Test
    @Story("تقارير المبيعات تعرض تقرير حركة مبيعات السيارات وفلاتر المخزن والصنف")
    public void salesReportsIncludeCarSalesMovementFilters() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "sales-reports",
                    "تقارير المبيعات",
                    "تقرير حركة مبيعات السيارات",
                    "carsSalesTransactionsReport");
            var page = new ScreenPage(driver);
            Assert.assertTrue(page.visible(page.button("استعراض")));
            Assert.assertTrue(page.visible(page.button("اضافة صنف")));
            var labels =
                    driver
                            .findElements(
                                    By.cssSelector(".content-body label, .content-body legend"))
                            .stream()
                            .filter(label -> label.isDisplayed())
                            .map(label -> label.getText().trim())
                            .toList();
            Assert.assertTrue(labels.contains("المخزن"), "Store filter missing: " + labels);
            Assert.assertTrue(labels.contains("الفترة"), "Period filter missing: " + labels);
            Assert.assertTrue(labels.contains("الفئة"), "Category filter missing: " + labels);
        }
    }

    @Test
    @Story("CS-RPT-002 يسجّل ظهور تقريري مشتريات وأرصدة السيارات دون استعراض المحتوى")
    public void purchaseAndBalanceCarReportsAreRecordedWithoutPreview() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        var page = new ScreenPage(driver);
        boolean purchase =
                recordReportTab(
                        page,
                        "purchase-reports",
                        "تقارير المشتريات",
                        "تقرير حركة مشتريات السيارات");
        boolean balance =
                recordReportTab(page, "items-reports", "تقارير الأصناف", "تقرير ارصدة السيارات");
        io.qameta.allure.Allure.addAttachment(
                "CarShowroom purchase and balance report tabs",
                "application/json",
                new org.json.JSONObject(
                                Map.of(
                                        "purchaseTab",
                                        purchase,
                                        "balanceTab",
                                        balance,
                                        "previewed",
                                        false,
                                        "contentQualified",
                                        false))
                        .toString(2),
                ".json");
        if (purchase) {
            try (var report = new ReportCataloguePage(driver)) {
                report.open(
                        "purchase-reports",
                        "تقارير المشتريات",
                        "تقرير حركة مشتريات السيارات",
                        "carsPurchTransactionsReport");
                assertReportFilters(true);
            }
        }
        if (balance) {
            try (var report = new ReportCataloguePage(driver)) {
                report.open(
                        "items-reports",
                        "تقارير الأصناف",
                        "تقرير ارصدة السيارات",
                        "carsBalancesReport");
                assertReportFilters(false);
            }
        }
    }

    @Test
    @Story("نقطة ألوان السيارات تستجيب ونقطتا الأنواع والضرائب تظلان غير مؤهلتين عند 404")
    public void carColorsEndpointIsReadableAndBlockedMastersAreNotMarkedPassed() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        int colors = endpointStatus("CarColors?pageNumber=1&pageSize=5");
        int types = endpointStatus("CarTypes?pageNumber=1&pageSize=5");
        int taxes = endpointStatus("TaxTypes?pageNumber=1&pageSize=5");
        io.qameta.allure.Allure.addAttachment(
                "CarShowroom master endpoints",
                "application/json",
                new org.json.JSONObject(
                                Map.of("CarColors", colors, "CarTypes", types, "TaxTypes", taxes))
                        .toString(2),
                ".json");
        Assert.assertEquals(colors, 200, "CarColors must remain readable on CarShowroom");
        Assert.assertEquals(
                List.of(types, taxes),
                List.of(200, 200),
                "CarTypes/TaxTypes remain unqualified while the verified CarShowroom endpoints are not readable");
    }

    @Test
    @Story("شاشة السيارات ذات رقم اللوحة تفتح على المعرض دون أن تكون بيع الشاسيه")
    public void concreteCarsMasterMountsOnShowroomWithoutChassisSaleColumns() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        var page = new ScreenPage(driver);
        page.open("cars", "السيارات");
        var headers =
                driver.findElements(By.cssSelector("table thead th")).stream()
                        .filter(header -> header.isDisplayed())
                        .map(header -> header.getText().replaceAll("\\s+", " ").trim())
                        .toList();
        Assert.assertTrue(
                headers.stream().anyMatch(text -> text.contains("رقم السيارة")),
                "Concrete cars master columns: " + headers);
        Assert.assertTrue(
                headers.stream().noneMatch(text -> text.contains("رقم الشاسية")),
                "Cars master is not the chassis sales document: " + headers);
    }

    private boolean recordReportTab(
            ScreenPage page, String route, String title, String reportLabel) {
        page.open(route, title);
        return driver.findElements(By.cssSelector("li.nav-item-report")).stream()
                .filter(tab -> tab.isDisplayed())
                .map(tab -> tab.getText().replaceAll("\\s+", " ").trim())
                .anyMatch(reportLabel::equals);
    }

    private void assertReportFilters(boolean purchase) {
        var page = new ScreenPage(driver);
        Assert.assertTrue(page.visible(page.button("استعراض")));
        Assert.assertTrue(page.visible(page.button("اضافة صنف")));
        var labels =
                driver
                        .findElements(By.cssSelector(".content-body label, .content-body legend"))
                        .stream()
                        .filter(label -> label.isDisplayed())
                        .map(label -> label.getText().trim())
                        .toList();
        Assert.assertTrue(labels.contains("المخزن"), "Store filter missing: " + labels);
        Assert.assertTrue(labels.contains("الفئة"), "Category filter missing: " + labels);
        if (purchase) {
            Assert.assertTrue(labels.contains("الفترة"), "Period filter missing: " + labels);
        } else {
            Assert.assertTrue(labels.contains("الحالة"), "Status filter missing: " + labels);
            Assert.assertTrue(labels.contains("الوان السيارات"), "Color filter missing: " + labels);
        }
    }

    private int endpointStatus(String url) {
        Object status =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];
                        erpVue.root().$store.dispatch('app/get',{url:arguments[0]})
                          .then(()=>done(200)).catch(e=>done(e?.response?.status||e?.status||e?.data?.status||0));
                        """,
                        url);
        return Integer.parseInt(String.valueOf(status));
    }
}

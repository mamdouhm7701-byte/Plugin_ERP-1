/* شرح الملف: يستلم شاسيه مملوك ثم يراجع تقرير حركة مشتريات السيارات وتقرير أرصدة السيارات بهوية السيارة واستبعاد سيارة المقارنة. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.PolicyItemRecipe;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CarShowroomReportContentTest extends SalesScenarioTest {
    private final List<SalesTestData.Record> ownedPurchases = new ArrayList<>();

    @Test
    @Story("تقرير حركة مشتريات السيارات يعرض الشاسيه المستلم ويستبعد سيارة المقارنة")
    @Description(
            "نستلم سيارة بشاسيه ولون خاصين بالتجربة بسعر شراء 100. نراجع تقرير حركة مشتريات"
                    + " السيارات بعد اختيار المخزن والسيارة المملوكة فقط.")
    public void ownedChassisPurchaseReportMatchesSerialColorDateInvoiceAndPrice() {
        var received = receiveOwnedChassis("purchase-report");
        var control = receiveOwnedChassis("purchase-report-control");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "purchase-reports",
                    "تقارير المشتريات",
                    "تقرير حركة مشتريات السيارات",
                    "carsPurchTransactionsReport");
            assertPurchaseForm();
            report.choose("المخزن", data.store(1).name());
            report.addItem(received.car().name());
            report.show("استعراض");
            var cells = preview(report, "خلايا تقرير مشتريات السيارات");
            ReportTableAssertions.excludes(cells, control.serial());
            ReportTableAssertions.excludes(cells, control.car().name());
            requireIdentity(cells, received.serial());
            requireIdentity(cells, received.car().name());
            requireIdentity(cells, received.code());
            requireAmount(cells, "100");
        }
    }

    @Test
    @Story("تقرير أرصدة السيارات يعرض السيارة غير المباعة ويستبعد سيارة المقارنة")
    @Description(
            "نستلم سيارة غير مباعة بشاسيه ولون وحالة جديد. نراجع تقرير أرصدة السيارات بعد اختيار"
                    + " المخزن والحالة واللون والسيارة المملوكة.")
    public void ownedUnsoldChassisBalanceReportMatchesSerialColorAndNewStatus() {
        var received = receiveOwnedChassis("balance-report");
        var control = receiveOwnedChassis("balance-report-control");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "items-reports",
                    "تقارير الأصناف",
                    "تقرير ارصدة السيارات",
                    "carsBalancesReport");
            assertBalanceForm();
            report.choose("المخزن", data.store(1).name());
            report.choose("الحالة", "جديد");
            report.choose("الوان السيارات", received.color());
            report.addItem(received.car().name());
            report.show("استعراض");
            var cells = preview(report, "خلايا تقرير أرصدة السيارات");
            ReportTableAssertions.excludes(cells, control.serial());
            ReportTableAssertions.excludes(cells, control.car().name());
            requireIdentity(cells, received.serial());
            requireIdentity(cells, received.car().name());
            requireIdentity(cells, received.color());
        }
    }

    @Override
    protected List<SalesTestData.Record> capture() {
        var records = super.capture();
        for (var purchase : ownedPurchases)
            for (var record : records) {
                var dependencies = new java.util.LinkedHashMap<>(record.values());
                dependencies.put("_ownedFixturePurchaseId", purchase.id());
                data.track(record.endpoint(), record.id(), record.name(), dependencies);
            }
        return records;
    }

    private ChassisReceipt receiveOwnedChassis(String key) {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(profile.expected().activityType(), ActivityType.CAR_SHOWROOM);
        Assert.assertEquals(
                profile.expected().taxPolicy(),
                Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED);
        var color = data.fixture(key + "-color", "CarColors", SalesTestData.fields());
        var car =
                data.fixture(
                        key + "-car",
                        "Items",
                        PolicyItemRecipe.create(data.itemValues(), "100", false));
        String serial = "QA" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        var purchase = CarShowroomReceipt.create(data, car, color, serial, key + "-receipt");
        ownedPurchases.add(purchase);
        var stored = data.read(purchase);
        Assert.assertEquals(firstLine(stored).get("serial"), serial);
        Assert.assertEquals(firstLine(stored).get("carColorId"), color.id());
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Owned chassis receipt must add exactly one unit")
                .until(d -> number(data.balance(car, 1)).compareTo(new BigDecimal("1001")) == 0);
        String colorName =
                data.read(new SalesTestData.Record("CarColors", color.id(), "", Map.of()))
                        .get("arabicName")
                        .toString();
        return new ChassisReceipt(car, serial, colorName, stored.get("code").toString(), stored);
    }

    private void assertPurchaseForm() {
        var page = new ScreenPage(driver);
        Assert.assertTrue(page.visible(page.button("استعراض")));
        Assert.assertTrue(page.visible(page.button("اضافة صنف")));
        var labels = visibleLabels();
        Assert.assertTrue(labels.contains("الفترة"), "Period filter missing: " + labels);
        Assert.assertTrue(labels.contains("المخزن"), "Store filter missing: " + labels);
        Assert.assertTrue(labels.contains("الفئة"), "Category filter missing: " + labels);
    }

    private void assertBalanceForm() {
        var page = new ScreenPage(driver);
        Assert.assertTrue(page.visible(page.button("استعراض")));
        Assert.assertTrue(page.visible(page.button("اضافة صنف")));
        var labels = visibleLabels();
        Assert.assertTrue(labels.contains("المخزن"), "Store filter missing: " + labels);
        Assert.assertTrue(labels.contains("الفئة"), "Category filter missing: " + labels);
        Assert.assertTrue(labels.contains("الحالة"), "Status filter missing: " + labels);
        Assert.assertTrue(labels.contains("الوان السيارات"), "Color filter missing: " + labels);
    }

    private List<String> visibleLabels() {
        return driver
                .findElements(By.cssSelector(".content-body label, .content-body legend"))
                .stream()
                .filter(label -> label.isDisplayed())
                .map(label -> label.getText().trim())
                .toList();
    }

    private List<Cell> preview(ReportCataloguePage report, String title) {
        Assert.assertTrue(
                report.renderingErrors().isEmpty(),
                "Report rendering errors: " + report.renderingErrors());
        var cells = report.cells();
        Allure.addAttachment(
                title,
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        cells.stream()
                                .map(
                                        c ->
                                                Map.of(
                                                        "text",
                                                        c.text(),
                                                        "x",
                                                        c.x(),
                                                        "y",
                                                        c.y(),
                                                        "width",
                                                        c.width(),
                                                        "height",
                                                        c.height(),
                                                        "page",
                                                        c.page()))
                                .toList()),
                ".json");
        return cells;
    }

    private static void requireIdentity(List<Cell> cells, String identity) {
        Assert.assertTrue(
                cells.stream().anyMatch(c -> c.text().replace("ـ", "").contains(identity)),
                "هوية السيارة المملوكة غير ظاهرة في التقرير: " + identity);
    }

    private static void requireAmount(List<Cell> cells, String expected) {
        var amount = new BigDecimal(expected);
        Assert.assertTrue(
                cells.stream()
                        .anyMatch(
                                c -> {
                                    try {
                                        return new BigDecimal(
                                                                c.text()
                                                                        .replace(",", "")
                                                                        .replace("ـ", "")
                                                                        .trim())
                                                        .compareTo(amount)
                                                == 0;
                                    } catch (NumberFormatException ignored) {
                                        return false;
                                    }
                                }),
                "سعر الشراء المستقل غير ظاهر في التقرير: " + expected);
    }

    private record ChassisReceipt(
            SalesTestData.Record car,
            String serial,
            String color,
            String code,
            Map<String, Object> purchase) {}
}

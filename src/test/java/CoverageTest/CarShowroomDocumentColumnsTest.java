/* شرح الملف: يراجع أعمدة رقم الشاسيه واللون والحالة في مستندات معرض السيارات، ويتأكد أن أمر البيع وأمر الشراء وأذونات المخزن ونقطة البيع لا تستخدم هوية الشاسيه. */
package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.System_Modules.Login.SpecialSales.PointOfSalePage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import io.qameta.allure.Story;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class CarShowroomDocumentColumnsTest extends BaseTest {
    @DataProvider
    public Object[][] documents() {
        return new Object[][] {
            {"invoice/new", "فاتورة مبيعات", true},
            {"purch-invoice/new", "فاتورة مشتريات", true},
            {"return-sales/new", "مرتجع بيع جديد", true},
            {"return-purch/new", "مرتجع مشتريات جديد", true},
            {"quotation/new", "عرض سعر", true},
            {"underReview/new", "تحت الأجراء", true},
            {"sales-order/new", "امر بيع", false}
        };
    }

    @Test(dataProvider = "documents")
    @Story("مستندات المعرض تعرض رقم الشاسيه واللون والحالة إلا أمر البيع")
    public void documentShowsChassisColumnsOnlyWhenTheScreenUsesVehicleIdentity(
            String route, String title, boolean chassisExpected) {
        requirePreparedSession();
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(profile.expected().activityType(), ActivityType.CAR_SHOWROOM);
        var page = new ScreenPage(driver);
        page.open(route, title);
        var headers =
                new WebDriverWait(driver, Duration.ofSeconds(20))
                        .until(d -> visibleHeaders().isEmpty() ? null : visibleHeaders());
        boolean chassis = headers.stream().anyMatch(text -> text.contains("رقم الشاسية"));
        boolean color = headers.stream().anyMatch(text -> text.contains("اللون"));
        boolean status = headers.stream().anyMatch(text -> text.contains("الحالة"));
        Assert.assertEquals(chassis, chassisExpected, "عمود رقم الشاسية: " + headers);
        Assert.assertEquals(color, chassisExpected, "عمود اللون: " + headers);
        Assert.assertEquals(status, chassisExpected, "عمود الحالة: " + headers);
        Assert.assertTrue(
                headers.stream().anyMatch(text -> text.contains("الكمية")),
                "عمود الكمية: " + headers);
        if (!chassisExpected) {
            Assert.assertTrue(
                    headers.stream().anyMatch(text -> text.contains("الوحدة")),
                    "أمر البيع يعرض الوحدة بدل هوية السيارة: " + headers);
        }
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    @Test
    @Story("نماذج ألوان السيارات وأنواع السيارات والضرائب تفتح دون حفظ")
    public void masterFormsOpenWithoutSaving() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
        var page = new ScreenPage(driver);
        for (var screen :
                List.of(
                        new String[] {"car-colors", "الوان السيارات"},
                        new String[] {"cars-types", "انواع السيارات"},
                        new String[] {"taxs", "الضرائب"})) {
            page.open(screen[0], screen[1]);
            page.click("جديد");
            Assert.assertTrue(page.visible(By.cssSelector("input[name='arabicName']")));
            var code = page.visibleElement(By.cssSelector("input[name='code']"));
            if (screen[0].equals("taxs")) {
                Assert.assertTrue(page.visible(By.cssSelector("input[name='value']")));
                Assert.assertFalse(code.getAttribute("readonly") != null);
            } else {
                Assert.assertTrue(
                        code.getAttribute("readonly") != null,
                        screen[1] + " assigns the code on the screen");
            }
            page.closeModal();
        }
    }

    @Test
    @Story("CS-DOC-003 أمر الشراء يعرض الوحدة دون أعمدة الشاسيه")
    public void purchaseOrderShowsUnitWithoutChassisColumns() {
        assertNoVehicleIdentity("purchOrder/new", "امر شراء");
    }

    @DataProvider
    public Object[][] warehouseVouchers() {
        Object[][] all =
                new Object[][] {
                    {"addition-order/new", "اذن استلام"},
                    {"exchange-order/new", "إذن صرف جديد"},
                    {"manufacturing-order/new", "انشاء إذن تصنيع"}
                };
        if (!Plugin_ERP.Util.HesbaProduct.active()) return all;
        return java.util.Arrays.stream(all)
                .filter(row -> !"manufacturing-order/new".equals(row[0]))
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "warehouseVouchers")
    @Story("CS-DOC-004 أذونات المخزن تعرض الوحدة دون أعمدة الشاسيه")
    public void warehouseVouchersShowUnitWithoutChassisColumns(String route, String title) {
        assertNoVehicleIdentity(route, title);
    }

    @Test
    @Story("CS-CARS-002 نموذج السيارة ذات رقم اللوحة يفتح دون حفظ")
    public void carsMasterFormOpensWithoutSaving() {
        requireShowroom();
        var page = new ScreenPage(driver);
        page.open("cars", "السيارات");
        page.click("جديد");
        for (String field :
                List.of("code", "arabicName", "englishName", "carType", "plateNumber")) {
            Assert.assertTrue(
                    page.visible(By.cssSelector("input[name='" + field + "']")),
                    "حقل نموذج السيارة غير ظاهر: " + field);
        }
        Assert.assertFalse(
                page.visible(By.cssSelector("input[name='serial'],input[name='chassis']")),
                "نموذج السيارات لا يستخدم رقم الشاسيه");
        page.open("cars", "السيارات");
        Assert.assertTrue(
                visibleHeaders().stream().anyMatch(text -> text.contains("رقم السيارة")),
                "العودة للقائمة دون حفظ: " + visibleHeaders());
    }

    @Test
    @Story("CS-POS-001 نقطة البيع تعرض الباركود والاسم دون رقم الشاسيه")
    public void pointOfSaleShowsBarcodeAndNameWithoutChassis() {
        requireShowroom();
        new PointOfSalePage(driver).open();
        var page = new ScreenPage(driver);
        Assert.assertTrue(page.visible(By.cssSelector("input[placeholder='الباركود']")));
        Assert.assertTrue(page.visible(By.cssSelector("#autosuggest__input")));
        Assert.assertTrue(
                visibleHeaders().stream().noneMatch(text -> text.contains("رقم الشاسية")),
                "نقطة البيع ليست مستند بيع شاسيه: " + visibleHeaders());
        BranchProfiles.selected()
                .orElseThrow()
                .verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    private void assertNoVehicleIdentity(String route, String title) {
        requireShowroom();
        var page = new ScreenPage(driver);
        page.open(route, title);
        var headers =
                new WebDriverWait(driver, Duration.ofSeconds(20))
                        .until(d -> visibleHeaders().isEmpty() ? null : visibleHeaders());
        Assert.assertTrue(
                headers.stream().noneMatch(text -> text.contains("رقم الشاسية")),
                "عمود رقم الشاسية: " + headers);
        Assert.assertTrue(
                headers.stream().noneMatch(text -> text.contains("اللون")),
                "عمود اللون: " + headers);
        Assert.assertTrue(
                headers.stream().noneMatch(text -> text.contains("الحالة")),
                "عمود الحالة: " + headers);
        Assert.assertTrue(
                headers.stream().anyMatch(text -> text.contains("الوحدة")),
                "عمود الوحدة: " + headers);
        Assert.assertTrue(
                headers.stream().anyMatch(text -> text.contains("الكمية")),
                "عمود الكمية: " + headers);
        BranchProfiles.selected()
                .orElseThrow()
                .verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    private void requireShowroom() {
        requirePreparedSession();
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CAR_SHOWROOM);
    }

    private List<String> visibleHeaders() {
        return driver.findElements(By.cssSelector("table thead th")).stream()
                .filter(header -> header.isDisplayed())
                .map(header -> header.getText().replaceAll("\\s+", " ").trim())
                .filter(text -> !text.isBlank())
                .toList();
    }
}

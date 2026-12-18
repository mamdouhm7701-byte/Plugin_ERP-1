/* شرح الملف: يراجع أعمدة رقم الشاسيه واللون والحالة في مستندات معرض السيارات، ويتأكد أن أمر البيع لا يعرض هذه الأعمدة. */
package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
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

    private List<String> visibleHeaders() {
        return driver.findElements(By.cssSelector("table thead th")).stream()
                .filter(header -> header.isDisplayed())
                .map(header -> header.getText().replaceAll("\\s+", " ").trim())
                .filter(text -> !text.isBlank())
                .toList();
    }
}

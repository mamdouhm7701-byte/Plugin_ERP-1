/* شرح الملف: يطابق بيانات الشركة القانونية ووسائل الاتصال والعنوان مع القيم المحفوظة، ويتحقق من أن تحديث الصفحة بعد تعديل غير محفوظ لا تغير بيانات الشركة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.CompanySettingsPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.UUID;

public final class CompanySettingsReadbackTest extends BaseTest {
    @DataProvider
    public Object[][] companyFields() {
        return new Object[][] {
            {"arabicName", "arabicName"},
            {"englishName", "englishName"},
            {"adress", "address"},
            {"email", "email"},
            {"phone1", "phone1"},
            {"phone2", "phone2"},
            {"fax", "fax"},
            {"taxNumber", "taxNumber"},
            {"commercialRegisterNumber", "commercialRegisterNumber"},
            {"country", "country"},
            {"city", "city"},
            {"neighborhood", "neighborhood"},
            {"streetName", "streetName"},
            {"buildingNumber", "buildingNumber"},
            {"postalCode", "postalCode"},
            {"businessType", "businessType"}
        };
    }

    @Test(dataProvider = "companyFields")
    @io.qameta.allure.Story("إعدادات الشركة تعرض البيانات المحفوظة تحت حقولها الصحيحة")
    public void eachCompanyFieldMatchesItsSavedValue(String field, String storedKey) {
        var page = new CompanySettingsPage(driver);
        page.open();
        Map<?, ?> saved = page.saved();
        Assert.assertTrue(
                saved.containsKey(storedKey), "Company response omitted field " + storedKey);
        page.awaitDisplayedField(field, saved.get(storedKey));
    }

    @Test
    @io.qameta.allure.Story("تحديث الصفحة بعد تعديل اسم الشركة دون حفظ يعيد القيمة الأصلية")
    public void reloadingUnsavedCompanyNamePreservesStoredIdentity() {
        var page = new CompanySettingsPage(driver);
        page.open();
        Map<?, ?> before = page.saved();
        Assert.assertNotNull(before.get("id"), "Company identity is unavailable");
        Assert.assertTrue(before.containsKey("englishName"), "Company English name is unavailable");
        page.awaitDisplayedField("englishName", before.get("englishName"));
        page.editEnglishNameWithoutSaving("QA-UNSAVED-" + UUID.randomUUID());
        page.reloadWithoutSaving();
        page.open();
        Map<?, ?> after = page.saved();
        Assert.assertEquals(after.get("id"), before.get("id"));
        Assert.assertEquals(after.get("englishName"), before.get("englishName"));
        page.awaitDisplayedField("englishName", before.get("englishName"));
    }
}

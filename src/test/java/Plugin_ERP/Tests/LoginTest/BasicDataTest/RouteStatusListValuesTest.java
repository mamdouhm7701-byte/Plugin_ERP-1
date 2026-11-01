/* شرح الملف: حالتان مستقلتان لمطابقة نوع المستند في استعراض حالات خط السير: فاتورة أو تحصيل. يحفظ حالة باسم خاص بالتجربة ثم يراجع كودها واسمها ونوع مستندها في الصف الصحيح. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.BasicData.RoutLine;

import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

public final class RouteStatusListValuesTest extends BasicDataScenarioTest {
    @DataProvider
    public Object[][] documentTypes() {
        return new Object[][] {{"فاتورة"}, {"تحصيل"}};
    }

    @Test(dataProvider = "documentTypes")
    public void listShowsSavedDocumentTypeForExactOwnedStatus(String documentType) {
        Allure.parameter("نوع المستند", documentType);
        var page = new RoutLine(driver);
        page.NavigationHelper(Pages.ROUTELINESTATUES);
        String name = ownedName("AgentItinerariesStatus", "list-type");
        Allure.step("حفظ حالة خط سير باسم " + name + " ونوع مستند " + documentType);
        page.ClickNew();
        page.AddArabicName(name);
        page.SelectRadiBouton(documentType);
        page.AddNoteForDealer(name);
        page.SetRouteLocation(false);
        basicData().installCapture();
        page.ClickSaveButton();
        var record = basicData().awaitSaved("AgentItinerariesStatus", name);
        var stored = basicData().read(record);
        var savedType = new java.util.LinkedHashMap<String, Object>();
        savedType.put("documentKind", stored.get("documentKind"));
        savedType.put("code", stored.get("code"));
        savedType.put("chosenDocumentType", documentType);
        Assert.assertEquals(
                stored.get("documentKind"),
                documentType.equals("فاتورة") ? "Invoice" : "Collection",
                "نوع المستند المحفوظ يطابق الاختيار من الشاشة");
        Allure.addAttachment(
                "نوع مستند حالة خط السير المحفوظ",
                "application/json",
                org.json.simple.JSONValue.toJSONString(savedType),
                ".json");
        Assert.assertEquals(stored.get("arabicName"), name, "اسم الحالة محفوظ");
        Assert.assertNotNull(stored.get("code"), "الكود المحفوظ للحالة");
        Allure.step(
                "مطابقة الكود "
                        + stored.get("code")
                        + " والاسم "
                        + name
                        + " ونوع المستند "
                        + documentType
                        + " في صف الاستعراض");
        var row = page.displayedDealerRow("حالة خط السير", name);
        Assert.assertEquals(
                row.get("الكود"), stored.get("code").toString(), "الكود الظاهر في الاستعراض");
        Assert.assertEquals(row.get("حالة خط السير"), name, "اسم الحالة الظاهر");
        Assert.assertEquals(
                row.get("نوع المستند"),
                documentType,
                "نوع المستند في الاستعراض يطابق الاختيار المحفوظ");
    }
}

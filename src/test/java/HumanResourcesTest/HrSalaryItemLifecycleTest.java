/* شرح الملف: يراجع نوعي بنود الراتب وأربع طبائع لكل نوع، كل إضافة وتعديل ورفض حالة مستقلة ببيانات تجربة وتجهيز وتنظيف منفصلين. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Story;
import java.util.*;
import org.testng.annotations.*;

public final class HrSalaryItemLifecycleTest extends HrCaseTest {
    @DataProvider
    public Object[][] combinations() {
        List<Object[]> rows = new ArrayList<>();
        for (var type : Map.of("earning", "إستحقاقات", "deduction", "إستقطاعات").entrySet())
            for (var nature :
                    Map.of(
                                    "percentage",
                                    "نسبة مئوية",
                                    "value",
                                    "قيمة",
                                    "days",
                                    "أيام",
                                    "hours",
                                    "ساعات")
                            .entrySet())
                rows.add(
                        new Object[] {
                            type.getKey(), type.getValue(), nature.getKey(), nature.getValue()
                        });
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "combinations")
    @Story("إضافة بند راتب بالنوع والطبيعة المختارين")
    public void createsSalaryItemWithChosenTypeAndNature(
            String type, String typeLabel, String nature, String natureLabel) throws Exception {
        String name = data.expectMaster(HrMasterScreen.SALARY_ITEMS);
        var page = new HrMasterPage(driver);
        page.open(HrMasterScreen.SALARY_ITEMS);
        page.create();
        page.input("arabicName", name);
        page.input("englishName", name + "-en");
        new HrSalaryItemPage(driver).configure(typeLabel, natureLabel);
        page.save();
        var saved = page.awaitRecord(HrMasterScreen.SALARY_ITEMS, name);
        org.testng.Assert.assertEquals(saved.get("itemType"), type);
        org.testng.Assert.assertEquals(saved.get("nature"), nature);
    }

    @Test(dataProvider = "combinations")
    @Story("تعديل نوع وطبيعة بند راتب يحفظ الاختيارات الجديدة")
    public void updatesSalaryItemTypeAndNature(
            String type, String typeLabel, String nature, String natureLabel) throws Exception {
        var saved =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of(
                                "itemType",
                                type.equals("earning") ? "deduction" : "earning",
                                "nature",
                                nature.equals("value") ? "days" : "value"));
        var page = new HrMasterPage(driver);
        page.open(HrMasterScreen.SALARY_ITEMS);
        page.edit(saved.name());
        new HrSalaryItemPage(driver).configure(typeLabel, natureLabel);
        page.save();
        var actual = page.record(HrMasterScreen.SALARY_ITEMS, saved.name());
        org.testng.Assert.assertEquals(actual.get("id"), saved.id());
        org.testng.Assert.assertEquals(actual.get("itemType"), type);
        org.testng.Assert.assertEquals(actual.get("nature"), nature);
    }

    @Test
    @Story("رفض بند راتب بدون نوع")
    public void rejectsMissingItemType() throws Exception {
        String name = data.expectMaster(HrMasterScreen.SALARY_ITEMS);
        var page = new HrMasterPage(driver);
        page.open(HrMasterScreen.SALARY_ITEMS);
        page.create();
        page.input("arabicName", name);
        new HrSalaryItemPage(driver).nature("قيمة");
        page.attemptSave();
        org.testng.Assert.assertTrue(new HrSalaryItemPage(driver).validationAt("type"));
        org.testng.Assert.assertNull(data.find(HrMasterScreen.SALARY_ITEMS.endpoint, name));
    }

    @Test
    @Story("رفض بند راتب بدون طبيعة")
    public void rejectsMissingItemNature() throws Exception {
        String name = data.expectMaster(HrMasterScreen.SALARY_ITEMS);
        var page = new HrMasterPage(driver);
        page.open(HrMasterScreen.SALARY_ITEMS);
        page.create();
        page.input("arabicName", name);
        new HrSalaryItemPage(driver).type("إستحقاقات");
        page.attemptSave();
        org.testng.Assert.assertTrue(new HrSalaryItemPage(driver).validationAt("nature"));
        org.testng.Assert.assertNull(data.find(HrMasterScreen.SALARY_ITEMS.endpoint, name));
    }
}

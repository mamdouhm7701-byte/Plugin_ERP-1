/* شرح الملف: يراجع الاسم الإنجليزي الاختياري وتعديله وتعديل كود التعريف في كل شاشة تعريف HR، كل تغيير حالة مستقلة على سجل تجربة فقط. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMasterFieldsTest extends HrCaseTest {
    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(HrMasterScreen.values())
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    private HrTestData.Record fixture(HrMasterScreen screen) throws Exception {
        return data.master(
                screen,
                screen == HrMasterScreen.SALARY_ITEMS
                        ? Map.of("itemType", "earning", "nature", "value")
                        : Map.of());
    }

    @Test(dataProvider = "screens")
    public void createsDefinitionWithoutEnglishName(HrMasterScreen screen) throws Exception {
        String name = data.expectMaster(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.create();
        page.input("arabicName", name);
        page.input("englishName", "");
        if (screen == HrMasterScreen.SALARY_ITEMS)
            new HrSalaryItemPage(driver).configure("إستحقاقات", "قيمة");
        page.save();
        var saved = page.awaitRecord(screen, name);
        Assert.assertEquals(saved.get("arabicName"), name);
    }

    @Test(dataProvider = "screens")
    public void updatesDefinitionEnglishName(HrMasterScreen screen) throws Exception {
        var record = fixture(screen);
        String expected = data.name("english-edited");
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.edit(record.name());
        page.input("englishName", expected);
        page.save();
        Assert.assertEquals(
                page.record(screen, record.name()).get("englishName"),
                expected,
                "الاسم الإنجليزي لم يحفظ بعد التعديل");
    }

    @DataProvider
    public Object[][] editableCodeScreens() {
        return Arrays.stream(HrMasterScreen.values())
                .filter(s -> s != HrMasterScreen.NATIONALITIES && s != HrMasterScreen.SALARY_ITEMS)
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] automaticCodeScreens() {
        return new Object[][] {{HrMasterScreen.NATIONALITIES}, {HrMasterScreen.SALARY_ITEMS}};
    }

    @Test(dataProvider = "automaticCodeScreens")
    public void automaticDefinitionCodeIsReadOnly(HrMasterScreen screen) throws Exception {
        var record = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.edit(record.name());
        Assert.assertTrue(page.readOnly("code"), "الكود التلقائي يجب أن يكون للعرض فقط");
        Assert.assertEquals(
                page.value("code"), record.code(), "الكود المعروض لا يطابق التعريف المحفوظ");
    }

    @Test(dataProvider = "editableCodeScreens")
    public void updatesDefinitionCode(HrMasterScreen screen) throws Exception {
        var record = fixture(screen);
        var page = new HrMasterPage(driver);
        var used =
                page.records(screen).stream()
                        .map(r -> Objects.toString(r.get("code")))
                        .collect(java.util.stream.Collectors.toSet());
        int available = 100000;
        while (used.contains(Integer.toString(available))) available++;
        String expected = Integer.toString(available);
        page.open(screen);
        page.edit(record.name());
        page.input("code", expected);
        page.save();
        Assert.assertEquals(
                Objects.toString(page.record(screen, record.name()).get("code")),
                expected,
                "كود التعريف لم يحفظ بعد التعديل");
    }
}

/* شرح الملف: كل سلوك في تعريفات HR حالة مستقلة: إضافة وقراءة وتعديل وحذف وإلغاء حذف ورفض الاسم الفارغ والبحث. بيانات البداية والتنظيف عبر خدمة البرنامج ولا تعتمد حالة على نتيجة حالة أخرى. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMasterLifecycleTest extends HrCaseTest {
    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(HrMasterScreen.values())
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    private void configure(HrMasterScreen screen) {
        if (screen == HrMasterScreen.SALARY_ITEMS)
            new HrSalaryItemPage(driver).configure("إستحقاقات", "قيمة");
    }

    private HrTestData.Record fixture(HrMasterScreen screen) throws Exception {
        return data.master(
                screen,
                screen == HrMasterScreen.SALARY_ITEMS
                        ? Map.of(
                                "itemType",
                                "earning",
                                "nature",
                                "value",
                                "notes",
                                data.name("notes"))
                        : Map.of("notes", data.name("notes")));
    }

    @Test(dataProvider = "screens")
    @Story("إضافة تعريف HR جديد")
    public void createsDefinition(HrMasterScreen screen) throws Exception {
        String name = data.expectMaster(screen);
        var page = new HrMasterPage(driver);
        Allure.step("فتح " + screen.title + " وإضافة سجل اسمه " + name);
        page.open(screen);
        page.create();
        page.input("arabicName", name);
        page.input("englishName", name + "-en");
        page.notes(data.name("notes"));
        configure(screen);
        page.save();
        var saved = page.awaitRecord(screen, name);
        Assert.assertEquals(saved.get("arabicName"), name);
        Assert.assertEquals(saved.get("englishName"), name + "-en");
        Assert.assertEquals(saved.get("notes"), data.name("notes"));
        Assert.assertNotNull(saved.get("id"));
        Assert.assertFalse(Objects.toString(saved.get("code"), "").isBlank());
    }

    @Test(dataProvider = "screens")
    @Story("بيانات التعريف تظهر صحيحة في الاستعراض")
    public void displaysDefinitionValues(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        Allure.step("مراجعة اسم " + saved.name() + " وكوده " + saved.code() + " تحت العمود الصحيح");
        var row = page.displayed(saved.name());
        TestSupport.DisplayedRowAssertions.text(row, saved.name(), "الاسم");
        TestSupport.DisplayedRowAssertions.text(row, saved.code(), "الكود");
        TestSupport.DisplayedRowAssertions.text(
                row, data.name("notes"), new HrTablePage(driver).label("notes"));
        if (screen == HrMasterScreen.SALARY_ITEMS) {
            TestSupport.DisplayedRowAssertions.text(
                    row, "إستحقاقات", new HrTablePage(driver).label("type"));
            TestSupport.DisplayedRowAssertions.text(
                    row, "قيمة", new HrTablePage(driver).label("nature"));
            HrListAssertions.everyColumn(driver, row, "code", "name", "type", "nature", "notes");
        } else HrListAssertions.everyColumn(driver, row, "code", "name", "notes");
    }

    @Test(dataProvider = "screens")
    @Story("إعادة فتح التعريف تعرض البيانات المحفوظة")
    public void reopensDefinitionValues(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.edit(saved.name());
        Assert.assertEquals(page.value("arabicName"), saved.name());
        Assert.assertEquals(page.value("englishName"), saved.name() + "-en");
        Assert.assertEquals(page.notes(), data.name("notes"));
    }

    @Test(dataProvider = "screens")
    @Story("تعديل ملاحظات التعريف يحفظ النص الجديد")
    public void updatesDefinitionNotes(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.edit(saved.name());
        String updated = data.name("changed-notes");
        page.notes(updated);
        page.save();
        var actual =
                new org.openqa.selenium.support.ui.WebDriverWait(
                                driver, java.time.Duration.ofSeconds(20))
                        .withMessage("Updated definition notes were not persisted")
                        .until(
                                d -> {
                                    var record = page.record(screen, saved.name());
                                    return record != null && updated.equals(record.get("notes"))
                                            ? record
                                            : null;
                                });
        Assert.assertEquals(actual.get("id"), saved.id());
        Assert.assertEquals(actual.get("notes"), updated);
    }

    @Test(dataProvider = "screens")
    @Story("تعديل اسم تعريف HR يحفظ نفس السجل")
    public void updatesDefinition(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        String updated = saved.name() + "-edited";
        data.renamed(saved, updated);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.edit(saved.name());
        Allure.step("تعديل اسم السجل إلى " + updated + " وحفظه");
        page.input("arabicName", updated);
        page.input("englishName", updated + "-en");
        page.save();
        var actual = page.awaitRecord(screen, updated);
        Assert.assertEquals(actual.get("id"), saved.id());
        Assert.assertEquals(actual.get("code"), saved.values().get("code"));
        Assert.assertEquals(actual.get("englishName"), updated + "-en");
    }

    @Test(dataProvider = "screens")
    @Story("حذف تعريف HR غير مستخدم")
    public void deletesUnusedDefinition(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        Allure.step("حذف سجل " + saved.name() + " وتأكيد الحذف");
        page.delete(saved.name());
        page.awaitDeleted(screen, saved.name());
        Assert.assertNull(page.record(screen, saved.name()));
    }

    @Test(dataProvider = "screens")
    @Story("إلغاء حذف التعريف يحتفظ به")
    public void cancelDeleteKeepsDefinition(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.requestDelete(saved.name());
        Allure.step("اختيار إلغاء في رسالة تأكيد الحذف");
        new HrTablePage(driver).cancelDelete();
        Assert.assertEquals(page.record(screen, saved.name()).get("id"), saved.id());
    }

    @Test(dataProvider = "screens")
    @Story("رفض تعريف HR بلا اسم عربي")
    public void missingArabicNameCannotCreateDefinition(HrMasterScreen screen) throws Exception {
        String marker = data.expectMaster(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.create();
        page.input("englishName", marker);
        configure(screen);
        page.attemptSave();
        Assert.assertTrue(page.nameRejected(), "يجب توضيح أن الاسم العربي مطلوب");
        Assert.assertNull(data.find(screen.endpoint, marker), "لا يجب حفظ تعريف بلا اسم عربي");
    }

    @Test(dataProvider = "screens")
    @Story("البحث عن تعريف بالاسم العربي")
    public void searchesByArabicName(HrMasterScreen screen) throws Exception {
        search(screen, "arabicName");
    }

    @Test(dataProvider = "screens")
    @Story("البحث عن تعريف بالاسم الإنجليزي")
    public void searchesByEnglishName(HrMasterScreen screen) throws Exception {
        search(screen, "englishName");
    }

    @Test(dataProvider = "screens")
    @Story("البحث عن تعريف بالكود")
    public void searchesByCode(HrMasterScreen screen) throws Exception {
        search(screen, "code");
    }

    private void search(HrMasterScreen screen, String field) throws Exception {
        var saved = fixture(screen);
        new HrMasterPage(driver).open(screen);
        var table = new HrTablePage(driver);
        String query = Objects.toString(saved.values().get(field));
        Allure.step("البحث بالقيمة " + query);
        pageReady(screen, saved.name());
        table.search(query);
        if (field.equals("code")) {
            var rows = table.awaitContainsName(saved.name());
            var own =
                    rows.stream()
                            .filter(r -> r.containsValue(saved.name()))
                            .findFirst()
                            .orElseThrow();
            TestSupport.DisplayedRowAssertions.text(own, saved.code(), "الكود");
        } else Assert.assertEquals(table.awaitName(saved.name()).size(), 1);
    }

    private void pageReady(HrMasterScreen screen, String name) {
        new HrMasterPage(driver).displayed(name);
    }

    @Test(dataProvider = "screens")
    @Story("البحث بقيمة غير موجودة لا يعرض سجلات")
    public void unmatchedSearchIsEmpty(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        new HrMasterPage(driver).open(screen);
        pageReady(screen, saved.name());
        var table = new HrTablePage(driver);
        pageReady(screen, saved.name());
        table.search(data.name("not-found"));
        table.awaitEmpty();
        Assert.assertTrue(table.rows().isEmpty());
    }

    @Test(dataProvider = "screens")
    @Story("مسح البحث يعيد التعريف إلى الاستعراض")
    public void clearingSearchRestoresDefinition(HrMasterScreen screen) throws Exception {
        var saved = fixture(screen);
        new HrMasterPage(driver).open(screen);
        var table = new HrTablePage(driver);
        pageReady(screen, saved.name());
        table.search(data.name("not-found"));
        table.awaitEmpty();
        table.search("");
        Assert.assertNotNull(new HrMasterPage(driver).displayed(saved.name()));
    }
}

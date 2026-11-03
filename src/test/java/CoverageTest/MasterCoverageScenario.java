/* شرح الملف: يجمع خطوات مراجعة مجموعات الحسابات ودليل الحسابات ومراكز التكلفة والطاولات: تجهيز سجل خاص بالتجربة، فتح نموذج الإضافة والتعديل، فحص الحقول المطلوبة والملاحظات، وإلغاء الحذف أو تأكيده مع التأكد من بقاء سجل آخر دون تغيير. كل مراجعة تُنفّذ كحالة مستقلة، وتُنظّف بيانات التجربة بعد المجموعة. */
package CoverageTest;

import static TestSupport.BasicDataFixtures.fields;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Story;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.*;

public abstract class MasterCoverageScenario extends BasicDataScenarioTest {
    protected abstract String endpoint();

    protected abstract String route();

    protected abstract String title();

    private ScreenPage page;
    private String code;

    private boolean table() {
        return endpoint().equals("Tables");
    }

    private boolean tree() {
        return Set.of("Accounts", "CostCenters").contains(endpoint());
    }

    private String newCode() {
        return Integer.toString(
                java.util.concurrent.ThreadLocalRandom.current().nextInt(7000000, 9999999));
    }

    private Map<String, Object> seedValues() {
        return table()
                ? fields("code", newCode(), "chairsCount", 4)
                : tree()
                        ? fields(
                                "code",
                                newCode(),
                                "type",
                                "Main",
                                "nature",
                                "Debit",
                                "finalAccountType",
                                "Budget",
                                "level",
                                1,
                                "previousBalances",
                                List.of(),
                                "prevDebit",
                                0,
                                "prevCredit",
                                0,
                                "isDistributable",
                                false,
                                "isSharedBetweenBranches",
                                false)
                        : fields();
    }

    private BasicDataFixtures.Record seed() {
        return basicData().fixture("master-" + endpoint(), endpoint(), seedValues());
    }

    private void open() {
        page = new ScreenPage(driver);
        page.open(route(), title());
        basicData().installCapture();
    }

    private void newForm() {
        if (tree()) {
            var parent = seed();
            open();
            page.treeNode(parent.id(), parent.name());
            page.click("جديد");
            page.choose("الحساب الرئيسى", parent.name());
            page.choose("نوع الحساب", "فرعي");
            if (endpoint().equals("Accounts")) {
                page.choose("طبيعة الحساب", "مدين");
                page.choose("تأثير الحساب", "ميزانيه");
            }
        } else {
            open();
            page.click("جديد");
        }
        code = newCode();
    }

    protected void fillAdditionalFields(ScreenPage page) {}

    protected void verifyAdditionalStoredFields(Map<String, Object> stored) {}

    protected void abandonForm(ScreenPage page) {
        if (tree()) open();
        else page.closeModal();
    }

    protected void performRowAction(ScreenPage page, String text, String action) {
        page.rowAction(text, action);
    }

    private void fill(String marker) {
        if (table()) {
            page.field("Table Number", code);
            page.field("Chairs Count", "4");
        } else {
            if (tree()) page.type(By.id(endpoint().equals("Accounts") ? "accCode" : "code"), code);
            page.field("arabicName", marker);
            page.field("englishName", "English " + marker);
        }
        page.notes(marker);
        fillAdditionalFields(page);
    }

    private BasicDataFixtures.Record create() {
        newForm();
        String marker = ownedName(endpoint(), "create");
        fill(marker);
        page.click("حفظ");
        var saved = basicData().awaitSaved(endpoint(), marker);
        var stored = basicData().read(saved);
        io.qameta.allure.Allure.addAttachment(
                "Master save and readback",
                "application/json",
                new org.json.JSONObject(
                                fields("sent", saved.values(), "id", saved.id(), "stored", stored))
                        .toString(),
                ".json");
        Assert.assertNotNull(stored, "Saved master must be readable by its captured ID");
        verifyAdditionalStoredFields(stored);
        // Some master detail DTOs omit notes; the separate reopen contract verifies UI persistence.
        if (stored.containsKey("notes")) Assert.assertEquals(stored.get("notes"), marker);
        if (table()) {
            Assert.assertEquals(stored.get("code").toString(), code);
            Assert.assertEquals(stored.get("chairsCount").toString(), "4");
        } else {
            Assert.assertEquals(stored.get("arabicName"), marker);
            Assert.assertEquals(stored.get("englishName"), "English " + marker);
            if (tree()) Assert.assertEquals(stored.get("type"), "Sub");
        }
        page.dismissSuccess();
        return saved;
    }

    private void edit(BasicDataFixtures.Record record) {
        open();
        if (tree()) selectTreeRecord(record);
        else
            performRowAction(
                    page,
                    table() ? basicData().read(record).get("code").toString() : record.name(),
                    "edit");
        if (!table())
            new WebDriverWait(driver, Duration.ofSeconds(20))
                    .until(
                            d ->
                                    record.name()
                                            .equals(
                                                    page.value(
                                                            By.cssSelector(
                                                                    "input[name='arabicName']"))));
        page.settled();
    }

    private void selectTreeRecord(BasicDataFixtures.Record record) {
        // Child rows are created lazily when the owned root is expanded.
        page.expandTreeNode(seed().id());
        page.treeNode(record.id(), record.name());
    }

    @Test
    @Story("إنشاء سجل من الشاشة ومطابقة البيانات المحفوظة")
    public void createsAndReadsBackExactOwnedRecord() {
        var record = create();
        if (tree()) {
            open();
            selectTreeRecord(record);
            Assert.assertTrue(
                    page.visibleElement(page.treeLabel(record.id()))
                            .getText()
                            .contains(record.name()),
                    "Tree label differs from saved master name");
        }
    }

    @Test
    @Story("الملاحظات المحفوظة تبقى عند إعادة فتح السجل")
    public void savedNotesSurviveReopening() {
        var record = create();
        edit(record);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(15))
                    .withMessage("ملاحظات السجل لم تظهر بعد إعادة فتحه")
                    .until(d -> record.name().equals(page.value(By.cssSelector("textarea"))));
        } catch (org.openqa.selenium.TimeoutException missingNotes) {
            Object beforeRead =
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver,
                            """
                            const visible=e=>e.getClientRects().length&&getComputedStyle(e).visibility!=='hidden';
                            return {inputs:[...document.querySelectorAll('input[name="arabicName"],input[name="englishName"],input#code,input#accCode,textarea')]
                              .filter(visible).map(e=>({name:e.name,id:e.id,value:e.value})),
                              loadingElements:[...document.querySelectorAll('[class*="loading"],[class*="spinner"],.b-overlay')]
                                .filter(visible).map(e=>({id:e.id,classes:e.className})).slice(0,20)};
                            """);
            io.qameta.allure.Allure.addAttachment(
                    "نموذج السجل قبل قراءة التشخيص",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(beforeRead),
                    ".json");
            var stored = basicData().read(record);
            if (endpoint().equals("CostCenters")
                    && record.name().equals(stored.get("arabicName"))
                    && stored.get("code").toString().equals(page.value(By.id("code")))
                    && page.value(By.cssSelector("textarea")).isBlank()) {
                throw new AssertionError(
                        "ملاحظات مركز التكلفة فارغة بعد إعادة فتح نفس الكود رغم إرسالها في طلب"
                                + " الحفظ",
                        missingNotes);
            }
            if (endpoint().equals("Accounts")
                    && record.name().equals(record.values().get("notes"))
                    && record.name().equals(stored.get("arabicName"))
                    && stored.get("code").toString().equals(page.value(By.id("accCode")))
                    && page.value(By.cssSelector("textarea")).isBlank()) {
                throw new AssertionError(
                        "ملاحظات الحساب فارغة بعد إعادة فتح نفس الكود رغم إرسالها في طلب الحفظ",
                        missingNotes);
            }
            throw missingNotes;
        }
        Assert.assertEquals(
                page.value(By.cssSelector("textarea")),
                record.name(),
                "ملاحظات السجل بعد إعادة الفتح تطابق ما أدخلته الحالة");
    }

    @Test
    @Story("تعديل السجل يحافظ على هويته ويحفظ التغيير")
    public void editsOwnedRecordWithoutCreatingAnother() {
        var record = create();
        edit(record);
        if (table()) page.field("Chairs Count", "7");
        else page.field("englishName", "Updated " + record.name());
        page.click("حفظ");
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .until(
                        d -> {
                            var stored = basicData().read(record);
                            return table()
                                    ? stored.get("chairsCount").toString().equals("7")
                                    : ("Updated " + record.name())
                                            .equals(stored.get("englishName"));
                        });
        Assert.assertEquals(basicData().read(record).get("id"), record.id());
    }

    @Test
    @Story("رفض الحقول المطلوبة دون حفظ سجل")
    public void missingRequiredFieldCannotPersist() {
        newForm();
        String marker = ownedName(endpoint(), "required");
        fill(marker);
        if (table()) page.field("Chairs Count", "");
        else page.field("arabicName", "");
        var save = page.visibleElement(page.button("حفظ"));
        if (save.isEnabled()) {
            page.click("حفظ");
            Assert.assertTrue(page.validationVisible(), "Required-field feedback must be visible");
        } else Assert.assertFalse(save.isEnabled(), "Invalid tree account must not be savable");
        Assert.assertNull(basicData().captured(endpoint(), marker), "Invalid master was persisted");
    }

    @Test
    @Story("إلغاء الإنشاء لا يحفظ السجل")
    public void abandoningFormDoesNotSave() {
        newForm();
        String marker = ownedName(endpoint(), "abandon");
        fill(marker);
        abandonForm(page);
        Assert.assertNull(basicData().captured(endpoint(), marker));
    }

    protected void cancelOwnedEditWithoutSaving() {
        var record = create();
        var before = basicData().read(record);
        edit(record);
        page.field("englishName", "UNSAVED " + record.name());
        abandonForm(page);
        var after = basicData().read(record);
        Assert.assertNotNull(after, "إلغاء التعديل لا يحذف السجل");
        for (String field :
                List.of(
                        "id",
                        "code",
                        "arabicName",
                        "englishName",
                        "notes",
                        "carType",
                        "plateNumber",
                        "formExpireDate",
                        "insuranceExpireDate",
                        "identityNumber",
                        "type"))
            if (before.containsKey(field))
                Assert.assertEquals(
                        after.get(field),
                        before.get(field),
                        "إلغاء التعديل يحتفظ بالقيمة الأصلية: " + field);
    }

    private void requestOwnDeletion(BasicDataFixtures.Record record) {
        open();
        if (tree()) {
            selectTreeRecord(record);
            page.click("حذف");
        } else
            performRowAction(
                    page,
                    table() ? basicData().read(record).get("code").toString() : record.name(),
                    "delete");
    }

    @Test
    @Story("إلغاء الحذف يحتفظ بالسجل المملوك للتجربة")
    public void cancelDeletionKeepsOwnedRecord() {
        var record = create();
        requestOwnDeletion(record);
        page.confirm(false);
        var stored = basicData().read(record);
        Assert.assertNotNull(stored, "السجل يبقى بعد إلغاء الحذف");
        Assert.assertEquals(stored.get("id"), record.id(), "إلغاء الحذف يحافظ على نفس السجل");
    }

    @Test
    @Story("تأكيد الحذف يحذف السجل المملوك للتجربة")
    public void confirmDeletionRemovesOwnedRecord() {
        var record = create();
        var control = create();
        var controlBefore = basicData().read(control);
        Assert.assertNotEquals(
                record.id(), control.id(), "السجل المطلوب حذفه مستقل عن سجل المقارنة");
        requestOwnDeletion(record);
        page.confirm(true);
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .until(d -> basicData().read(record) == null);
        var controlAfter = basicData().read(control);
        Assert.assertNotNull(controlAfter, "سجل المقارنة يبقى بعد حذف السجل المطلوب");
        for (String field :
                List.of(
                        "id",
                        "code",
                        "arabicName",
                        "englishName",
                        "notes",
                        "chairsCount",
                        "parentId",
                        "type"))
            if (controlBefore.containsKey(field))
                Assert.assertEquals(
                        controlAfter.get(field),
                        controlBefore.get(field),
                        "حذف السجل المطلوب لا يغير " + field + " في سجل المقارنة");
    }
}

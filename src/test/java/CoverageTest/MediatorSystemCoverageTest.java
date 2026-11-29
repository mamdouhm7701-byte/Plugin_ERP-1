package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.MediatorSystemPage;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Story;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class MediatorSystemCoverageTest extends BasicDataScenarioTest {
    private static final String ENDPOINT = "MediatorSystems";

    @DataProvider
    public Object[][] mediatorTypes() {
        return new Object[][] {{"Customers"}, {"Suppliers"}};
    }

    private BasicDataFixtures.Record create(String type) {
        var page = new MediatorSystemPage(driver);
        page.newForm();
        String marker = ownedName(ENDPOINT, "create");
        page.fill(marker, type);
        page.saveForm();
        var record = basicData().awaitSaved(ENDPOINT, marker);
        assertStored(record, marker, type);
        page.dismissSuccess();
        return record;
    }

    private void assertStored(BasicDataFixtures.Record record, String marker, String type) {
        var stored = basicData().read(record);
        Assert.assertNotNull(stored);
        Assert.assertEquals(stored.get("id"), record.id());
        Assert.assertEquals(stored.get("arabicName"), marker);
        Assert.assertEquals(stored.get("englishName"), "English " + marker);
        Assert.assertEquals(stored.get("notes"), marker);
        Assert.assertEquals(stored.get("mediatorAgreementNature"), "Agreement " + marker);
        Assert.assertEquals(stored.get("mediatorType"), type);
    }

    @Test(dataProvider = "mediatorTypes")
    @Story("إنشاء وسيط للعملاء أو الموردين وحفظ اسميه ونوعه والملاحظات وطبيعة الاتفاق")
    public void createsAndReopensBothMediatorTypesWithExactDetails(String type) {
        var record = create(type);
        var page = new MediatorSystemPage(driver);
        page.edit(record.name());
        Assert.assertTrue(page.codeReadOnly());
        Assert.assertTrue(page.typeSelected(type));
        Assert.assertEquals(
                page.formValue("code"), basicData().read(record).get("code").toString());
        Assert.assertEquals(page.formValue("arabicName"), record.name());
        Assert.assertEquals(page.formValue("englishName"), "English " + record.name());
        Assert.assertEquals(page.formValue("notes"), record.name());
        Assert.assertEquals(
                page.formValue("mediatorAgreementNature"), "Agreement " + record.name());
        assertStored(record, record.name(), type);
    }

    @Test
    @Story("تعديل بيانات الوسيط ونوعه يحتفظ بنفس هوية السجل")
    public void editsOwnedMediatorWithoutCreatingAnotherRecord() {
        var record = create("Customers");
        var page = new MediatorSystemPage(driver);
        page.edit(record.name());
        // Keep the ownership marker in the Arabic name; update every other editable detail.
        page.field("englishName", "Updated " + record.name());
        page.field("notes", "Updated " + record.name());
        page.field("mediatorAgreementNature", "Updated agreement " + record.name());
        page.chooseType("Suppliers");
        page.saveForm();
        basicData().awaitUiSettled();
        var stored = basicData().read(record);
        Assert.assertEquals(stored.get("id"), record.id());
        Assert.assertEquals(stored.get("arabicName"), record.name());
        Assert.assertEquals(stored.get("englishName"), "Updated " + record.name());
        Assert.assertEquals(stored.get("notes"), "Updated " + record.name());
        Assert.assertEquals(
                stored.get("mediatorAgreementNature"), "Updated agreement " + record.name());
        Assert.assertEquals(stored.get("mediatorType"), "Suppliers");
    }

    @DataProvider
    public Object[][] requiredFields() {
        return new Object[][] {{"arabicName"}, {"mediatorType"}};
    }

    @Test(dataProvider = "requiredFields")
    @Story("رفض حفظ الوسيط عند غياب الاسم العربي أو نوع الوسيط")
    public void missingRequiredFieldCannotPersist(String missing) {
        var page = new MediatorSystemPage(driver);
        page.newForm();
        String marker = ownedName(ENDPOINT, "required");
        page.fill(marker, "Customers");
        if (missing.equals("mediatorType")) page.clearType();
        else page.field("arabicName", "");
        page.saveForm();
        Assert.assertTrue(page.validationVisible(), "Required-field feedback must be visible");
        Assert.assertNull(basicData().captured(ENDPOINT, marker), "Invalid mediator persisted");
    }

    @Test
    @Story("مغادرة إنشاء الوسيط دون حفظ لا تنشئ سجلًا")
    public void abandoningFormDoesNotSaveMediator() {
        var page = new MediatorSystemPage(driver);
        page.newForm();
        String marker = ownedName(ENDPOINT, "abandon");
        page.fill(marker, "Customers");
        page.openList();
        Assert.assertNull(basicData().captured(ENDPOINT, marker));
    }

    private void sameDetails(Map<String, Object> before, Map<String, Object> after) {
        Assert.assertNotNull(after);
        for (String field :
                List.of(
                        "id",
                        "code",
                        "arabicName",
                        "englishName",
                        "notes",
                        "mediatorType",
                        "mediatorAgreementNature"))
            Assert.assertEquals(
                    after.get(field), before.get(field), "Saved mediator changed: " + field);
    }

    @Test
    @Story("إلغاء تعديل الوسيط يحتفظ بنوعه واسميه وملاحظاته وطبيعة الاتفاق")
    public void abandoningEditKeepsAllSavedMediatorDetails() {
        var record = create("Suppliers");
        var before = basicData().read(record);
        var page = new MediatorSystemPage(driver);
        page.edit(record.name());
        page.field("englishName", "Unsaved " + record.name());
        page.field("notes", "Unsaved " + record.name());
        page.field("mediatorAgreementNature", "Unsaved agreement");
        page.chooseType("Customers");
        page.openList();
        sameDetails(before, basicData().read(record));
    }

    @Test
    @Story("إلغاء حذف الوسيط يحافظ على نفس السجل وبياناته")
    public void cancelDeletionKeepsOwnedMediator() {
        var record = create("Customers");
        var before = basicData().read(record);
        var page = new MediatorSystemPage(driver);
        page.openList();
        page.rowAction(record.name(), "delete");
        page.confirm(false);
        sameDetails(before, basicData().read(record));
    }

    @Test
    @Story("حذف وسيط التجربة لا يحذف وسيط المقارنة أو يغير بياناته")
    public void confirmedDeletionPreservesOtherOwnedMediator() {
        var record = create("Customers");
        var control = create("Suppliers");
        var before = basicData().read(control);
        var page = new MediatorSystemPage(driver);
        page.openList();
        page.rowAction(record.name(), "delete");
        page.confirm(true);
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .until(d -> basicData().read(record) == null);
        sameDetails(before, basicData().read(control));
    }
}

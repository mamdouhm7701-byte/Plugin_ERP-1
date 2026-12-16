/* شرح الملف: يغطي تفعيل نظام البلوك على فرع خرسانة مملوك: ظهور العلم، تبديل مصدر فاتورة الخرسانة، وحقول إذن الصرف مع اشتراط العميل، ثم يعيد الإعداد. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage;
import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Story;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public final class ConcreteBlockSystemTest extends SalesScenarioTest {
    private OwnedBranchOptions options;
    private ConcreteBlockSystemPage block;
    private boolean fixturesReady;
    private Boolean originalFlag;

    @BeforeMethod(alwaysRun = true)
    public void openBlockSystemPage() {
        requirePreparedSession();
        block = new ConcreteBlockSystemPage(driver);
        page = block.documents();
    }

    private ConcreteBlockSystemPage screen() {
        requireOwnedConcreteBranch();
        if (block == null) block = new ConcreteBlockSystemPage(driver);
        return block;
    }

    @Test
    @Story("فرع الخرسانة يعرض تفعيل نظام بلوك غير مفعّل افتراضيًا")
    public void concreteBranchFormShowsUncheckedBlockSystemFlag() throws Exception {
        restoreIfEnabled();
        var screen = screen();
        Assert.assertFalse(
                screen.storedFlag(), "Owned Concrete branch should start with block system off");
        var form = screen.branchForm();
        Assert.assertEquals(form.get("activityType"), "Concrete");
        Assert.assertEquals(form.get("enableBlockSystem"), Boolean.FALSE);
        Assert.assertTrue(screen.branchCheckboxVisible(), "Block-system checkbox is missing");
        Assert.assertFalse(
                screen.branchCheckboxChecked(), "Block-system checkbox should be unchecked");
    }

    @Test
    @Story("فاتورة الخرسانة بدون نظام بلوك تعرض أذونات التسليم وتخفي أذونات الصرف")
    public void defaultConcreteInvoiceUsesDeliveryOrders() throws Exception {
        restoreIfEnabled();
        var screen = screen();
        Assert.assertFalse(screen.storedFlag());
        screen.openInvoice();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
        screen.openUnderReview();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
    }

    @Test
    @Story("تفعيل نظام البلوك يحوّل فاتورة الخرسانة وتحت الإجراء إلى أذونات الصرف")
    public void enabledBlockSystemSwitchesInvoiceSourceToExchangeOrders() throws Exception {
        enableBlockSystem();
        var screen = screen();
        Assert.assertTrue(screen.storedFlag());
        Assert.assertEquals(screen.branchForm().get("enableBlockSystem"), Boolean.TRUE);
        Assert.assertTrue(screen.branchCheckboxVisible());
        Assert.assertTrue(screen.branchCheckboxChecked());
        screen.openInvoice();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
        screen.openUnderReview();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
    }

    @Test
    @Story("إذن الصرف مع نظام البلوك يظهر العميل وحقول الخلطة ويخفي نوع البند")
    public void enabledBlockSystemShowsCustomerAndMixFieldsOnExchangeOrder() throws Exception {
        enableBlockSystem();
        var screen = screen();
        screen.openExchange();
        Assert.assertTrue(screen.fieldVisible("customer") || screen.fieldVisible("العميل"));
        Assert.assertFalse(
                screen.fieldVisible("exchangeMethods") || screen.fieldVisible("نوع البند"));
        Assert.assertTrue(screen.fieldVisible("slump"));
        Assert.assertTrue(
                screen.fieldVisible("temperature") || screen.fieldVisible("درجة الحرارة"));
        Assert.assertTrue(
                screen.fieldVisible("cementSource") || screen.fieldVisible("مصدر الاسمنت"));
        Assert.assertTrue(
                screen.fieldVisible("maximumAggregateLimit")
                        || screen.fieldVisible("الحد الاعلي للركام"));
        Assert.assertTrue(screen.fieldVisible("additionalData1"));
    }

    @Test
    @Story("حفظ إذن صرف بنظام البلوك بدون عميل يُرفض ولا يخصم المخزون")
    public void enabledBlockSystemRejectsExchangeSaveWithoutCustomer() throws Exception {
        enableBlockSystem();
        prepareOwnedItem();
        var screen = screen();
        screen.openExchange();
        page.slCapture(marker, data.store(1).id(), item.id(), "ItemTransactions-ExchangeOrder");
        page.slChoose("المخزن", data.store(1).name());
        if (page.slDocument().get("dealerId") != null) page.slClearChoice("العميل");
        add(item, "picker");
        page.slQuantity(item.name(), "1");
        page.slNotes(marker);
        screen.saveExchange();
        String alert = screen.visibleAlert();
        Assert.assertTrue(
                alert.contains(ConcreteBlockSystemPage.CUSTOMER_REQUIRED),
                "Expected customer-required rejection, got: " + alert);
        Assert.assertTrue(page.slSaves().isEmpty(), "Exchange order was saved without a customer");
        sameNumber(data.balance(item, 1), "1000");
    }

    @Test
    @Story("إعادة إيقاف نظام البلوك تعيد أذونات التسليم على فاتورة الخرسانة")
    public void restoredBlockSystemReturnsDeliveryOrderInvoiceSource() throws Exception {
        enableBlockSystem();
        restoreBlockSystem();
        var screen = screen();
        Assert.assertFalse(screen.storedFlag());
        screen.openInvoice();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
    }

    @AfterClass(alwaysRun = true)
    public void restoreOwnedBlockSystemFlag() throws Exception {
        restoreBlockSystem();
    }

    private void enableBlockSystem() throws Exception {
        requireOwnedConcreteBranch();
        if (options == null) {
            originalFlag = screen().storedFlag();
            options = new OwnedBranchOptions(driver, Map.of("enableBlockSystem", true));
        }
        Assert.assertTrue(screen().storedFlag(), "Owned branch block system was not enabled");
    }

    private void restoreBlockSystem() throws Exception {
        if (options == null) return;
        options.close();
        options = null;
        Assert.assertEquals(
                screen().storedFlag(),
                Boolean.TRUE.equals(originalFlag),
                "Owned branch block system was not restored");
    }

    private void restoreIfEnabled() throws Exception {
        if (options != null) restoreBlockSystem();
        Assert.assertFalse(
                screen().storedFlag(),
                "Block system remained enabled without an owned restoration handle");
    }

    private void prepareOwnedItem() {
        item =
                data.fixture(
                        "concrete-block-item",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        customer = data.customer();
        allowedItems.add(item.id());
        if (fixturesReady) return;
        sameNumber(data.balance(item, 1), "1000");
        fixturesReady = true;
    }

    private void requireOwnedConcreteBranch() {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(profile.expected().activityType(), ActivityType.CONCRETE);
        Assert.assertTrue(
                profile.name().matches("business-[a-f0-9]{16}"),
                "Block-system checks require a fresh Business run branch");
    }

    @Override
    protected java.util.List<SalesTestData.Record> capture() {
        return ActivityDocumentCapture.collect(
                data, page, marker, "ItemTransactions-ExchangeOrder");
    }
}

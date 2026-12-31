/* شرح الملف: يغطي تفعيل نظام البلوك على فرع خرسانة مملوك: ظهور العلم، تبديل مصدر فاتورة الخرسانة، وحقول إذن الصرف مع اشتراط العميل، ثم يعيد الإعداد. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;
import TestSupport.BasicDataFixtures;
import TestSupport.FixtureSession;
import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Story;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public final class ConcreteBlockSystemTest extends SalesScenarioTest {
    private BasicDataFixtures masters;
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
        checkPicker(false); // ERP-1468
        screen.openUnderReview();
        Assert.assertTrue(screen.buttonVisible(ConcreteBlockSystemPage.EXCHANGE_BUTTON));
        Assert.assertFalse(screen.buttonVisible(ConcreteBlockSystemPage.DELIVERY_BUTTON));
        checkPicker(true); // ERP-1789
    }

    @Test
    @Story("إذن صرف البلوك يعرض نوع البند ويحدد العملاء افتراضيًا مع حقول الخلطة")
    public void enabledBlockSystemShowsCustomerAndMixFieldsOnExchangeOrder() throws Exception {
        enableBlockSystem();
        var screen = screen();
        customer = data.customer();
        var store = data.store(1); // Created before the form loads its warehouse list.
        screen.openExchange();
        screen.awaitMixFields(); // ERP-1792, checked before the 8666 default
        Assert.assertTrue(screen.fieldVisible("slump"));
        Assert.assertTrue(
                screen.fieldVisible("temperature") || screen.fieldVisible("درجة الحرارة"));
        Assert.assertTrue(
                screen.fieldVisible("cementSource") || screen.fieldVisible("مصدر الاسمنت"));
        Assert.assertTrue(
                screen.fieldVisible("maximumAggregateLimit")
                        || screen.fieldVisible("الحد الاعلي للركام"));
        Assert.assertTrue(
                screen.fieldVisible("additionalData1") || screen.fieldVisible("بيانات اضافية 1"));
        Assert.assertTrue(
                screen.fieldVisible("additionalData2") || screen.fieldVisible("بيانات اضافية 2"));
        String customerField = screen.awaitDefaultCustomerField();
        page.slChoose("المخزن", store.name());
        page.slChoose(customerField, customer.name());
        var selected = page.slDocument();
        Assert.assertEquals(selected.get("selectedDestinationId"), customer.id()); // ERP-1467
        if (selected.get("dealerId") != null)
            Assert.assertEquals(selected.get("dealerId"), customer.id());
    }

    @Test
    @Story("حفظ إذن صرف بنظام البلوك بدون عميل يُرفض ولا يخصم المخزون")
    public void enabledBlockSystemRejectsExchangeSaveWithoutCustomer() throws Exception {
        enableBlockSystem();
        prepareOwnedItem();
        var screen = screen();
        screen.openExchange();
        String customerField = screen.chooseCustomerDestination();
        page.slCapture(marker, data.store(1).id(), item.id(), "ItemTransactions-ExchangeOrder");
        page.slChoose("المخزن", data.store(1).name());
        if (page.slDocument().get("selectedDestinationId") != null)
            page.slClearChoice(customerField);
        Assert.assertNull(page.slDocument().get("selectedDestinationId"));
        Assert.assertNull(page.slDocument().get("dealerId"));
        add(item, "picker");
        page.slQuantity(item.name(), "1");
        page.slNotes(marker);
        screen.saveExchange();
        String alert = screen.visibleAlert();
        Assert.assertTrue(page.slSaves().isEmpty(), "Exchange order was saved without a customer");
        sameNumber(data.balance(item, 1), "1000");
        Assert.assertTrue(
                alert.contains(ConcreteBlockSystemPage.CUSTOMER_REQUIRED),
                "Expected customer-required rejection, got: " + alert);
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

    private void checkPicker(boolean review) {
        block.openExchangePicker(review);
        new ScreenPage(driver).closeModal();
        block.waitPickerClosed();
    }

    @Test(description = "ERP-1788")
    @Story("حفظ تفعيل البلوك وعزله بين فرعين")
    public void blockFlagIsIsolatedBetweenConcreteBranches() throws Exception {
        restoreIfEnabled();
        var peer = block.disabledConcretePeer(null);
        if (peer == null) throw new SkipException("Requires a second disabled QA concrete branch");
        try {
            enableBlockSystem();
            Assert.assertEquals(block.branchForm().get("enableBlockSystem"), Boolean.TRUE);
            Assert.assertEquals(block.disabledConcretePeer(peer), peer, "Peer flag changed");
            Assert.assertEquals(block.branchForm().get("enableBlockSystem"), Boolean.TRUE);
        } finally {
            restoreBlockSystem();
        }
    }

    @Test(description = "ERP-1790")
    @Story("اختيار إذن المشروع الثاني وحده في فاتورة البلوك")
    public void blockInvoiceSelectsOnlySecondProjectOrder() throws Exception {
        verifyOrderSelection(false);
    }

    @Test(description = "ERP-1791")
    @Story("تمييز إذني المشروع نفسه بالصنف تحت الإجراء")
    public void blockReviewSelectsOnlyFirstItemOrder() throws Exception {
        verifyOrderSelection(true);
    }

    private record Order(
            SalesTestData.Record product,
            String quantity,
            String project,
            String code,
            LocalDate date) {}

    private void verifyOrderSelection(boolean review) throws Exception {
        enableBlockSystem();
        prepareOwnedItem();
        agent = data.agent();
        var other =
                data.fixture(
                        "block-other",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        allowedItems.add(other.id());
        if (masters == null) masters = new BasicDataFixtures(driver);
        masters.beginScenario();
        var first = masters.fixture("block-first", "Projects", Map.of());
        var second = review ? first : masters.fixture("block-second", "Projects", Map.of());
        linkProjects(review ? List.of(first) : List.of(first, second));
        var one = saveOrder(item, first, "2");
        var two = saveOrder(other, second, "3");
        Assert.assertNotEquals(one.code(), two.code());
        if (review) block.openUnderReview();
        else block.openInvoice();
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        block.openExchangePicker(review);
        for (var order : List.of(one, two)) {
            var cells = DisplayedTableRow.values(block.exchangeRow(order.code()));
            if (review) Assert.assertEquals(cells.get("اسم الصنف"), order.product().name());
            else {
                Assert.assertEquals(DocumentDates.parse(cells.get("تاريخ الحركة")), order.date());
                Assert.assertEquals(cells.get("العميل"), customer.name());
                Assert.assertEquals(cells.get("اسم المشروع"), order.project());
            }
        }
        var chosen = review ? one : two;
        var excluded = review ? two : one;
        var checkbox =
                block.exchangeRow(chosen.code())
                        .findElement(By.cssSelector("input[type=checkbox]"));
        Assert.assertFalse(checkbox.isSelected());
        checkbox.sendKeys(Keys.SPACE);
        var wait = new WebDriverWait(driver, Duration.ofSeconds(35));
        wait.until(d -> checkbox.isSelected());
        ConcreteInvoiceControls.confirmSelection(driver, Duration.ofSeconds(35));
        block.waitPickerClosed();
        wait.until(d -> page.slLineCount(chosen.product().name()) == 1);
        var doc = page.slDocument();
        Assert.assertEquals(doc.get("dealerId"), customer.id());
        Assert.assertEquals(((List<?>) doc.get("lines")).size(), 1);
        Assert.assertEquals(firstLine(doc).get("itemId"), chosen.product().id());
        sameNumber(firstLine(doc).get("quantity"), chosen.quantity());
        Assert.assertEquals(page.slLineCount(excluded.product().name()), 0);
    }

    private void linkProjects(List<BasicDataFixtures.Record> projects) {
        var linked = data.read(customer);
        Assert.assertEquals(linked.get("id"), customer.id());
        Assert.assertEquals(linked.get("arabicName"), customer.name());
        linked.put(
                "projects",
                projects.stream()
                        .map(
                                p ->
                                        Map.of(
                                                "projectId",
                                                p.id(),
                                                "arabicName",
                                                p.name(),
                                                "englishName",
                                                p.name()))
                        .toList());
        var session = new FixtureSession(driver);
        new SalesFixtureApi(driver, session.origin, session.branchId, session::verify)
                .call("update", "Customers", linked);
    }

    private Order saveOrder(
            SalesTestData.Record product, BasicDataFixtures.Record project, String quantity) {
        block.openExchange();
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        page.slCapture(marker, data.store(1).id(), product.id(), "ItemTransactions-ExchangeOrder");
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        page.slChoose("المشروع", project.name());
        add(product, "picker");
        page.slQuantity(product.name(), quantity);
        page.slNotes(marker);
        block.saveExchange();
        new WebDriverWait(driver, Duration.ofSeconds(45))
                .until(
                        d -> {
                            data.rememberAttempts(page.slAttempts(), page.slSaves(), marker);
                            return !page.slSaves().isEmpty();
                        });
        page.slSettled();
        var records = capture();
        Assert.assertEquals(records.size(), 1);
        var stored = data.read(records.getFirst());
        Assert.assertEquals(stored.get("dealerId"), customer.id());
        Assert.assertEquals(stored.get("projectId"), project.id());
        Assert.assertEquals(firstLine(stored).get("itemId"), product.id());
        sameNumber(firstLine(stored).get("quantity"), quantity);
        page.slDismiss();
        return new Order(
                product,
                quantity,
                project.name(),
                stored.get("code").toString(),
                LocalDate.parse(stored.get("transactionDate").toString().substring(0, 10)));
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        if (masters != null) {
            masters.close();
            masters = null;
        }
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

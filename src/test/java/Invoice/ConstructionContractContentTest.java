/* شرح الملف: يراجع شاشة العقود على فرع مقاولات: أنواع العقد وغياب نوع السداد، حفظ البنود الإضافية، عزل العقد في الاستعراض، التحويل الأصلي من صف العقد، وظهور خصم ضمان الأعمال في فاتورة المقاولات. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ConstructionContractPage;
import io.qameta.allure.Story;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConstructionContractContentTest extends ConstructionContractScenario {
    @Test
    @Story("شاشة العقد تعرض نوع العقد عقود وبنود إضافية دون نوع سداد")
    public void contractFormShowsTypeOptionsWithoutPaymentChoice() {
        requireConstruction();
        var screen = new ConstructionContractPage(driver);
        screen.openNewContract();
        Assert.assertTrue(
                screen.headings().stream()
                        .anyMatch(text -> text.contains("عقد") || text.contains("العقود")),
                "Construction contract screen has no contract heading: " + screen.headings());
        Assert.assertTrue(screen.contractTypeChoiceVisible(), "نوع العقد غير ظاهر");
        Assert.assertFalse(screen.paymentChoiceVisible(), "شاشة العقد يجب ألا تعرض نوع السداد");
        Assert.assertTrue(page.slSaveDisabled(), "حفظ عقد بلا أصناف يجب أن يبقى غير متاح");
        var form = screen.contractForm();
        Assert.assertNotNull(form, "نموذج العقد غير محمّل");
        Assert.assertEquals(form.get("transactionType"), "Contract");
        Assert.assertNull(form.get("paymentType"), "العقد لا يحمل نوع سداد");
        @SuppressWarnings("unchecked")
        var types = (List<Map<String, Object>>) form.get("types");
        Assert.assertEquals(
                types.stream().map(type -> type.get("id")).toList(),
                List.of("Contract", "AdditionalItems"));
        Assert.assertEquals(
                types.stream().map(type -> type.get("arabicName")).toList(),
                List.of("عقود", "بنود إضافية"));
    }

    @Test
    @Story("حفظ عقد بنود إضافية لا يخصم المخزون ولا يغير رصيد العميل")
    public void additionalItemsTypeSavesOwnedContractWithoutStockImpact() {
        requireConstruction();
        item =
                data.fixture(
                        "contract-additional-items",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        customer = data.customer();
        agent = data.agent();
        allowedItems.add(item.id());
        var stockBefore = data.balance(item, 1);
        var customerBefore = customerBalance(data.read(customer));
        var contract = createOwnedContract("1", "بنود إضافية");
        var stored = data.read(contract);
        Assert.assertEquals(stored.get("transactionType"), "Contract");
        Assert.assertEquals(stored.get("contractType"), "AdditionalItems");
        sameNumber(data.balance(item, 1), stockBefore.toString());
        Assert.assertEquals(
                customerBalance(data.read(customer)).compareTo(customerBefore),
                0,
                "Creating an additional-items contract must not change its customer balance");
    }

    @Test
    @Story("فلتر العقود في الاستعراض يعزل العقد المملوك عن فاتورة المبيعات")
    public void contractListFilterIsolatesOwnedContractFromSalesInvoice() {
        requireConstruction();
        var contract = createOwnedContract("1");
        var invoice = saveOwnedSalesInvoice("1");
        page.slListScope(customer.name());
        page.slWaitListIds(Set.of(contract.id(), invoice.id()));
        page.slListRadio("type", "contract");
        page.slWaitListIds(Set.of(contract.id()));
        assertListedType(contract, "Contract");
        page.slListRadio("type", "sales");
        page.slWaitListIds(Set.of(invoice.id()));
        assertListedType(invoice, "Sales");
        page.slListRadio("type", "");
        page.slWaitListIds(Set.of(contract.id(), invoice.id()));
        sameNumber(data.balance(item, 1), "999");
    }

    @Test
    @Story("زر التحويل في صف العقد يفتح فاتورة آجلة مربوطة بنفس العقد")
    public void nativeListConversionOpensOwnedContractAsCreditInvoice() {
        requireConstruction();
        var contract = createOwnedContract("2");
        var customerBefore = customerBalance(data.read(customer));
        page.slListScope(customer.name());
        page.slListRadio("type", "contract");
        page.slListText("filteredCode", data.read(contract).get("code").toString());
        page.slWaitListIds(Set.of(contract.id()));
        new ConstructionContractPage(driver).convertOwnedContract(contract.id());
        page.slFormReady();
        new WebDriverWait(driver, Duration.ofSeconds(35))
                .until(
                        d ->
                                contract.id().equals(page.slDocument().get("sourceTransactionId"))
                                        && page.slDocument().get("lines") instanceof List<?> lines
                                        && lines.size() == 1);
        var loaded = page.slDocument();
        Assert.assertEquals(loaded.get("sourceTransactionType"), "Contract");
        Assert.assertEquals(loaded.get("dealerId"), customer.id());
        Assert.assertEquals(loaded.get("storeId"), data.store(1).id());
        Assert.assertEquals(loaded.get("agentId"), agent.id());
        Assert.assertEquals(loaded.get("paymentType"), "Credit");
        var line = (Map<?, ?>) ((List<?>) loaded.get("lines")).getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        sameNumber(line.get("quantity"), "2");
        sameNumber(data.balance(item, 1), "1000");
        Assert.assertEquals(
                customerBalance(data.read(customer)).compareTo(customerBefore),
                0,
                "Opening native conversion must not change the customer until the invoice is saved");
    }

    @Test
    @Story("فاتورة المقاولات تعرض خصم ضمان الأعمال وتخفي خصم الدفعات المقدمة عند إيقافها")
    public void constructionInvoiceShowsGuaranteeDiscountAndHidesDisabledAdvanceDiscount() {
        requireConstruction();
        item =
                data.fixture(
                        "construction-guarantee-item",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        allowedItems.add(item.id());
        customer = data.customer();
        agent = data.agent();
        page.slOpen("invoice/new");
        page.slFormReady();
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("نوع السداد", "آجل");
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        add(item, "picker");
        page.slQuantity(item.name(), "1");
        page.slWaitNet(expected("1").getNet().toPlainString());
        var screen = new ConstructionContractPage(driver);
        Assert.assertTrue(screen.guaranteeDiscountVisible(), "خصم ضمان الأعمال غير ظاهر");
        var flags = screen.constructionInvoiceFlags();
        Assert.assertEquals(flags.get("activityType"), "Construction");
        boolean advanceVisible =
                Boolean.TRUE.equals(flags.get("enableAdvancePayments"))
                        && "NetBased".equals(flags.get("taxPolicy"));
        Assert.assertEquals(
                screen.advancePaymentDiscountVisible(),
                advanceVisible,
                "ظهور خصم الدفعات المقدمة يجب أن يتبع إعداد الفرع وسياسة الضريبة");
        sameNumber(data.balance(item, 1), "1000");
    }

    private void requireConstruction() {
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CONSTRUCTION);
    }

    private void assertListedType(SalesTestData.Record record, String type) {
        var row =
                page.slListRows().stream()
                        .filter(item -> record.id().equals(item.get("id")))
                        .findFirst()
                        .orElseThrow();
        Assert.assertEquals(row.get("transactionType"), type);
        Assert.assertEquals(row.get("code"), data.read(record).get("code"));
    }
}

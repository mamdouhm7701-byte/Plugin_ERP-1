package Invoice;

import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Native create regressions from the supplied sheet; cost-policy tests are excluded. */
public final class SalesCreateSheetTest extends SalesScenarioTest {
    private OwnedBranchOptions policies;

    @DataProvider
    public Object[][] lineCounts() {
        return new Object[][] {{5}, {10}};
    }

    @Test(dataProvider = "lineCounts", groups = "sales-create-sheet")
    @Description("M-01: حفظ فاتورة بخمسة أو عشرة أصناف مستقلة ومطابقة كل بند ورصيده")
    public void distinctItemsSaveWithExactLinesAndBalances(int count) {
        saveDistinctItems(count);
    }

    @Test(groups = "sales-create-sheet")
    @Description("B-06: حفظ عشرة أصناف داخل الرصيد مع التحقق من تفعيل سياسة منع الرصيد السالب")
    public void tenSufficientLinesSaveUnderErrorPolicy() throws Exception {
        requireNegativePolicy("Error");
        saveDistinctItems(10);
    }

    @Test(groups = "sales-create-sheet")
    @Description("B-05: الصنف غير المخزني لا يُرفض بسبب رصيد المخزن رغم كبر الكمية")
    public void nonStockItemSavesWithoutWarehouseBalance() throws Exception {
        requireNegativePolicy("Error");
        var values = data.itemValues();
        values.put("isStoreItem", false);
        var service = data.fixture("sheet-non-stock", "Items", values);
        Assert.assertEquals(data.read(service).get("isStoreItem"), false);
        sameNumber(data.balance(service, 1), "0");
        prepare("Credit");
        allowedItems.add(service.id());
        var before = data.read(customer);
        add(service, "picker");
        page.slQuantity(service.name(), "10000");
        page.slWaitNet(salesNet("1000000"));
        var stored = data.read(save(false));
        var lines = lines(stored);
        Assert.assertEquals(lines.size(), 1);
        Assert.assertEquals(lines.get(0).get("itemId"), service.id());
        sameNumber(lines.get(0).get("quantity"), "10000");
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet("1000000"));
        sameNumber(data.balance(service, 1), "0");
        assertStock("0");
        assertCustomerDelta(before, "1000000");
    }

    @DataProvider
    public Object[][] discounts() {
        return new Object[][] {{true, "10", "270"}, {false, "15", "285"}};
    }

    @Test(dataProvider = "discounts", groups = "sales-create-sheet")
    @Description("R-02: حفظ الخصم النسبي أو القيمي ثم إعادة فتح الفاتورة ومطابقة الأرقام المحفوظة")
    public void discountedInvoiceReopensWithSavedFinancialValues(
            boolean percentage, String discount, String beforeTax) {
        requireDirectSales();
        data.customer(10);
        prepare("Credit");
        add(item, "picker");
        page.slQuantity(item.name(), "3");
        page.slDiscount("0", true);
        page.slWaitNet(salesNet("300"));
        page.slDiscount(discount, percentage);
        page.slWaitNet(salesNet(beforeTax));
        var record = save(false);
        var stored = data.read(record);
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet(beforeTax));
        page.slEdit(kind().route, record.id(), record.name(), item.name());
        page.slWaitNet(number(stored.get("net")).toPlainString());
        var reopened = page.slDocument();
        Assert.assertEquals(reopened.get("id"), record.id());
        for (String key : List.of("discountValue", "netBeforeTaxes", "net", "totalTaxes")) {
            Assert.assertNotNull(stored.get(key), "Saved financial field missing: " + key);
            sameNumber(reopened.get(key), number(stored.get(key)).toPlainString());
        }
        Assert.assertEquals(firstLine(reopened).get("itemId"), item.id());
        sameNumber(firstLine(reopened).get("quantity"), "3");
        assertStock("3");
    }

    private void saveDistinctItems(int count) {
        requireDirectSales();
        prepare("Credit");
        var beforeCustomer = data.read(customer);
        var items = new ArrayList<SalesTestData.Record>();
        var balances = new ArrayList<BigDecimal>();
        for (int index = 1; index <= count; index++) {
            var record = index == 1 ? item : ownItem(index);
            items.add(record);
            balances.add(number(data.balance(record, 1)));
            add(record, "picker");
            page.slQuantity(record.name(), "1");
        }
        String total = Integer.toString(count * 100);
        page.slWaitNet(salesNet(total));
        var stored = data.read(save(false));
        var lines = lines(stored);
        Assert.assertEquals(lines.size(), count, "Exact saved line count");
        for (int index = 0; index < count; index++) {
            var record = items.get(index);
            var matching =
                    lines.stream().filter(line -> record.id().equals(line.get("itemId"))).toList();
            Assert.assertEquals(matching.size(), 1, "One saved line per owned item");
            sameNumber(matching.get(0).get("quantity"), "1");
            sameNumber(matching.get(0).get("price"), "100");
            sameNumber(
                    data.balance(record, 1),
                    balances.get(index).subtract(BigDecimal.ONE).toPlainString());
            sameNumber(data.balance(record, 2), "0");
        }
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet(total));
        assertCustomerDelta(beforeCustomer, total);
    }

    private void requireDirectSales() {
        var branch = branch();
        if (!Boolean.TRUE.equals(branch.get("immediatelyUpdateItemBalanceOnSales")))
            throw new SkipException(
                    "This create-sheet stock recipe requires direct sales stock effects");
    }

    private void requireNegativePolicy(String expected) throws Exception {
        if (policies != null)
            throw new IllegalStateException("Prior sales policy restoration is incomplete");
        policies = new OwnedBranchOptions(driver, Map.of("negativeItemBalancePolicy", expected));
        Allure.addAttachment("Sheet prerequisite", "negativeItemBalancePolicy=" + expected);
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void cleanSalesScenario(ITestResult result) {
        super.cleanSalesScenario(result);
        if (policies != null) {
            try {
                policies.close();
                policies = null;
            } catch (Exception failure) {
                throw new AssertionError("Sales policy restoration failed", failure);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> branch() {
        Object id =
                VueComponentAccess.execute(
                        driver, "return erpVue.root().$store.getters['app/currentBranch'].id");
        return (Map<String, Object>) data.call("get", "Branches", Map.of("id", id)).get("entity");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lines(Map<String, Object> document) {
        return (List<Map<String, Object>>) document.get("lines");
    }
}

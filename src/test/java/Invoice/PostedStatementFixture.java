/* شرح الملف: يجهز فاتورة واحدة معلومة الأرقام ويرحلها لحسابات تجربة مستقلة، ثم يتركها ثابتة لقراءة التقارير فقط. بعد انتهاء المجموعة يلغي الترحيل ويحذف القيد الملغى ويرجع الربط المحاسبي قبل تنظيف باقي البيانات. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfiles;

import org.testng.Assert;

import java.util.*;

final class PostedStatementFixture implements AutoCloseable {
    record Account(String name, String code) {}

    final StatementRecipe expected;
    final SalesTestData.Record source;
    final Account revenue, cost, vat, customer, inventory, revenueParent;
    final String sourceCode;
    private final SalesTestData data;
    private final OwnedReportPosting posting;

    PostedStatementFixture(SalesScenarioTest owner) throws Exception {
        owner.prepare("Credit");
        Assert.assertEquals(owner.salesTax.rates().size(), 1, "ضريبة واحدة معتمدة لهذه التجربة");
        Assert.assertEquals(
                owner.salesTax.rates().getFirst().compareTo(new java.math.BigDecimal("15")),
                0,
                "نسبة الضريبة المعتمدة للتجربة 15% قبل مراجعة التقارير");
        data = owner.data;
        var storedItem = data.read(owner.item);
        if (BranchProfiles.selected().orElseThrow().expected().taxPolicy()
                == Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.ITEM_BASED)
            Assert.assertEquals(
                    storedItem.get("isTaxable"),
                    false,
                    "صنف هذه التجربة معفى في سياسة الضريبة على الأصناف");
        var stock =
                ((List<?>) storedItem.get("stores"))
                        .stream()
                                .map(v -> (Map<?, ?>) v)
                                .filter(v -> data.store(1).id().equals(v.get("storeId")))
                                .findFirst()
                                .orElseThrow();
        owner.sameNumber(stock.get("costPrice"), "80");
        owner.fill("picker");
        source = owner.save(false);
        sourceCode = data.read(source).get("code").toString();
        var profile = BranchProfiles.selected().orElseThrow().expected();
        expected = StatementRecipe.calculate(profile.taxPolicy(), profile.stocktakingMethod());
        var customerRecord = data.account("customer");
        var inventoryRecord = data.account("store-1");
        Assert.assertEquals(inventoryRecord.id(), data.store(1).values().get("accountId"));
        posting =
                OwnedReportPosting.forFinancialStatements(
                        owner.caseDriver(), data, source, customerRecord);
        var revenueRecord = posting.revenueAccount();
        var costRecord = posting.costAccount();
        Assert.assertNotEquals(
                revenueRecord.values().get("parentId"),
                costRecord.values().get("parentId"),
                "إيراد المبيعات وتكلفتها تحت حسابين رئيسيين مستقلين");
        revenue = account(revenueRecord);
        cost = account(costRecord);
        vat = account(data.account("report-vat", "Credit", "Budget"));
        customer = account(customerRecord);
        inventory = account(inventoryRecord);
        var parent = data.lookup("Accounts/" + revenueRecord.values().get("parentId"));
        Assert.assertTrue(parent.get("arabicName").toString().startsWith("QA-SL-"));
        revenueParent =
                new Account(parent.get("arabicName").toString(), parent.get("code").toString());
    }

    private Account account(SalesTestData.Record value) {
        return new Account(value.name(), value.values().get("code").toString());
    }

    void post() {
        posting.post();
    }

    boolean posted() {
        return Boolean.TRUE.equals(data.read(source).get("isPosted"));
    }

    boolean restored() {
        return posting.restored();
    }

    public void close() throws Exception {
        posting.close();
        Assert.assertEquals(
                data.read(source).get("isPosted"), false, "إلغاء ترحيل المصدر قبل تنظيف بياناته");
    }
}

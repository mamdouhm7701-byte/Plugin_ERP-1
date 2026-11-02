/* شرح الملف: يجهز العميل والمورد للحركات المالية. يحافظ على البيانات المعتادة، ويتيح ربط متعامل التجربة بمندوب ومنطقة ومتعامل رئيسي عند مراجعة فلاتر التقارير، مع التأكد من الربط المحفوظ قبل استخدامه. */
package FinancialMovementsTest;

import static FinancialMovementsTest.FinancialTestData.fields;

import FinancialMovementsTest.FinancialTestData.Record;

import org.testng.Assert;

import java.util.*;

final class FinancialDealerFixtures {
    private final FinancialTestData data;

    FinancialDealerFixtures(FinancialTestData data) {
        this.data = data;
    }

    record Links(Record agent, Record area, Record mainDealer) {}

    Record create(boolean supplier, int index, Record agent) {
        return createWithLinks(supplier, index, new Links(agent, null, null));
    }

    Record createWithLinks(boolean supplier, int index, Links links) {
        if (links.agent() != null) {
            var stored = verifyOwned(links.agent(), "Agents");
            Assert.assertEquals(
                    stored.get("nature"), supplier ? "Purch" : "Sales", "نوع مندوب المتعامل");
        }
        if (links.area() != null) verifyOwned(links.area(), "Areas");
        if (links.mainDealer() != null) {
            var stored = verifyOwned(links.mainDealer(), "MainDealers");
            Assert.assertEquals(
                    stored.get("type"),
                    supplier ? "Suppliers" : "Customers",
                    "نوع المتعامل الرئيسي");
        }
        return supplier ? supplier(index, links) : customer(index, links);
    }

    private Map<String, Object> verifyOwned(Record record, String endpoint) {
        Assert.assertEquals(record.endpoint(), endpoint, "نوع سجل ربط المتعامل");
        Assert.assertTrue(
                record.name().startsWith("QA-FM-"), "لا تربط متعامل التجربة بسجل غير مملوك");
        var stored = data.read(record);
        Assert.assertNotNull(stored, "سجل ربط المتعامل لم يرجع بعد حفظه");
        Assert.assertEquals(stored.get("arabicName"), record.name(), "هوية سجل الربط المحفوظة");
        return stored;
    }

    private Record persist(Links links, String key, String endpoint, Map<String, Object> values) {
        var ids = new LinkedHashMap<String, Object>();
        if (links.agent() != null) ids.put("agentId", links.agent().id());
        if (links.area() != null) ids.put("areaId", links.area().id());
        if (links.mainDealer() != null) ids.put("mainDealerId", links.mainDealer().id());
        values.putAll(ids);
        var record = data.fixture(key, endpoint, values);
        if (!ids.isEmpty()) {
            var stored = data.read(record);
            ids.forEach(
                    (field, id) ->
                            Assert.assertEquals(
                                    stored.get(field),
                                    id,
                                    "ربط المتعامل المحفوظ لا يطابق الاختيار: " + field));
        }
        return record;
    }

    private Record customer(int index, Links links) {
        return persist(
                links,
                "customer-" + index,
                "Customers",
                fields(
                        "isActive",
                        true,
                        "cashSales",
                        true,
                        "creditSales",
                        true,
                        "returnSales",
                        true,
                        "isTaxable",
                        true,
                        "isOnTheFly",
                        false,
                        "isClosed",
                        false,
                        "salesReturn",
                        true,
                        "quotation",
                        true,
                        "salesOrder",
                        true,
                        "salesDiscount",
                        true,
                        "creditNote",
                        true,
                        "allowanceDays",
                        0,
                        "dealerType",
                        "Customer",
                        "isSameBranch",
                        true,
                        "startDealingDate",
                        java.time.LocalDate.now().toString(),
                        "accountId",
                        data.account("customer-" + index).id()));
    }

    private Record supplier(int index, Links links) {
        return persist(
                links,
                "supplier-" + index,
                "Suppliers",
                fields(
                        "isActive",
                        true,
                        "cashPurchase",
                        true,
                        "creditPurchase",
                        true,
                        "isTaxable",
                        true,
                        "isOnTheFly",
                        false,
                        "isClosed",
                        false,
                        "purchaseReturn",
                        true,
                        "purchaseDiscount",
                        true,
                        "purchaseOrder",
                        true,
                        "debitNote",
                        true,
                        "allowanceDays",
                        0,
                        "dealerType",
                        "Supplier",
                        "isSameBranch",
                        true,
                        "startDealingDate",
                        java.time.LocalDate.now().toString(),
                        "accountId",
                        data.account("supplier-" + index).id()));
    }
}

/* شرح الملف: يغير تكلفة صنف التجربة في مخزنه فقط، ويتأكد من بقاء هوية الصنف والرصيد كما هما. */
package Invoice;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.testng.Assert;

final class SalesItemCostFixture {
    private final SalesTestData data;
    private final SalesTestData.Record item;
    private final Object storeId;

    SalesItemCostFixture(SalesTestData data, SalesTestData.Record item, Object storeId) {
        this.data = data;
        this.item = item;
        this.storeId = storeId;
    }

    @SuppressWarnings("unchecked")
    void change(String previous, String revised) {
        Assert.assertEquals(item.endpoint(), "Items", "التعديل يخص صنف الاختبار فقط");
        var stored = requireOwnedItem();
        var stores = (List<Map<String, Object>>) stored.get("stores");
        var original = ownedStore(stores);
        SalesScenarioTest.sameNumber(original.get("costPrice"), previous);
        var balance = SalesScenarioTest.number(original.get("currentBalance"));
        var updatedStores = new ArrayList<Map<String, Object>>();
        for (var store : stores) {
            var copy = new LinkedHashMap<>(store);
            if (storeId.equals(copy.get("storeId")))
                copy.put("costPrice", new java.math.BigDecimal(revised));
            updatedStores.add(copy);
        }
        var update = new LinkedHashMap<>(stored);
        update.put("stores", updatedStores);
        data.call("update", item.endpoint(), update);
        var revisedStores = (List<Map<String, Object>>) requireOwnedItem().get("stores");
        var current = ownedStore(revisedStores);
        SalesScenarioTest.sameNumber(current.get("costPrice"), revised);
        SalesScenarioTest.sameNumber(current.get("currentBalance"), balance.toPlainString());
    }

    private Map<String, Object> requireOwnedItem() {
        var stored = data.read(item);
        Assert.assertNotNull(stored, "لا يمكن تغيير تكلفة صنف غير موجود");
        Assert.assertEquals(stored.get("id"), item.id(), "تأكيد هوية صنف الاختبار");
        Assert.assertTrue(data.owns(item, stored), "يجب أن يكون الصنف مملوكًا للاختبار");
        return stored;
    }

    private Map<String, Object> ownedStore(List<Map<String, Object>> stores) {
        var matches = stores.stream().filter(row -> storeId.equals(row.get("storeId"))).toList();
        Assert.assertEquals(matches.size(), 1, "الصنف له رصيد واحد في مخزن الاختبار");
        return matches.getFirst();
    }
}

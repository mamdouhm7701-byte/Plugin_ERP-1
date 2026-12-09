package Invoice;

import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Allure;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * M-03: one item with different balances; native invoice warehouse selection stays authoritative.
 */
public final class SalesCreateWarehouseTest extends SalesScenarioTest {
    @DataProvider
    public Object[][] warehouses() {
        return new Object[][] {{1, "1", true}, {2, "1", true}, {2, "3", false}};
    }

    @Test(dataProvider = "warehouses", groups = "sales-create-sheet")
    public void selectedWarehouseUsesItsOwnBalanceAndLeavesTheOtherStoreUnchanged(
            int selected, String quantity, boolean accepted) throws Exception {
        try (var policy =
                new OwnedBranchOptions(driver, Map.of("negativeItemBalancePolicy", "Error"))) {
            prepare("Credit");
            var before = data.read(customer);
            page.slChoose("المخزن", data.store(selected).name());
            add(item, "picker");
            page.slQuantity(item.name(), quantity);
            String base = number(quantity).multiply(number("100")).toPlainString();
            page.slWaitNet(salesNet(base));
            if (accepted) {
                var saved = new SalesPersistenceChecks(this).save(false, data.store(selected).id());
                sameNumber(firstLine(data.read(saved)).get("quantity"), quantity);
                for (int index : List.of(1, 2)) {
                    var expected = initialBalances.get(index);
                    if (index == selected) expected = expected.subtract(number(quantity));
                    sameNumber(data.balance(item, index), expected.toPlainString());
                }
                assertCustomerDelta(before, base);
            } else {
                rejectSave();
                Assert.assertEquals(customerBalance(data.read(customer)), customerBalance(before));
            }
            Allure.label("sheetCase", "M-03");
        }
    }

    @Override
    protected SalesTestData.Record preparedScenarioItem() {
        var values = data.itemValues();
        var stores = (List<?>) values.get("stores");
        var first = new java.util.LinkedHashMap<>((Map<String, Object>) stores.getFirst());
        first.put("openingBalance", 10);
        first.put("currentBalance", 10);
        var second = new java.util.LinkedHashMap<>(first);
        second.put("storeId", data.store(2).id());
        second.put("openingBalance", 2);
        second.put("currentBalance", 2);
        values.put("stores", List.of(first, second));
        return data.fixture("sheet-warehouse", "Items", values);
    }
}

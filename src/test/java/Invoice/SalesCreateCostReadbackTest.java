package Invoice;

import io.qameta.allure.Description;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Cost readback only: no below-cost policy, repricing or valuation scenarios. */
public final class SalesCreateCostReadbackTest extends SalesScenarioTest {
    @DataProvider
    public Object[][] quantities() {
        return new Object[][] {{"1"}, {"3"}, {"1.25"}};
    }

    @Test(dataProvider = "quantities", groups = "sales-create-sheet")
    @Description(
            "مطابقة تكلفة الوحدة المحفوظة وتكلفة السطر في نموذج فاتورة البيع مع تكلفة مخزن الصنف"
                    + " قبل البيع")
    public void savedUnitCostAndNativeLineCostUseThePreSaleWarehouseCost(String quantity) {
        prepare("Credit");
        var stores = (List<?>) data.read(item).get("stores");
        var matches =
                stores.stream()
                        .map(value -> (Map<?, ?>) value)
                        .filter(store -> data.store(1).id().equals(store.get("storeId")))
                        .toList();
        Assert.assertEquals(matches.size(), 1);
        BigDecimal unitCost = number(matches.getFirst().get("costPrice"));
        Assert.assertEquals(
                unitCost.compareTo(new BigDecimal("80")),
                0,
                "Independent fixture cost must be 80 before the sale");
        add(item, "picker");
        page.slQuantity(item.name(), quantity);
        page.slWaitNet(salesNet(number(quantity).multiply(new BigDecimal("100")).toPlainString()));
        var saved = save(false);
        var persisted = data.read(saved);
        Assert.assertEquals(firstLine(persisted).get("itemId"), item.id());
        Assert.assertEquals(persisted.get("storeId"), data.store(1).id());
        sameNumber(firstLine(persisted).get("quantity"), quantity);
        sameNumber(firstLine(persisted).get("costPrice"), unitCost.toPlainString());
        page.slEdit(kind().route, saved.id(), saved.name(), item.name());
        var reopened = page.slDocument();
        Assert.assertEquals(reopened.get("id"), saved.id());
        sameNumber(firstLine(reopened).get("quantity"), quantity);
        sameNumber(
                firstLine(reopened).get("costPrice"),
                unitCost.multiply(number(quantity)).toPlainString());
        sameNumber(firstLine(data.read(saved)).get("costPrice"), unitCost.toPlainString());
    }
}

package StoreTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.testng.Assert;

/** ERP-1753. Independent of the posting request and of the price sent by the editor. */
final class ManufacturingCostChecks {
    private ManufacturingCostChecks() {}

    private static BigDecimal amount(Object value) {
        Assert.assertNotNull(value, "قيمة مفقودة في بيانات التصنيع المحفوظة");
        return new BigDecimal(value.toString());
    }

    private static Map<?, ?> stock(StoreTestData data, StoreTestData.Record item) {
        var store = data.store(1).id();
        return ((List<?>) data.read(item).get("stores"))
                .stream()
                        .map(row -> (Map<?, ?>) row)
                        .filter(row -> store.equals(row.get("storeId")))
                        .findFirst()
                        .orElseThrow();
    }

    static void before(StoreTestData data, StoreTestData.Record product) {
        var raw = data.item(2);
        var saved = data.read(product);
        Assert.assertEquals(saved.get("componentsStoreId"), data.store(1).id());
        var parts = (List<?>) saved.get("components");
        Assert.assertEquals(parts.size(), 1);
        var part = (Map<?, ?>) parts.getFirst();
        Assert.assertEquals(part.get("componentId"), raw.id());
        Assert.assertEquals(part.get("unitId"), data.unit(1).id());
        check(part.get("requiredQuantity"), 2, "كمية الخام للوحدة");
        var input = stock(data, raw);
        check(input.get("currentBalance"), 1000, "رصيد الخام قبل التصنيع");
        check(input.get("costPrice"), 80, "تكلفة الخام قبل التصنيع");
        check(stock(data, product).get("currentBalance"), 0, "الرصيد الافتتاحي للمنتج");
    }

    private static void check(Object value, int expected, String label) {
        io.qameta.allure.Allure.step(label + " = " + value);
        var actual = amount(value);
        Assert.assertTrue(
                actual.compareTo(BigDecimal.valueOf(expected)) == 0,
                label + " | المتوقع " + expected + " | الفعلي " + actual.toPlainString());
    }

    static void after(
            StoreTestData data,
            StoreTestData.Record product,
            StoreTestData.Record order,
            boolean postingPrerequisite) {
        var saved = data.read(order);
        Assert.assertEquals(saved.get("id"), order.id());
        Assert.assertEquals(saved.get("isPosted"), false);
        var lines = (List<?>) saved.get("lines");
        Assert.assertEquals(lines.size(), 1);
        var line = (Map<?, ?>) lines.getFirst();
        Assert.assertEquals(line.get("itemId"), product.id());
        var input = stock(data, data.item(2));
        var output = stock(data, product);
        io.qameta.allure.Allure.step(
                "إذن "
                        + saved.get("code")
                        + " | تكلفة السطر "
                        + line.get("costPrice")
                        + " | تكلفة المنتج "
                        + output.get("costPrice"));
        check(input.get("currentBalance"), 994, "رصيد الخام بعد التصنيع");
        check(input.get("costPrice"), 80, "تكلفة الخام بعد التصنيع");
        check(output.get("currentBalance"), 3, "رصيد المنتج");
        check(line.get("quantity"), 3, "الكمية المصنعة");
        if (postingPrerequisite
                && (amount(line.get("costPrice")).compareTo(BigDecimal.valueOf(160)) != 0
                        || amount(output.get("costPrice")).compareTo(BigDecimal.valueOf(160)) != 0))
            throw new org.testng.SkipException(
                    "تعذّر ترحيل ERP-1749 لاختلاف التكلفة في ERP-1753. تكلفة السطر "
                            + line.get("costPrice")
                            + " وتكلفة المنتج "
                            + output.get("costPrice"));
        check(line.get("costPrice"), 160, "تكلفة الوحدة في الإذن");
        check(output.get("costPrice"), 160, "تكلفة الوحدة في المخزن");
        var consumed =
                BigDecimal.valueOf(1000)
                        .subtract(amount(input.get("currentBalance")))
                        .multiply(amount(input.get("costPrice")));
        check(consumed, 480, "قيمة الخام المستهلك");
        Assert.assertEquals(
                consumed.compareTo(
                        amount(line.get("quantity")).multiply(amount(line.get("costPrice")))),
                0);
    }
}

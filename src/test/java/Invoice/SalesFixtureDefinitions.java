/* شرح الملف: تحديد البيانات المطلوبة لإنشاء سجلات التجربة، ضمن المبيعات.
 */
package Invoice;

import static Invoice.SalesTestData.fields;

import Invoice.SalesTestData.Record;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class SalesFixtureDefinitions {
    private final SalesTestData data;

    SalesFixtureDefinitions(SalesTestData data) {
        this.data = data;
    }

    Record account(String key) {
        return new SalesAccountFixtures(data).create(key, "Debit", "Budget", false);
    }

    Record account(String key, String nature, String finalAccountType) {
        return new SalesAccountFixtures(data).create(key, nature, finalAccountType, true);
    }

    Record unit(int index) {
        return data.fixture("unit-" + index, "Units", fields("conversionRates", List.of()));
    }

    Record mainCategory() {
        return data.fixture("category-main", "ItemCategories", fields("isMain", true));
    }

    Record category() {
        return data.fixture(
                "category",
                "ItemCategories",
                fields("isMain", false, "parentCategoryId", mainCategory().id()));
    }

    Map<String, Object> itemValues() {
        return fields(
                "categoryId",
                category().id(),
                "mainUnitId",
                unit(1).id(),
                "mainUnitBarcode",
                "ST" + UUID.randomUUID().toString().replace("-", ""),
                "type",
                "RawMaterial",
                "isStoreItem",
                true,
                "isTaxable",
                false,
                "itemTax",
                0,
                "salesPrice",
                100,
                "minSalesPrice",
                50,
                "maxSalesPrice",
                200,
                "sales",
                true,
                "purch",
                true,
                "returnSales",
                true,
                "returnPurch",
                true,
                "quotation",
                true,
                "salesOrder",
                true,
                "purchOrder",
                true,
                "storageTransfer",
                true,
                "additionOrder",
                true,
                "exchangeOrder",
                true,
                "damageAdjustment",
                true,
                "isScalesItem",
                false,
                "subUnits",
                List.of(),
                "components",
                List.of(),
                "additions",
                List.of(),
                "offers",
                List.of(),
                "discounts",
                List.of(),
                "stores",
                List.of(stockAt(1, 0)));
    }

    Record item(int index) {
        return stockedItem(index, true);
    }

    Record stockedItem(int index, boolean includeControlStore) {
        var values = itemValues();
        values.put(
                "stores",
                includeControlStore
                        ? List.of(stockAt(1, 1000), stockAt(2, 0))
                        : List.of(stockAt(1, 1000)));
        return data.fixture("item-" + index, "Items", values);
    }

    private Map<String, Object> stockAt(int index, int balance) {
        return fields(
                "storeId",
                data.store(index).id(),
                "itemPlace",
                "QA",
                "openingBalance",
                balance,
                "currentBalance",
                balance,
                "minimumLimit",
                0,
                "reorderLimit",
                0,
                "costPrice",
                80,
                "isActive",
                true);
    }

    Record agent() {
        return agent(false);
    }

    Record otherSalesAgent() {
        return data.fixture(
                "agent-sales-other",
                "Agents",
                fields(
                        "nature",
                        "Sales",
                        "isActive",
                        true,
                        "commissionSlices",
                        List.of(),
                        "itemCommissions",
                        List.of()));
    }

    Record agent(boolean purchase) {
        return data.fixture(
                purchase ? "agent-purchase" : "agent-sales",
                "Agents",
                fields(
                        "nature",
                        purchase ? "Purch" : "Sales",
                        "isActive",
                        true,
                        "commissionSlices",
                        List.of(),
                        "itemCommissions",
                        List.of()));
    }

    Record destination() {
        return data.fixture(
                "destination",
                "ExchangeDestinations",
                fields("accountId", account("destination").id()));
    }

    Record supplier() {
        return data.fixture(
                "supplier",
                "Suppliers",
                fields(
                        "isActive",
                        true,
                        "cashPurchase",
                        true,
                        "creditPurchase",
                        true,
                        "isTaxable",
                        false,
                        "isClosed",
                        false,
                        "purchaseReturn",
                        true,
                        "purchaseOrder",
                        true,
                        "dealerType",
                        "Supplier",
                        "isSameBranch",
                        true,
                        "allowanceDays",
                        0,
                        "accountId",
                        account("supplier").id()));
    }

    Record customer() {
        return customer(0);
    }

    Record customer(int allowedDiscount) {
        return data.fixture(
                "customer",
                "Customers",
                fields(
                        "discount",
                        allowedDiscount,
                        "applyDiscount",
                        allowedDiscount > 0,
                        "isActive",
                        true,
                        "cashSales",
                        true,
                        "creditNote",
                        true,
                        "salesDiscount",
                        true,
                        "creditSales",
                        true,
                        "salesReturn",
                        true,
                        "quotation",
                        true,
                        "isTaxable",
                        true,
                        "isOnTheFly",
                        false,
                        "isClosed",
                        false,
                        "salesOrder",
                        true,
                        "dealerType",
                        "Customer",
                        "isSameBranch",
                        true,
                        "allowanceDays",
                        0,
                        "accountId",
                        account("customer").id()));
    }

    Record bank() {
        return data.fixture("bank", "Banks", fields("accountId", account("bank").id()));
    }

    Record payment() {
        return data.fixture("payment", "PaymentMethods", fields("bankId", bank().id()));
    }

    Record safe() {
        return data.fixture("safe", "Safes", fields("accountId", account("safe").id()));
    }

    Record discountType() {
        return data.fixture(
                "discount-type", "DiscountTypes", TestSupport.DiscountTypeFixtureValues.defaults());
    }

    Record priceList() {
        Record item = item(1);
        return data.fixture(
                "price-list",
                "PriceLists",
                fields(
                        "pricelistDate",
                        java.time.LocalDate.now().toString(),
                        "items",
                        List.of(
                                fields(
                                        "itemId",
                                        item.id(),
                                        "unitId",
                                        unit(1).id(),
                                        "salesPrice",
                                        125,
                                        "minSalesPrice",
                                        100,
                                        "maxSalesPrice",
                                        150))));
    }
}

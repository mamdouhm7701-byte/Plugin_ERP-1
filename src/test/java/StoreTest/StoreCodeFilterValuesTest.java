/* شرح الملف: يراجع البحث بالكود ومسحه في أذون الاستلام والصرف والتصنيع والتحويل. يطابق بيانات السند في النتيجة، ويتأكد من ثبات المستندات والأرصدة، ثم ينظف بيانات التجربة. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.*;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;
import TestSupport.DisplayedRowAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class StoreCodeFilterValuesTest extends StoreScenarioTest {
    private StoreMovementKind selected = StoreMovementKind.ADDITION;
    private final Map<StoreMovementKind, List<StoreTestData.Record>> sources =
            new EnumMap<>(StoreMovementKind.class);
    private final Map<StoreMovementKind, StoreTestData.Record> sourceItems =
            new EnumMap<>(StoreMovementKind.class);
    private final Map<StoreMovementKind, StoreTestData.Record> sourceParties =
            new EnumMap<>(StoreMovementKind.class);
    private final Map<StoreMovementKind, List<OrderSource>> orderSources =
            new EnumMap<>(StoreMovementKind.class);

    private record OrderSource(
            StoreTestData.Record record,
            StoreTestData.Record product,
            StoreTestData.Record component,
            String party,
            String quantity,
            String code,
            Map<String, Object> saved,
            List<BigDecimal> balances) {}

    protected StoreMovementKind kind() {
        return selected;
    }

    protected StoreModulePage movementPage() {
        return new StoreModulePage(driver);
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void beginStoreScenario() {
        selected = StoreMovementKind.ADDITION;
        super.beginStoreScenario();
    }

    @DataProvider
    public Object[][] searchableKinds() {
        return new Object[][] {{StoreMovementKind.ADDITION}, {StoreMovementKind.TRANSFER}};
    }

    private List<StoreTestData.Record> sources(StoreMovementKind kind) {
        selected = kind;
        if (!sources.containsKey(kind)) {
            var records = new ArrayList<StoreTestData.Record>();
            for (int i = 0; i < 2; i++) {
                marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
                records.add(create(baselineMode(), false, defaultParty()));
            }
            Assert.assertNotEquals(
                    code(records.get(0)), code(records.get(1)), "كودا سندي التجربة مختلفان");
            sourceItems.put(kind, item);
            if (selectedParty != null) sourceParties.put(kind, selectedParty);
            sources.put(kind, List.copyOf(records));
        }
        return sources.get(kind);
    }

    private String code(StoreTestData.Record record) {
        return data.read(record).get("code").toString();
    }

    private WarehouseCodeSearchPage search(List<StoreTestData.Record> records) {
        find(records.getFirst());
        return new WarehouseCodeSearchPage(
                driver,
                kind() == StoreMovementKind.ADDITION
                        ? "InventoryTransactions"
                        : "ItemTransactions-StorageTransfer");
    }

    private List<BigDecimal> balances() {
        var ownItem =
                (Map<?, ?>)
                        ((List<?>) data.read(sources.get(kind()).getFirst()).get("lines"))
                                .getFirst();
        var record = sourceItems.get(kind());
        Assert.assertEquals(ownItem.get("itemId"), record.id(), "مصدر رصيد صنف التجربة");
        return List.of(number(data.balance(record, 1)), number(data.balance(record, 2)));
    }

    private void unchanged(List<StoreTestData.Record> records, List<BigDecimal> before) {
        for (var record : records) {
            var saved = data.read(record);
            Assert.assertEquals(saved.get("notes"), record.name());
        }
        Assert.assertEquals(balances(), before, "البحث لا يغيّر رصيد الصنف في أي مخزن");
    }

    private void row(StoreTestData.Record record) {
        var row = DisplayedTableRow.findByText(driver, "الكود", code(record));
        DisplayedRowAssertions.text(row, code(record), "الكود");
        DisplayedRowAssertions.text(row, java.time.LocalDate.now().toString(), "تاريخ الحركة");
        if (kind() == StoreMovementKind.ADDITION) {
            DisplayedRowAssertions.text(row, "اذن استلام", "نوع الحركة");
            DisplayedRowAssertions.text(row, "الموردين", "نوع البند");
            DisplayedRowAssertions.text(row, sourceParties.get(kind()).name(), "المتعامل");
            DisplayedRowAssertions.amount(row, "3", "الكمية");
        } else {
            DisplayedRowAssertions.text(row, data.store(1).name(), "من مخزن");
            DisplayedRowAssertions.text(row, data.store(2).name(), "الي مخزن");
            DisplayedRowAssertions.text(row, "حركة جديدة", "حالة الترحيل");
        }
        Allure.addAttachment(
                "صف نتيجة البحث المطابقة",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    @Test(dataProvider = "searchableKinds")
    public void matchingCodeShowsOnlyItsDocumentAndCorrectVisibleValues(StoreMovementKind kind) {
        var records = sources(kind);
        var before = balances();
        var search = search(records);
        search.search(code(records.getLast()));
        search.waitForCodes(Set.of(code(records.getLast())));
        row(records.getLast());
        unchanged(records, before);
    }

    @Test(dataProvider = "searchableKinds")
    public void missingCodeClearsThePreviouslyDisplayedDocument(StoreMovementKind kind) {
        var records = sources(kind);
        var before = balances();
        var search = search(records);
        search.search(code(records.getFirst()));
        search.waitForCodes(Set.of(code(records.getFirst())));
        search.search("999999999999");
        Assert.assertTrue(search.waitForCodes(Set.of()).isEmpty());
        unchanged(records, before);
    }

    @Test(dataProvider = "searchableKinds")
    public void clearingCodeRestoresBothOwnedDocumentsAndTheirValues(StoreMovementKind kind) {
        var records = sources(kind);
        var before = balances();
        var search = search(records);
        search.search("999999999999");
        search.waitForCodes(Set.of());
        search.search("");
        search.waitForOwnedCodes(Set.of(code(records.getFirst()), code(records.getLast())));
        records.forEach(this::row);
        unchanged(records, before);
    }

    @Test
    public void matchingExchangeCodeShowsOnlyOwnedIssueWithCorrectValues() {
        verifyMatchingOrder(StoreMovementKind.EXCHANGE);
    }

    @Test
    public void missingExchangeCodeClearsPreviouslyDisplayedIssue() {
        verifyMissingOrder(StoreMovementKind.EXCHANGE);
    }

    @Test
    public void clearingExchangeCodeRestoresBothOwnedIssues() {
        verifyClearingOrder(StoreMovementKind.EXCHANGE);
    }

    @Test
    public void matchingManufacturingCodeShowsOnlyOwnedOrderWithCorrectValues() {
        verifyMatchingOrder(StoreMovementKind.MANUFACTURING);
    }

    @Test
    public void missingManufacturingCodeClearsPreviouslyDisplayedOrder() {
        verifyMissingOrder(StoreMovementKind.MANUFACTURING);
    }

    @Test
    public void clearingManufacturingCodeRestoresBothOwnedOrders() {
        verifyClearingOrder(StoreMovementKind.MANUFACTURING);
    }

    private List<OrderSource> prepareOrders(StoreMovementKind kind) {
        selected = kind;
        return orderSources.computeIfAbsent(
                kind,
                ignored -> {
                    var first = createOrder("3");
                    var second = createOrder("2");
                    Assert.assertNotEquals(first.code(), second.code(), "كودا السندين مختلفان");
                    return List.of(first, second);
                });
    }

    private OrderSource createOrder(String quantity) {
        data.beginScenario();
        marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
        prepare(null, defaultParty());
        add(item, "picker");
        page.smQuantity(item.name(), quantity);
        var record = save(false);
        assertEffect(quantity);
        var saved = data.read(record);
        var line = (Map<?, ?>) ((List<?>) saved.get("lines")).getFirst();
        sameNumber(line.get("quantity"), quantity);
        var component = kind() == StoreMovementKind.MANUFACTURING ? data.item(2) : null;
        return new OrderSource(
                record,
                item,
                component,
                selectedParty == null ? "" : selectedParty.name(),
                quantity,
                saved.get("code").toString(),
                saved,
                currentBalances(item, component));
    }

    private List<BigDecimal> currentBalances(
            StoreTestData.Record product, StoreTestData.Record component) {
        var result = new ArrayList<BigDecimal>();
        for (int store = 1; store <= 2; store++) {
            result.add(number(data.balance(product, store)).stripTrailingZeros());
            if (component != null)
                result.add(number(data.balance(component, store)).stripTrailingZeros());
        }
        return result;
    }

    private WarehouseCodeSearchPage openOrderSearch(OrderSource first) {
        find(first.record());
        return new WarehouseCodeSearchPage(driver, "InventoryTransactions");
    }

    private void verifyMatchingOrder(StoreMovementKind kind) {
        var orders = prepareOrders(kind);
        var search = openOrderSearch(orders.getFirst());
        var second = orders.getLast();
        search.search(second.code());
        search.waitForCodes(Set.of(second.code()));
        verifyOrderRow(second);
        verifyOrdersUnchanged(orders);
    }

    private void verifyMissingOrder(StoreMovementKind kind) {
        var orders = prepareOrders(kind);
        var first = orders.getFirst();
        var search = openOrderSearch(first);
        search.search(first.code());
        search.waitForCodes(Set.of(first.code()));
        search.search("999999999999");
        search.waitForCodes(Set.of());
        verifyOrdersUnchanged(orders);
    }

    private void verifyClearingOrder(StoreMovementKind kind) {
        var orders = prepareOrders(kind);
        var first = orders.getFirst();
        var second = orders.getLast();
        var search = openOrderSearch(first);
        search.search(second.code());
        search.waitForCodes(Set.of(second.code()));
        search.search("");
        search.waitForOwnedCodes(Set.of(first.code(), second.code()));
        orders.forEach(this::verifyOrderRow);
        verifyOrdersUnchanged(orders);
    }

    private void verifyOrderRow(OrderSource order) {
        var row = DisplayedTableRow.findByText(driver, "الكود", order.code());
        DisplayedRowAssertions.text(row, order.code(), "الكود");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                DocumentDates.parse(
                        order.saved().get("transactionDate").toString().substring(0, 10)),
                "تاريخ صف الإذن يطابق المستند المحفوظ");
        boolean exchange = kind() == StoreMovementKind.EXCHANGE;
        DisplayedRowAssertions.text(row, exchange ? "إذن صرف" : "إذن تصنيع", "نوع الحركة");
        DisplayedRowAssertions.text(row, exchange ? "العملاء" : "", "نوع البند");
        DisplayedRowAssertions.text(row, order.party(), "المتعامل");
        DisplayedRowAssertions.amount(row, order.quantity(), "الكمية");
        Allure.addAttachment(
                "صف الإذن الظاهر في الاستعراض",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    private void verifyOrdersUnchanged(List<OrderSource> orders) {
        for (var order : orders) {
            var stored = data.read(order.record());
            for (var key :
                    List.of("code", "storeId", "transactionType", "selectedDestinationId", "notes"))
                Assert.assertEquals(
                        stored.get(key), order.saved().get(key), "ثبات بيانات الإذن: " + key);
            var line = (Map<?, ?>) ((List<?>) stored.get("lines")).getFirst();
            Assert.assertEquals(line.get("itemId"), order.product().id(), "ثبات صنف الإذن");
            sameNumber(line.get("quantity"), order.quantity());
            Assert.assertEquals(
                    currentBalances(order.product(), order.component()),
                    order.balances(),
                    "البحث لا يغير أرصدة الصنف أو مكونات التصنيع في المخزنين");
        }
    }
}

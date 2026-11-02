/* شرح الملف: ست حالات مستقلة للبحث بكود أذون الاستلام والتحويل بين المخازن: كود مطابق، كود غير موجود، ومسح البحث. يجهز سندين مختلفين لكل شاشة، ويطابق صف النتيجة ويثبت أن البحث لا يغيّر السندات أو المخزون، ثم ينظف البيانات. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.*;
import Plugin_ERP.Util.DisplayedTableRow;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.util.*;

public final class StoreCodeFilterValuesTest extends StoreScenarioTest {
    private StoreMovementKind selected = StoreMovementKind.ADDITION;
    private final Map<StoreMovementKind, List<StoreTestData.Record>> sources =
            new EnumMap<>(StoreMovementKind.class);
    private final Map<StoreMovementKind, StoreTestData.Record> sourceItems =
            new EnumMap<>(StoreMovementKind.class);
    private final Map<StoreMovementKind, StoreTestData.Record> sourceParties =
            new EnumMap<>(StoreMovementKind.class);

    protected StoreMovementKind kind() {
        return selected;
    }

    protected StoreModulePage movementPage() {
        return new StoreModulePage(driver);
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
        search.waitForCodes(Set.of(code(records.getFirst()), code(records.getLast())));
        records.forEach(this::row);
        unchanged(records, before);
    }
}

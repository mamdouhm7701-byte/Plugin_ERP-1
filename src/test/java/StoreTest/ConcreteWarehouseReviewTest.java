package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ConcreteReviewPage;
import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;
import TestSupport.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteWarehouseReviewTest extends StoreMovementScreenTest {
    private StoreMovementKind selected;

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
        ConcreteReviewScope.require(driver);
    }

    @Test(description = "ERP-1778")
    public void receiptEditsOnlyTheSelectedQuantity() {
        prepare(null, "Suppliers");
        var other = ownItem(2);
        add(item, "picker");
        page.smQuantity(item.name(), "2");
        add(other, "picker");
        page.smQuantity(other.name(), "5");
        page.smQuantity(item.name(), "3");
        line(item, "3");
        line(other, "5");
        Assert.assertTrue(page.smSaves().isEmpty());
    }

    private void line(StoreTestData.Record record, String quantity) {
        Assert.assertEquals(page.smLineCount(record.name()), 1);
        sameNumber(page.smLineValues(record.name()).get("الكمية"), quantity);
    }

    @Override
    protected StoreTestData.Record ownItem(int index) {
        if (selected == StoreMovementKind.MANUFACTURING)
            return new StoreFixtureDefinitions(data).manufactured(index, false, true);
        return super.ownItem(index);
    }

    @Test(description = "ERP-1779")
    public void manufacturedItemUsesOnlyItsTwoOwnedIngredients() {
        selected = StoreMovementKind.MANUFACTURING;
        prepare(null, defaultParty());
        var first = data.item(2);
        var second = data.item(3);
        var before = number(data.balance(second, 1));
        var recipe = (List<?>) data.read(item).get("components");
        Assert.assertEquals(recipe.size(), 2);
        var ingredients = new HashMap<Object, BigDecimal>();
        for (Object raw : recipe) {
            var component = (Map<?, ?>) raw;
            var id = component.get("componentId");
            Assert.assertNotEquals(id, item.id());
            ingredients.put(id, number(component.get("requiredQuantity")));
        }
        sameNumber(ingredients.get(first.id()), "2");
        sameNumber(ingredients.get(second.id()), "1");
        fill("picker");
        line(item, "3");
        String firstCode = data.read(first).get("code").toString();
        String secondCode = data.read(second).get("code").toString();
        Assert.assertNotEquals(firstCode, secondCode);
        var shown =
                new ConcreteReviewPage(driver)
                        .ingredientsVisible(
                                first.name(), firstCode, second.name(), secondCode, item.name());
        var saved = save(false);
        assertEffect("3");
        fixtureBalance(second, 1, before.subtract(BigDecimal.valueOf(3)));
        Assert.assertEquals(((List<?>) data.read(saved).get("lines")).size(), 1);
        Assert.assertTrue(
                shown,
                "ERP-1779: both raw material codes must be shown on the manufacturing order");
    }

    @Test(description = "ERP-1783")
    public void reversingTransferFiltersReversesVisibleDocument() {
        selected = StoreMovementKind.TRANSFER;
        var outward = create("picker", false, defaultParty());
        String a = code(outward);
        var inward = fromSecondStore("1");
        String b = code(inward);
        Assert.assertNotEquals(a, b);
        fixtureBalance(item, 1, initial(item, 1).subtract(BigDecimal.valueOf(2)));
        fixtureBalance(item, 2, initial(item, 2).add(BigDecimal.valueOf(2)));
        filterDirection(1, 2, a, b);
        filterDirection(2, 1, b, a);
    }

    private void filterDirection(int from, int to, String included, String excluded) {
        var ui = new ConcreteReviewPage(driver);
        ui.open("storage-transfer/", "التحويل بين المخازن");
        if (ui.visible(ui.button("عرض التصفية"))) ui.click("عرض التصفية");
        String source = data.store(from).name();
        String destination = data.store(to).name();
        page.smChoose("من مخزن", source);
        page.smChoose("الي مخزن", destination);
        ui.requireOnlyCode(included, excluded);
        var row = DisplayedTableRow.findByText(driver, "الكود", included);
        DisplayedRowAssertions.text(row, source, "من مخزن");
        DisplayedRowAssertions.text(row, destination, "الي مخزن");
    }

    private String code(StoreTestData.Record record) {
        return data.read(record).get("code").toString();
    }

    private StoreTestData.Record fromSecondStore(String quantity) {
        marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
        page.smOpen(selected.route + "/new");
        page.smCapture(marker, data.store(2).id(), item.id());
        boolean transfer = selected == StoreMovementKind.TRANSFER;
        String label = transfer ? "من مخزن" : "المخزن";
        page.smChoose(label, data.store(2).name());
        if (transfer) {
            page.smChoose("الي مخزن", data.store(1).name());
            Assert.assertTrue(page.smChoiceSelected("الي مخزن", data.store(1).name()));
        }
        Assert.assertTrue(page.smChoiceSelected(label, data.store(2).name()));
        page.smNotes(marker);
        add(item, "picker");
        page.smQuantity(item.name(), quantity);
        line(item, quantity);
        return new StoreSaveVerification(this).save(false, 2, 1);
    }

    @Test(description = "ERP-1784")
    public void damageDetailKeepsStoreDateAndQuantity() {
        selected = StoreMovementKind.TRANSFER;
        create("picker", false, defaultParty());
        selected = StoreMovementKind.DAMAGE;
        marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
        var first = create("picker", false, defaultParty());
        var second = fromSecondStore("1");
        Assert.assertNotEquals(code(first), code(second));
        marker = first.name();
        find(first);
        var row = page.smDisplayedOwnedRow(marker);
        DisplayedRowAssertions.text(row, code(first), "الكود");
        DisplayedRowAssertions.text(row, data.store(1).name(), "اسم المخزن");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                LocalDate.now());
        page.smEdit(selected.route, first.id(), marker, item.name());
        Assert.assertTrue(page.smChoiceSelected("المخزن", data.store(1).name()));
        line(item, "3");
    }
}

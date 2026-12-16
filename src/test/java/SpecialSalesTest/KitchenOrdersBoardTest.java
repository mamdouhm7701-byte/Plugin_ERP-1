/* شرح الملف: يراجع عزل بطاقات المطبخ والتصفية والإخفاء والفواتير المكتملة لطلبات مملوكة، دون إغلاق جماعي. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.Coverage.KitchenOrderCompletionPage;
import Plugin_ERP.System_Modules.Login.Coverage.KitchenOrdersBoardPage;
import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;
import io.qameta.allure.Story;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class KitchenOrdersBoardTest extends SpecialSalesScenario {
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    protected boolean requiresRestaurantProfile() {
        return true;
    }

    @Test
    @Story("طلبان مملوكان يظهران على بطاقتين منفصلتين بصنفيهما")
    public void ownedInternalAndExternalOrdersStayOnSeparateCards() {
        var orders = holdPair(false);
        var board = openBoard();
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        board.requireCard(orders.otherCode, orders.otherItemName);
        Assert.assertFalse(board.cardVisible(orders.ownedCode, orders.otherItemName));
        Assert.assertFalse(board.cardVisible(orders.otherCode, orders.ownedItemName));
        assertListed(board, orders.owned, orders.ownedItemId, "internal");
        assertListed(board, orders.other, orders.otherItemId, "external");
        board.requireTable(orders.ownedCode, orders.ownedItemName, orders.ownedTableCode);
        Assert.assertFalse(
                board.cardShowsTable(
                        orders.otherCode, orders.otherItemName, orders.ownedTableCode));
        board.requireLabel(orders.otherCode, orders.otherItemName, "external");
        Assert.assertFalse(
                board.cardShowsLabel(orders.ownedCode, orders.ownedItemName, "external"));
        finish(orders);
    }

    @Test
    @Story("إغلاق الطلب المملوك يترك طلب المقارنة مفتوحًا دون خصم مخزون إضافي")
    public void closingOwnedOrderLeavesComparisonOrderOpen() {
        var orders = holdPair(false);
        complete(orders.owned, orders.ownedItem, orders.ownedItemId, orders.ownedItemName);
        number(data.balance(orders.ownedItem, 1), "999");
        number(data.balance(orders.otherItem, 1), "999");
        var board = openBoard();
        board.requireNoCard(orders.ownedCode, orders.ownedItemName);
        board.requireCard(orders.otherCode, orders.otherItemName);
        Assert.assertEquals(data.read(orders.other).get("isComplete"), false);
        finish(orders);
    }

    @Test
    @Story("إخفاء الطلبات المكتملة يخفي البطاقة المكتملة ويبقي طلب المقارنة")
    public void hidingCompletedLinesHidesOwnedCardAndKeepsComparison() {
        var orders = holdPair(false);
        completeLines(orders.owned, orders.ownedItemId, orders.ownedItemName);
        var board = openBoard();
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        board.hideCompleted(true);
        board.requireNoCard(orders.ownedCode, orders.ownedItemName);
        board.requireCard(orders.otherCode, orders.otherItemName);
        board.hideCompleted(false);
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        finish(orders);
    }

    @Test
    @Story("تصفية تصنيف الطلب المملوك تبقيه وتخفي طلب التصنيف الآخر")
    public void ownedCategoryFilterKeepsOwnedOrderAndHidesOtherCategory() {
        var orders = holdPair(true);
        var board = openBoard();
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        board.requireCard(orders.otherCode, orders.otherItemName);
        board.selectCategory(orders.ownedCategory);
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        board.requireNoCard(orders.otherCode, orders.otherItemName);
        board.selectCategory("الكل");
        board.requireCard(orders.otherCode, orders.otherItemName);
        finish(orders);
    }

    @Test
    @Story("قائمة الفواتير المكتملة تعرض الطلب المغلق لليوم وتستبعده خارج الفترة")
    public void completedInvoicesShowClosedOwnedOrderForTodayOnly() {
        var orders = holdPair(false);
        complete(orders.owned, orders.ownedItem, orders.ownedItemId, orders.ownedItemName);
        var board = openBoard();
        board.openCompletedInvoices();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(orders.ownedCode));
        Assert.assertFalse(board.completedShows(orders.otherCode));
        String yesterday = LocalDate.now().minusDays(1).toString();
        board.setCompletedRange(yesterday, yesterday);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> !board.completedShows(orders.ownedCode));
        String today = LocalDate.now().toString();
        board.setCompletedRange(today, today);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(orders.ownedCode));
        board.closeCompletedInvoices();
        finish(orders);
    }

    @Test
    @Story("إعادة فتح الفاتورة المكتملة تعيد الطلب المملوك للوحة وتترك طلب المقارنة")
    public void reopeningOwnedClosedOrderReturnsItToTheBoard() {
        var orders = holdPair(false);
        complete(orders.owned, orders.ownedItem, orders.ownedItemId, orders.ownedItemName);
        var board = openBoard();
        board.openCompletedInvoices();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(orders.ownedCode));
        board.reopenOwned(
                orders.owned.id(),
                orders.ownedCode,
                () -> owned(orders.owned, orders.ownedItemId, data.read(orders.owned)));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> Boolean.FALSE.equals(data.read(orders.owned).get("isComplete")));
        board.requireCard(orders.ownedCode, orders.ownedItemName);
        board.requireCard(orders.otherCode, orders.otherItemName);
        number(data.balance(orders.ownedItem, 1), "999");
        finish(orders);
    }

    @Test
    @Story("فلتر الطاولة في الفواتير المكتملة يبقي الطلب الداخلي ويخفي الطلب الخارجي")
    public void completedTableFilterKeepsOwnedInternalAndHidesExternal() {
        var orders = holdPair(false);
        complete(orders.owned, orders.ownedItem, orders.ownedItemId, orders.ownedItemName);
        complete(orders.other, orders.otherItem, orders.otherItemId, orders.otherItemName);
        var board = openBoard();
        board.openCompletedInvoices();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                board.completedShows(orders.ownedCode)
                                        && board.completedShows(orders.otherCode));
        board.setCompletedTable(orders.ownedTableId);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                board.completedShows(orders.ownedCode)
                                        && !board.completedShows(orders.otherCode));
        board.setCompletedTable(null);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(orders.otherCode));
        board.closeCompletedInvoices();
        finish(orders);
    }

    private Pair holdPair(boolean separateCategory) {
        var table = data.table();
        var ownedItem = item;
        SpecialSalesTestData.Record otherItem = data.item(2);
        String ownedCategory = data.category().name();
        String otherCategory = ownedCategory;
        if (separateCategory) {
            var category =
                    data.fixture(
                            "kitchen-other-category",
                            "ItemCategories",
                            SpecialSalesTestData.fields(
                                    "isMain",
                                    false,
                                    "isForResturants",
                                    true,
                                    "isForPOS",
                                    true,
                                    "parentCategoryId",
                                    data.mainCategory().id()));
            var values = data.itemValues();
            values.put("categoryId", category.id());
            otherItem = data.fixture("kitchen-other-item", "Items", values);
            otherCategory = category.name();
        }
        var owned = holdInternal(ownedItem, table);
        var other = holdExternal(otherItem, otherCategory);
        number(data.balance(ownedItem, 1), "999");
        number(data.balance(otherItem, 1), "999");
        return new Pair(
                owned,
                other,
                ownedItem,
                otherItem,
                data.read(owned).get("code").toString(),
                data.read(other).get("code").toString(),
                ownedItem.name(),
                otherItem.name(),
                ownedItem.id(),
                otherItem.id(),
                ownedCategory,
                data.read(table).get("code").toString(),
                table.id());
    }

    private SpecialSalesTestData.Record holdInternal(
            SpecialSalesTestData.Record ownedItem, SpecialSalesTestData.Record table) {
        item = ownedItem;
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        restaurant.type("داخلية");
        restaurant.selectTable(data.read(table).get("code").toString());
        add();
        page.waitTotal("100");
        prepareSave();
        restaurant.hold();
        return saved();
    }

    private SpecialSalesTestData.Record holdExternal(
            SpecialSalesTestData.Record otherItem, String category) {
        item = otherItem;
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        restaurant.type("خارجية");
        page.addItem(
                otherItem.name(),
                String.valueOf(otherItem.values().get("mainUnitBarcode")),
                category);
        page.waitTotal("100");
        prepareSave();
        restaurant.hold();
        return saved();
    }

    private KitchenOrdersBoardPage openBoard() {
        var board = new KitchenOrdersBoardPage(driver);
        board.open();
        return board;
    }

    private void finish(Pair orders) {
        if (!Boolean.TRUE.equals(data.read(orders.owned).get("isComplete")))
            complete(orders.owned, orders.ownedItem, orders.ownedItemId, orders.ownedItemName);
        if (!Boolean.TRUE.equals(data.read(orders.other).get("isComplete")))
            complete(orders.other, orders.otherItem, orders.otherItemId, orders.otherItemName);
    }

    private void complete(
            SpecialSalesTestData.Record invoice,
            SpecialSalesTestData.Record ownedItem,
            Object itemId,
            String itemName) {
        var stored = data.read(invoice);
        new KitchenOrderCompletionPage(driver)
                .complete(
                        invoice.id(),
                        stored.get("code").toString(),
                        invoice.name(),
                        itemId,
                        itemName,
                        () -> owned(invoice, itemId, data.read(invoice)),
                        flag -> lineFlag(invoice, itemId, flag));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> Boolean.TRUE.equals(data.read(invoice).get("isComplete")));
        number(data.balance(ownedItem, 1), "999");
    }

    private void completeLines(
            SpecialSalesTestData.Record invoice, Object itemId, String itemName) {
        var stored = data.read(invoice);
        new KitchenOrderCompletionPage(driver)
                .completeLines(
                        invoice.id(),
                        stored.get("code").toString(),
                        invoice.name(),
                        itemId,
                        itemName,
                        () -> owned(invoice, itemId, data.read(invoice)),
                        flag -> lineFlag(invoice, itemId, flag));
    }

    private boolean owned(
            SpecialSalesTestData.Record invoice, Object itemId, Map<String, Object> stored) {
        return stored != null
                && invoice.name().equals(stored.get("notes"))
                && stored.get("lines") instanceof List<?> lines
                && !lines.isEmpty()
                && lines.stream()
                        .allMatch(
                                v ->
                                        v instanceof Map<?, ?> line
                                                && itemId.equals(line.get("itemId")));
    }

    private boolean lineFlag(SpecialSalesTestData.Record invoice, Object itemId, String flag) {
        var lines = (List<?>) data.read(invoice).get("lines");
        return lines.stream()
                .anyMatch(
                        v ->
                                v instanceof Map<?, ?> line
                                        && itemId.equals(line.get("itemId"))
                                        && Boolean.TRUE.equals(line.get(flag)));
    }

    private void assertListed(
            KitchenOrdersBoardPage board,
            SpecialSalesTestData.Record invoice,
            Object itemId,
            String type) {
        var listed = board.listed(invoice.id());
        Assert.assertNotNull(listed);
        Assert.assertEquals(String.valueOf(listed.get("id")), String.valueOf(invoice.id()));
        String actual = String.valueOf(listed.get("restaurantInvoiceType")).toLowerCase();
        Assert.assertTrue(
                actual.equals(type)
                        || (type.equals("internal") && actual.equals("1"))
                        || (type.equals("external") && actual.equals("2")),
                "Unexpected kitchen order type: " + actual);
        Assert.assertTrue(
                ((List<?>) listed.get("lines"))
                        .stream()
                                .anyMatch(
                                        v ->
                                                v instanceof Map<?, ?> line
                                                        && itemId.equals(line.get("itemId"))));
    }

    private record Pair(
            SpecialSalesTestData.Record owned,
            SpecialSalesTestData.Record other,
            SpecialSalesTestData.Record ownedItem,
            SpecialSalesTestData.Record otherItem,
            String ownedCode,
            String otherCode,
            String ownedItemName,
            String otherItemName,
            Object ownedItemId,
            Object otherItemId,
            String ownedCategory,
            String ownedTableCode,
            Object ownedTableId) {}
}

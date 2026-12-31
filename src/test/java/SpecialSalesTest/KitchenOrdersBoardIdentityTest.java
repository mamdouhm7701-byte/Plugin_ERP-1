/* شرح الملف: يراجع ملاحظات الصنف وطلب التوصيل وبحث الفواتير المكتملة لطلبات مطبخ مملوكة، دون إغلاق جماعي. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.Coverage.KitchenOrderCompletionPage;
import Plugin_ERP.System_Modules.Login.Coverage.KitchenOrdersBoardPage;
import io.qameta.allure.Story;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class KitchenOrdersBoardIdentityTest extends KitchenBoardScenario {
    @Test
    @Story("تظهر ملاحظة الصنف تحت اسمه في بطاقة طلب المطبخ")
    public void ownedInternalCardShowsSavedNotes() {
        var table = data.table();
        String itemNote = "بدون بصل";
        var owned = holdInternal(item, table, itemNote);
        Assert.assertTrue(
                ((List<?>) owned.values().get("lines"))
                        .stream()
                                .anyMatch(
                                        v ->
                                                v instanceof Map<?, ?> line
                                                        && item.id().equals(line.get("itemId"))
                                                        && itemNote.equals(line.get("notes"))),
                "Missing item note in the submitted order line");
        var board = openBoard();
        String code = data.read(owned).get("code").toString();
        board.requireCard(code, item.name());
        board.requireNotes(code, item.name(), itemNote);
        var listed = board.listed(owned.id());
        Assert.assertNotNull(listed, "Owned order missing from the kitchen board");
        Assert.assertTrue(
                ((List<?>) listed.get("lines"))
                        .stream()
                                .anyMatch(
                                        v ->
                                                v instanceof Map<?, ?> line
                                                        && item.name()
                                                                .equals(line.get("itemArabicName"))
                                                        && (line.get("itemId") == null
                                                                || item.id()
                                                                        .equals(line.get("itemId")))
                                                        && itemNote.equals(line.get("notes"))),
                "Missing item note on the owned kitchen line");
        finish(owned, item, item.id(), item.name());
    }

    @Test
    @Story("طلب التوصيل يظهر بنوعه دون طاولة ودون نوع خارجي")
    public void ownedDeliveryOrderShowsDeliveryLabelWithoutTable() {
        var table = data.table();
        var ownedItem = item;
        var otherItem = data.item(2);
        var owned = saveDelivery(ownedItem);
        var other = saveExternal(otherItem, data.category().name());
        number(data.balance(ownedItem, 1), "999");
        number(data.balance(otherItem, 1), "999");
        var board = openBoard();
        String ownedCode = data.read(owned).get("code").toString();
        String otherCode = data.read(other).get("code").toString();
        board.requireCard(ownedCode, ownedItem.name());
        board.requireCard(otherCode, otherItem.name());
        assertListed(board, owned, ownedItem.id(), "delivery");
        board.requireLabel(ownedCode, ownedItem.name(), "delivery");
        Assert.assertFalse(board.cardShowsLabel(ownedCode, ownedItem.name(), "external"));
        Assert.assertFalse(
                board.cardShowsTable(
                        ownedCode, ownedItem.name(), data.read(table).get("code").toString()));
        finish(owned, ownedItem, ownedItem.id(), ownedItem.name());
        finish(other, otherItem, otherItem.id(), otherItem.name());
    }

    @Test
    @Story("بحث الفواتير المكتملة بكود الطلب المملوك يخفي فاتورة المقارنة ثم يعيدها بعد المسح")
    public void completedSearchKeepsOwnedCodeAndHidesComparison() {
        var table = data.table();
        var ownedItem = item;
        var otherItem = data.item(2);
        var owned = holdInternal(ownedItem, table);
        var other = saveExternal(otherItem, data.category().name());
        complete(owned, ownedItem, ownedItem.id(), ownedItem.name());
        complete(other, otherItem, otherItem.id(), otherItem.name());
        String ownedCode = data.read(owned).get("code").toString();
        String otherCode = data.read(other).get("code").toString();
        var board = openBoard();
        board.openCompletedInvoices();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(ownedCode) && board.completedShows(otherCode));
        board.searchCompleted(ownedCode);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(ownedCode) && !board.completedShows(otherCode));
        board.searchCompleted("");
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> board.completedShows(otherCode));
        board.closeCompletedInvoices();
    }

    private KitchenOrdersBoardPage openBoard() {
        var board = new KitchenOrdersBoardPage(driver);
        board.open();
        return board;
    }

    private void finish(
            SpecialSalesTestData.Record invoice,
            SpecialSalesTestData.Record ownedItem,
            Object itemId,
            String itemName) {
        if (!Boolean.TRUE.equals(data.read(invoice).get("isComplete")))
            complete(invoice, ownedItem, itemId, itemName);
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
        String actual = String.valueOf(listed.get("restaurantInvoiceType")).toLowerCase();
        Assert.assertTrue(
                actual.equals(type) || (type.equals("delivery") && actual.equals("3")),
                "Unexpected kitchen order type: " + actual);
        Assert.assertTrue(
                ((List<?>) listed.get("lines"))
                        .stream()
                                .anyMatch(
                                        v ->
                                                v instanceof Map<?, ?> line
                                                        && itemId.equals(line.get("itemId"))));
    }
}

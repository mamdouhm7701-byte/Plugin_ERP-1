package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;
import SpecialSalesTest.SpecialSalesTestData.Record;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.testng.Assert;

/** Prepare open kitchen orders through the actions available for each restaurant order type. */
abstract class KitchenBoardScenario extends SpecialSalesScenario {
    @Override
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    @Override
    protected boolean requiresRestaurantProfile() {
        return true;
    }

    protected Record holdInternal(Record subject, Record table) {
        return holdInternal(subject, table, null);
    }

    private RestaurantInvoicePage openTable(String code) {
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        restaurant.type("داخلية");
        restaurant.selectTable(code);
        return restaurant;
    }

    RestaurantInvoicePage prepareKitchenTable(Object tableId, String code, Object storeId) {
        var restaurant = openTable(code);
        if (restaurant.missingKitchenDefaults(tableId, defaults.id())) {
            // A menu opened before the branch defaults arrived can keep a blank draft forever.
            // Re-read the owned branch and reopen once, before any line, journal or save.
            var branch = data.branchFor(defaults);
            if (!defaults.id().equals(branch.get("id"))
                    || !storeId.equals(branch.get("defaultStoreId"))
                    || !customer.id().equals(branch.get("defaultCustomerId")))
                throw new IllegalStateException(
                        "Kitchen branch defaults changed before adding the item");
            data.syncBranch(branch);
            restaurant = openTable(code);
            if (restaurant.missingKitchenDefaults(tableId, defaults.id()))
                throw new IllegalStateException(
                        "Kitchen draft still has no store or customer after reopening");
        }
        restaurant.awaitKitchenTable(storeId, tableId);
        return restaurant;
    }

    protected Record holdInternal(Record subject, Record table, String itemNote) {
        var storeId = data.store(1).id();
        var restaurant =
                prepareKitchenTable(table.id(), data.read(table).get("code").toString(), storeId);
        prepareLine(subject, data.category().name());
        if (itemNote != null) restaurant.itemNotes(subject.name(), itemNote);
        restaurant.awaitKitchenLine(storeId, table.id(), subject.id());
        prepareSave();
        restaurant.hold();
        restaurant.awaitKitchenHoldResult();
        var invoice = openOrder("Internal", true);
        requireSubmittedStore(invoice.values(), storeId, subject.id());
        return invoice;
    }

    static void requireSubmittedStore(Map<String, Object> values, Object storeId, Object itemId) {
        Assert.assertEquals(values.get("storeId"), storeId, "Unexpected kitchen invoice store");
        Assert.assertTrue(
                values.get("lines") instanceof List<?> lines
                        && lines.size() == 1
                        && lines.getFirst() instanceof Map<?, ?> line
                        && itemId.equals(line.get("itemId"))
                        && storeId.equals(line.get("storeId")),
                "Submitted kitchen line must contain the owned item and store");
    }

    protected Record saveExternal(Record subject, String category) {
        return payForKitchen(subject, category, "خارجية", "External");
    }

    protected Record saveDelivery(Record subject) {
        return payForKitchen(subject, data.category().name(), "توصيل", "Delivery");
    }

    private void prepareLine(Record subject, String category) {
        page.addItem(subject.name(), subject.values().get("mainUnitBarcode").toString(), category);
        page.waitTotal("100");
        page.notes(page.captureMarker());
    }

    private Record payForKitchen(Record subject, String category, String label, String type) {
        var payment = data.payment();
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        restaurant.type(label);
        prepareLine(subject, category);
        var net = new BigDecimal(page.document().get("net").toString());
        restaurant.openPayment();
        page.addOtherPayment(payment.name(), net.toPlainString());
        prepareSave();
        restaurant.payAndClose();
        var invoice = openOrder(type, false);
        RestaurantTaxAssertions.payment(data.read(invoice), payment.id(), net);
        return invoice;
    }

    private Record openOrder(String type, boolean held) {
        var invoice = saved();
        Assert.assertEquals(invoice.values().get("restaurantInvoiceType"), type);
        var stored = data.read(invoice);
        Assert.assertEquals(stored.get("notes"), invoice.name(), "Saved kitchen order marker");
        Assert.assertEquals(stored.get("isOnHold"), held, "Unexpected restaurant hold state");
        Assert.assertEquals(stored.get("isComplete"), false, "Order must be open in the kitchen");
        return invoice;
    }
}

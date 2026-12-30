package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import SpecialSalesTest.SpecialSalesTestData.Record;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Exercise the real kitchen preparation and restaurant controls without an ERP session. */
public final class KitchenBoardOrderContractTest {
    private static Map<String, Object> blankKitchenTable() {
        return Map.of(
                "tableId",
                "table",
                "restaurantInvoiceType",
                "Internal",
                "transactionChannel",
                "Resturant",
                "notes",
                "QA-SP-marker",
                "lines",
                List.of(),
                "payments",
                List.of());
    }

    @Test
    public void missingRestaurantDefaultsReopenOnlyAnEmptyOwnedTableOnce() {
        var api = new SpecialSalesFixtureApiStub();
        api.branch.put("defaultCustomerId", "customer");
        try (var fixtures = new SpecialSalesTestData(api.driver())) {
            fixtures.beginScenario();
            var controls = new Controls("");
            var scenario =
                    new KitchenBoardScenario() {
                        @Override
                        protected void restartPage() {
                            controls.actions.add("open");
                            page = new RestaurantInvoicePage(controls.driver());
                            controls.draft =
                                    controls.actions.size() == 1
                                            ? blankKitchenTable()
                                            : Map.of(
                                                    "storeId",
                                                    "existing-store",
                                                    "dealerId",
                                                    "customer",
                                                    "tableId",
                                                    "table",
                                                    "lines",
                                                    List.of());
                        }
                    };
            scenario.data = fixtures;
            scenario.customer = new Record("Customers", "customer", "customer", Map.of());
            scenario.defaults =
                    new Record(
                            "SpecialSalesBranchDefaults",
                            api.activeBranch,
                            "defaults",
                            Map.of("branchId", api.activeBranch));
            scenario.prepareKitchenTable("table", "6", "existing-store");
            Assert.assertEquals(
                    controls.actions,
                    List.of("open", "Internal", "table", "open", "Internal", "table"));
            controls.actions.clear();
            api.branch.put("defaultCustomerId", "changed");
            Assert.expectThrows(
                    IllegalStateException.class,
                    () -> scenario.prepareKitchenTable("table", "6", "existing-store"));
            Assert.assertEquals(controls.actions, List.of("open", "Internal", "table"));
            Assert.assertEquals(api.branch.get("defaultCustomerId"), "changed");
        }
    }

    @Test
    public void aBusyOrPopulatedKitchenTableCannotBeReopened() {
        var draft = new java.util.HashMap<>(blankKitchenTable());
        var page =
                restaurant(
                        script -> {
                            if (script.contains("JSON.stringify(vm.selectedItem)")) return draft;
                            Assert.assertTrue(script.contains("c.attempts.length"));
                            return false;
                        });
        Assert.assertFalse(page.missingKitchenDefaults("table", "branch"));
        for (var value : List.of("id", "storeId", "dealerId", "lines", "payments", "isOnHold")) {
            draft.put(
                    value,
                    switch (value) {
                        case "lines", "payments" -> List.of("existing");
                        case "isOnHold" -> true;
                        default -> "existing";
                    });
            Assert.assertFalse(
                    restaurant(
                                    script -> {
                                        Assert.assertTrue(
                                                script.contains("JSON.stringify(vm.selectedItem)"));
                                        return draft;
                                    })
                            .missingKitchenDefaults("table", "branch"));
            draft.clear();
            draft.putAll(blankKitchenTable());
        }
    }

    @Test
    public void internalDraftCanInheritItsStoreWhenTheOrderIsHeld() {
        var reads = new AtomicInteger();
        var page =
                restaurant(
                        script -> {
                            Assert.assertTrue(script.contains("JSON.stringify(vm.selectedItem)"));
                            var line = Map.of("itemId", "item", "notes", "بدون بصل");
                            return switch (reads.incrementAndGet()) {
                                case 1 -> Map.of("tableId", "table", "lines", List.of());
                                case 2 ->
                                        Map.of(
                                                "tableId", "table", "storeId", "store", "lines",
                                                List.of());
                                case 3 ->
                                        Map.of(
                                                "tableId",
                                                "table",
                                                "storeId",
                                                "other",
                                                "lines",
                                                List.of(line));
                                case 4 ->
                                        Map.of(
                                                "tableId",
                                                "table",
                                                "storeId",
                                                "store",
                                                "lines",
                                                List.of(
                                                        Map.of(
                                                                "itemId", "item", "storeId",
                                                                "other")));
                                case 5 ->
                                        Map.of(
                                                "tableId",
                                                "table",
                                                "storeId",
                                                "store",
                                                "lines",
                                                List.of(line));
                                default ->
                                        throw new AssertionError(
                                                "The line store is assigned during hold, not before it");
                            };
                        });
        page.awaitKitchenTable("store", "table");
        Assert.assertEquals(reads.get(), 2);
        page.awaitKitchenLine("store", "table", "item");
        Assert.assertEquals(reads.get(), 5);
    }

    @Test
    public void submittedKitchenLineMustCarryTheOwnedItemAndStore() {
        var valid = Map.of("itemId", "item", "storeId", "store");
        KitchenBoardScenario.requireSubmittedStore(
                Map.of("storeId", "store", "lines", List.of(valid)), "store", "item");
        for (var invalid :
                List.of(
                        Map.of("itemId", "item"),
                        Map.of("itemId", "item", "storeId", "other"),
                        Map.of("itemId", "other", "storeId", "store"))) {
            Assert.expectThrows(
                    AssertionError.class,
                    () ->
                            KitchenBoardScenario.requireSubmittedStore(
                                    Map.of("storeId", "store", "lines", List.of(invalid)),
                                    "store",
                                    "item"));
        }
    }

    @Test
    public void rejectedKitchenHoldReportsStatusWithoutReplayingTheSave() {
        var reads = new AtomicInteger();
        var page =
                restaurant(
                        script -> {
                            Assert.assertTrue(script.contains("c.errors"));
                            Assert.assertEquals(reads.incrementAndGet(), 1);
                            return "HTTP 500";
                        });
        var failure = Assert.expectThrows(AssertionError.class, page::awaitKitchenHoldResult);
        Assert.assertTrue(failure.getMessage().contains("HTTP 500"));
        restaurant(script -> "saved").awaitKitchenHoldResult();
    }

    private RestaurantInvoicePage restaurant(Function<String, Object> result) {
        return new RestaurantInvoicePage(
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                                (proxy, method, args) -> {
                                    Assert.assertEquals(method.getName(), "executeScript");
                                    return result.apply(args[0].toString());
                                }));
    }

    @Test
    public void externalAndDeliveryPayOnceEvenWhenTheCatalogResetsTheCategory() {
        for (String type : List.of("External", "Delivery")) {
            var api = new SpecialSalesFixtureApiStub();
            try (var fixtures = new SpecialSalesTestData(api.driver())) {
                fixtures.beginScenario();
                var payment = fixtures.payment();
                var controls = new Controls(payment.name());
                var order =
                        new Record(
                                "ItemTransactions-RestaurantSales",
                                "order",
                                "QA-SP-marker",
                                Map.of("restaurantInvoiceType", type));
                api.records.put(
                        "order",
                        Map.of(
                                "id",
                                "order",
                                "notes",
                                order.name(),
                                "isOnHold",
                                false,
                                "isComplete",
                                false,
                                "payments",
                                List.of(
                                        Map.of(
                                                "otherPaymentMethodId",
                                                payment.id(),
                                                "value",
                                                115))));
                var scenario =
                        new KitchenBoardScenario() {
                            @Override
                            protected void restartPage() {
                                page = new RestaurantInvoicePage(controls.driver());
                            }

                            @Override
                            protected void prepareSave() {
                                controls.actions.add("journal");
                            }

                            @Override
                            protected Record saved() {
                                Assert.assertTrue(controls.saved);
                                return order;
                            }
                        };
                scenario.data = fixtures;
                var item =
                        new Record(
                                "Items", "item", "QA-SP-subject", Map.of("mainUnitBarcode", "QA"));
                if (type.equals("External"))
                    scenario.saveExternal(item, fixtures.category().name());
                else scenario.saveDelivery(item);
                Assert.assertEquals(
                        controls.actions,
                        List.of(
                                type,
                                "category",
                                "category",
                                "item",
                                "pay",
                                "115",
                                "journal",
                                "save"));
            }
        }
    }

    private static final class Controls {
        private final String payment;
        private final List<String> actions = new ArrayList<>();
        private Map<String, Object> draft;
        private int selections;
        private boolean paid, saved;

        Controls(String payment) {
            this.payment = payment;
        }

        WebDriver driver() {
            return (WebDriver)
                    Proxy.newProxyInstance(
                            getClass().getClassLoader(),
                            new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                            (proxy, method, args) ->
                                    switch (method.getName()) {
                                        case "executeScript" -> script(args[0].toString());
                                        case "findElements" -> {
                                            String by = args[0].toString();
                                            Assert.assertFalse(
                                                    by.contains("تعليق"),
                                                    "No hold button for non-table orders");
                                            yield by.contains("QA-SP-subject") && selections < 2
                                                    ? List.of()
                                                    : List.of(element(by));
                                        }
                                        case "toString" -> "Offline kitchen";
                                        default -> throw new AssertionError(method.getName());
                                    });
        }

        private Object script(String script) {
            if (draft != null && script.contains("JSON.stringify(vm.selectedItem)")) return draft;
            if (draft != null && script.contains("c.attempts.length")) return true;
            if (script.contains("?.marker")) return "QA-SP-marker";
            if (script.contains("?.saves"))
                return saved ? List.of(Map.of("id", "order")) : List.of();
            if (script.contains("?.pending")) return false;
            if (script.contains("JSON.stringify(vm.selectedItem)"))
                return Map.of(
                        "net",
                        115,
                        "total",
                        100,
                        "lines",
                        List.of(Map.of("name", "QA-SP-subject")),
                        "payments",
                        paid ? List.of(115) : List.of());
            if (script.contains("scrollIntoView")) return null;
            if (script.contains("vm.allItems") || script.contains("Math.abs")) return true;
            throw new AssertionError("Unexpected restaurant script");
        }

        private WebElement element(String by) {
            return (WebElement)
                    Proxy.newProxyInstance(
                            getClass().getClassLoader(),
                            new Class<?>[] {WebElement.class},
                            (proxy, method, args) ->
                                    switch (method.getName()) {
                                        case "isEnabled", "isDisplayed" -> true;
                                        case "getDomAttribute" -> "catalog-tile";
                                        case "getText" -> payment;
                                        case "findElements" -> List.of();
                                        case "sendKeys" -> {
                                            String value = ((CharSequence[]) args[0])[0].toString();
                                            if (value.equals("115")) actions.add(value);
                                            yield null;
                                        }
                                        case "click" -> {
                                            if (by.contains("داخلية")) actions.add("Internal");
                                            if (by.contains("normalize-space()='6'"))
                                                actions.add("table");
                                            if (by.contains("خارجية")) actions.add("External");
                                            if (by.contains("توصيل")) actions.add("Delivery");
                                            if (by.contains("QA-SP-category")) {
                                                selections++;
                                                actions.add("category");
                                            }
                                            if (by.contains("QA-SP-subject")) actions.add("item");
                                            if (by.contains("'دفع'")) actions.add("pay");
                                            if (by.contains("feather-plus")) paid = true;
                                            if (by.contains("sidebar-invoice-add-payment")
                                                    && by.contains("حفظ")) {
                                                actions.add("save");
                                                saved = true;
                                            }
                                            yield null;
                                        }
                                        default -> throw new AssertionError(method.getName());
                                    });
        }
    }
}

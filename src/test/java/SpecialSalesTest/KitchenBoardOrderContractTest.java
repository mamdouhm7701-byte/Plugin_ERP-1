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

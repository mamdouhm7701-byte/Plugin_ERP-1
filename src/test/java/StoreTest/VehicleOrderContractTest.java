package StoreTest;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class VehicleOrderContractTest {
    @Test
    public void sharedAndBlockSuitesKeepVehicleCoverageWithoutInheritedCases() throws Exception {
        var orders =
                Set.of(
                        "StoreTest.ExchangeOrderTest#vehicleIssueRetainsCarAndReducesStock",
                        "StoreTest.ExchangeOrderTest#issueReportMatchesSelectedVehicle",
                        "StoreTest.AdditionOrderTest#vehicleReceiptRetainsCarAndIncreasesStock",
                        "StoreTest.AdditionOrderTest#receiptReportMatchesSelectedVehicle");
        for (boolean block : List.of(false, true)) {
            var expected = new HashSet<>(orders);
            if (block) {
                expected.add(
                        "Invoice.ConcreteBlockSystemTest#enabledBlockSystemShowsCustomerAndMixFieldsOnExchangeOrder");
                expected.add(
                        "Invoice.ConcreteBlockSystemTest#enabledBlockSystemRejectsExchangeSaveWithoutCustomer");
            } else {
                expected.add("CoverageTest.VehicleDirectoryTest#ownedDriverAppearsInDriverList");
                expected.add("CoverageTest.VehicleDirectoryTest#unlinkedCarAppearsInVehicleList");
            }
            String path =
                    block
                            ? "business/concrete/reviews/vehicle-block-orders-testng.xml"
                            : "modules/inventory/vehicle-orders-testng.xml";
            var selected = new ArrayList<String>();
            for (var suite : new Parser("src/test/resources/suites/" + path).parseToList())
                for (var test : suite.getTests()) {
                    Assert.assertEquals(
                            Boolean.parseBoolean(test.getParameter("vehicleBlockSystem")), block);
                    for (var type : test.getXmlClasses()) {
                        Assert.assertFalse(type.getIncludedMethods().isEmpty(), type.getName());
                        for (var method : type.getIncludedMethods()) {
                            var javaMethod =
                                    type.getSupportClass()
                                            .getMethod(
                                                    method.getName(),
                                                    type.getName().startsWith("StoreTest.")
                                                            ? new Class<?>[] {boolean.class}
                                                            : new Class<?>[0]);
                            Assert.assertTrue(javaMethod.isAnnotationPresent(Test.class));
                            selected.add(type.getName() + "#" + method.getName());
                        }
                    }
                }
            Assert.assertEquals(selected.size(), expected.size());
            Assert.assertEquals(new HashSet<>(selected), expected);
        }
    }

    @Test
    public void vehicleMastersStayIsolatedAndUseOwnedCleanup() {
        var api = new StoreFixtureApiStub();
        try (var data = new StoreTestData(api.driver())) {
            Assert.assertTrue(StoreFixtureEndpoints.MASTERS.contains("Cars"));
            data.beginScenario();
            var first =
                    data.fixture(
                            "car",
                            "Cars",
                            new LinkedHashMap<>(TestSupport.ConcreteMasterFixtureValues.car()));
            data.beginScenario();
            var second =
                    data.fixture(
                            "car",
                            "Cars",
                            new LinkedHashMap<>(TestSupport.ConcreteMasterFixtureValues.car()));
            Assert.assertNotEquals(first.id(), second.id());
            Assert.assertNotEquals(first.name(), second.name());
        }
        Assert.assertTrue(api.records.isEmpty());
    }

    @Test
    public void requiresExactVehicleDestinationAndRejectsConflictingLinks() {
        Map<String, Object> stored =
                new HashMap<>(
                        Map.of(
                                "selectedDestinationId",
                                "A",
                                "exchangeDestinationType",
                                "Cars",
                                "carId",
                                "A"));
        VehicleOrderChecks.assertVehicle(stored, "A");
        Assert.expectThrows(
                AssertionError.class, () -> VehicleOrderChecks.assertVehicle(stored, "B"));
        stored.put("carId", "B");
        Assert.expectThrows(
                AssertionError.class, () -> VehicleOrderChecks.assertVehicle(stored, "A"));
        stored.put("carId", null);
        VehicleOrderChecks.assertVehicle(stored, "A");
        stored.remove("carId");
        VehicleOrderChecks.assertVehicle(stored, "A");
        stored.remove("selectedDestinationId");
        Assert.expectThrows(
                AssertionError.class, () -> VehicleOrderChecks.assertVehicle(stored, "A"));
        stored.put("selectedDestinationId", "A");
        stored.put("exchangeDestinationType", "Customers");
        Assert.expectThrows(
                AssertionError.class, () -> VehicleOrderChecks.assertVehicle(stored, "A"));
        stored.remove("exchangeDestinationType");
        Assert.expectThrows(
                AssertionError.class, () -> VehicleOrderChecks.assertVehicle(stored, "A"));
    }

    private static Cell cell(String text, int x, int y) {
        return new Cell(text, x, y, 80, 12, "1");
    }

    @Test
    public void reportCannotBorrowCarOrCodeFromAnotherDocument() {
        var cells =
                List.of(
                        cell("جهة الصرف:", 300, 10),
                        cell("car1", 200, 10),
                        cell("كود الحركة:", 300, 25),
                        cell("42", 200, 25),
                        cell("جهة الصرف:", 300, 70),
                        cell("car2", 200, 70),
                        cell("كود الحركة:", 300, 85),
                        cell("43", 200, 85),
                        cell("الصنف", 300, 100),
                        cell("باركود الصنف", 200, 100),
                        cell("الكمية", 100, 100),
                        cell("item", 300, 120),
                        cell("barcode", 200, 120),
                        cell("3", 100, 120));
        VehicleOrderChecks.assertDetail(cells, "item", "barcode", "43", "car2");
        Assert.expectThrows(
                AssertionError.class,
                () -> VehicleOrderChecks.assertDetail(cells, "item", "barcode", "43", "car1"));
        Assert.expectThrows(
                AssertionError.class,
                () -> VehicleOrderChecks.assertDetail(cells, "item", "barcode", "42", "car2"));
        Assert.expectThrows(
                AssertionError.class,
                () -> VehicleOrderChecks.assertDetail(cells, "item", "wrong", "43", "car2"));
    }
}

package Invoice;

import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Allure;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Owner-confirmed quantity conversion and cumulative duplicate-line rejection. */
public final class SalesCreateBalanceTest extends SalesScenarioTest {
    private OwnedBranchOptions policies;
    private int opening;
    private boolean majorUnit;
    private String barcode;

    @DataProvider
    public Object[][] quantities() {
        return new Object[][] {
            {"B-01", "Error", 10, false, "9", true},
            {"B-01", "Error", 10, false, "10", true},
            {"B-02", "Error", 10, false, "11", false},
            {"B-03", "None", 10, false, "11", true},
            {"B-04", "Error", 10, true, "1", true},
            {"B-04", "Error", 9, true, "1", false},
            {"B-04", "Error", 10, true, "2", false}
        };
    }

    @Test(dataProvider = "quantities", groups = "sales-create-sheet")
    public void convertedQuantityRespectsPreparedBalancePolicy(
            String id, String policy, int balance, boolean major, String quantity, boolean accepted)
            throws Exception {
        requirePolicy(policy);
        opening = balance;
        majorUnit = major;
        prepare("Credit");
        var beforeCustomer = data.read(customer);
        if (major) {
            page.slAddBarcode(barcode, item.name());
            Assert.assertEquals(
                    firstLine(page.slDocument()).get("unitId"),
                    data.unit(2).id(),
                    "Barcode must select the major unit rather than silently using the base unit");
        } else add(item, "picker");
        page.slQuantity(item.name(), quantity);
        String price = major ? "1000" : "100";
        String total = number(quantity).multiply(number(price)).toPlainString();
        page.slWaitNet(salesNet(total));
        Allure.label("sheetCase", id);
        if (accepted) {
            var stored = data.read(save(false));
            sameNumber(firstLine(stored).get("quantity"), quantity);
            Assert.assertEquals(firstLine(stored).get("unitId"), data.unit(major ? 2 : 1).id());
            sameNumber(firstLine(stored).get("price"), price);
            TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet(total));
            assertStock(number(quantity).multiply(number(major ? "10" : "1")).toPlainString());
            assertCustomerDelta(beforeCustomer, total);
        } else {
            rejectSave();
            Assert.assertEquals(
                    customerBalance(data.read(customer)), customerBalance(beforeCustomer));
        }
    }

    @Test(groups = "sales-create-sheet")
    public void repeatedItemLinesCannotTogetherExceedAvailableStock() throws Exception {
        requirePolicy("Error");
        opening = 10;
        majorUnit = false;
        prepare("Credit");
        var beforeCustomer = data.read(customer);
        add(item, "picker");
        add(item, "picker");
        if (page.slLineCount(item.name()) != 2)
            throw new SkipException(
                    "M-02 requires two native rows; this picker merged the repeated item");
        page.slSetLine(item.name(), 0, "الكمية", "6");
        page.slSetLine(item.name(), 1, "الكمية", "6");
        var lines = (List<?>) page.slDocument().get("lines");
        Assert.assertEquals(lines.size(), 2);
        for (Object value : lines) {
            var line = (Map<?, ?>) value;
            Assert.assertEquals(line.get("itemId"), item.id());
            sameNumber(line.get("quantity"), "6");
        }
        page.slWaitNet(salesNet("1200"));
        Allure.label("sheetCase", "M-02");
        rejectSave();
        Assert.assertEquals(customerBalance(data.read(customer)), customerBalance(beforeCustomer));
    }

    @Override
    protected SalesTestData.Record preparedScenarioItem() {
        var values = data.itemValues();
        values.put("stores", List.of(stock(1, opening), stock(2, 0)));
        if (majorUnit) {
            barcode = "SHEET" + UUID.randomUUID().toString().replace("-", "");
            values.put(
                    "subUnits",
                    List.of(
                            SalesTestData.fields(
                                    "unitId",
                                    data.unit(2).id(),
                                    "conversionRate",
                                    10,
                                    "barcode",
                                    barcode,
                                    "salesPrice",
                                    1000,
                                    "minSalesPrice",
                                    500,
                                    "maxSalesPrice",
                                    2000)));
        }
        var record = data.fixture("sheet-balance", "Items", values);
        sameNumber(data.balance(record, 1), Integer.toString(opening));
        if (majorUnit) {
            var units = (List<?>) data.read(record).get("subUnits");
            Assert.assertEquals(units.size(), 1);
            var unit = (Map<?, ?>) units.getFirst();
            Assert.assertEquals(unit.get("unitId"), data.unit(2).id());
            sameNumber(unit.get("conversionRate"), "10");
            Assert.assertEquals(unit.get("barcode"), barcode);
        }
        return record;
    }

    @Test(groups = "sales-create-sheet")
    public void mixedBaseAndMajorUnitLinesDeductTheirCombinedBaseQuantity() throws Exception {
        requirePolicy("Error");
        opening = 30;
        majorUnit = true;
        prepare("Credit");
        var beforeCustomer = data.read(customer);
        add(item, "picker");
        page.slAddBarcode(barcode, item.name());
        var draft = (List<?>) page.slDocument().get("lines");
        Assert.assertEquals(draft.size(), 2, "Separate base and major unit rows are required");
        page.slWaitNet(salesNet("1100"));
        var stored = data.read(save(false));
        var lines = (List<?>) stored.get("lines");
        Assert.assertEquals(lines.size(), 2);
        for (int index : List.of(1, 2)) {
            var matches =
                    lines.stream()
                            .map(value -> (Map<?, ?>) value)
                            .filter(line -> data.unit(index).id().equals(line.get("unitId")))
                            .toList();
            Assert.assertEquals(matches.size(), 1);
            sameNumber(matches.getFirst().get("quantity"), "1");
            sameNumber(matches.getFirst().get("price"), index == 1 ? "100" : "1000");
        }
        assertStock("11");
        assertCustomerDelta(beforeCustomer, "1100");
        Allure.label("sheetCase", "M-04");
    }

    private Map<String, Object> stock(int index, int quantity) {
        return SalesTestData.fields(
                "storeId",
                data.store(index).id(),
                "openingBalance",
                quantity,
                "currentBalance",
                quantity,
                "costPrice",
                0,
                "isActive",
                true,
                "minimumLimit",
                0,
                "reorderLimit",
                0,
                "itemPlace",
                "QA");
    }

    private void requirePolicy(String expected) throws Exception {
        if (policies != null)
            throw new IllegalStateException("Prior sales policy restoration is incomplete");
        policies =
                new OwnedBranchOptions(
                        driver,
                        Map.of(
                                "negativeItemBalancePolicy",
                                expected,
                                "isItemTransactionLineDuplicate",
                                true));
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void cleanSalesScenario(ITestResult result) {
        super.cleanSalesScenario(result);
        if (policies != null) {
            try {
                policies.close();
                policies = null;
            } catch (Exception failure) {
                throw new AssertionError("Sales policy restoration failed", failure);
            }
        }
    }
}

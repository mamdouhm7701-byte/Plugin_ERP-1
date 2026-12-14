package Invoice;

import TestSupport.BasicDataFixtures;
import TestSupport.OwnedBranchOptions;
import io.qameta.allure.Allure;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Sheet P/L cases against the actual prepared session; never changes shared policies or users. */
public final class SalesCreatePricePolicyTest extends SalesScenarioTest {
    private BasicDataFixtures users;
    private boolean majorUnit;
    private String majorBarcode;

    record PriceCase(
            String id,
            String policy,
            boolean admin,
            boolean permission,
            String price,
            boolean accepted,
            boolean minimum) {
        @Override
        public String toString() {
            return id + "-" + price + (id.equals("P-01") && permission ? "-permitted" : "");
        }
    }

    @DataProvider
    public Object[][] prices() {
        return new Object[][] {
            {new PriceCase("P-01", "Error", false, false, "49", false, true)},
            {new PriceCase("P-01", "Error", false, true, "49", false, true)},
            {new PriceCase("P-02", "Error", false, false, "50", true, true)},
            {new PriceCase("P-02", "Error", false, false, "51", true, true)},
            {new PriceCase("P-03", "Error", false, false, "499", false, true)},
            {new PriceCase("P-04", "Error", false, false, "500", true, true)},
            {new PriceCase("P-04", "Error", false, false, "501", true, true)},
            {new PriceCase("P-05", "None", false, true, "49", true, true)},
            {new PriceCase("P-06", "None", false, false, "49", false, true)},
            {new PriceCase("P-07", "Error", true, false, "49", false, true)},
            {new PriceCase("P-08", "None", true, false, "49", true, true)},
            {new PriceCase("L-01", "None", false, false, "101", false, false)},
            {new PriceCase("L-02", "None", false, false, "100", true, false)},
            {new PriceCase("L-02", "None", false, false, "99", true, false)},
            {new PriceCase("L-03", "None", false, true, "101", true, false)},
            {new PriceCase("L-04", "None", true, false, "101", true, false)}
        };
    }

    @Test(dataProvider = "prices", groups = "sales-create-sheet")
    public void priceRuleMatchesPreparedPolicyAndPermission(PriceCase recipe) throws Exception {
        if (users == null) users = new BasicDataFixtures(driver);
        String permission =
                recipe.minimum() ? "skipMinimumSalesPrice" : "increasePriceOverSellingPrice";
        try (var policies =
                        new OwnedBranchOptions(
                                driver, Map.of("minSalesPricePolicy", recipe.policy()));
                var session =
                        new SalesCreateUserSession(
                                this,
                                users,
                                recipe.admin(),
                                recipe.permission() ? Set.of(permission) : Set.of())) {
            checkPrice(recipe);
        }
    }

    private void checkPrice(PriceCase recipe) {
        majorUnit = List.of("P-03", "P-04").contains(recipe.id());
        prepare("Credit");
        var beforeCustomer = data.read(customer);
        if (majorUnit) {
            page.slAddBarcode(majorBarcode, item.name());
            Assert.assertEquals(firstLine(page.slDocument()).get("unitId"), data.unit(2).id());
        } else add(item, "picker");
        page.slQuantity(item.name(), "1");
        page.slSetLine(item.name(), "السعر", recipe.price());
        page.slWaitNet(salesNet(recipe.price()));
        var draft = firstLine(page.slDocument());
        Assert.assertEquals(draft.get("itemId"), item.id());
        Assert.assertEquals(draft.get("unitId"), data.unit(majorUnit ? 2 : 1).id());
        sameNumber(draft.get("quantity"), "1");
        sameNumber(draft.get("price"), recipe.price());
        Allure.label("sheetCase", recipe.id());
        Allure.addAttachment("Price expectation", recipe + "; accepted=" + recipe.accepted());
        if (recipe.accepted()) {
            var saved = data.read(save(false));
            Assert.assertEquals(firstLine(saved).get("itemId"), item.id());
            sameNumber(firstLine(saved).get("price"), recipe.price());
            sameNumber(firstLine(saved).get("quantity"), "1");
            Assert.assertEquals(firstLine(saved).get("unitId"), data.unit(majorUnit ? 2 : 1).id());
            TestSupport.DecimalAmountAssertions.amount(saved.get("net"), salesNet(recipe.price()));
            assertStock(majorUnit ? "10" : "1");
            assertCustomerDelta(beforeCustomer, recipe.price());
        } else {
            try {
                rejectSave();
            } catch (AssertionError failure) {
                Allure.addAttachment(
                        "Unexpected persisted price evidence",
                        new org.json.JSONArray(capture().stream().map(data::read).toList())
                                .toString());
                throw failure;
            }
            Assert.assertEquals(
                    customerBalance(data.read(customer)),
                    customerBalance(beforeCustomer),
                    "Rejected sale must not change customer debt");
            Allure.addAttachment("Actual rejection", page.slSaveErrors());
        }
    }

    @Override
    protected SalesTestData.Record preparedScenarioItem() {
        var values = data.itemValues();
        values.put("stores", List.of(stock(1, 100), stock(2, 0)));
        if (majorUnit) {
            majorBarcode = "SHEET" + UUID.randomUUID().toString().replace("-", "");
            values.put(
                    "subUnits",
                    List.of(
                            SalesTestData.fields(
                                    "unitId",
                                    data.unit(2).id(),
                                    "conversionRate",
                                    10,
                                    "barcode",
                                    majorBarcode,
                                    "salesPrice",
                                    1000,
                                    "minSalesPrice",
                                    500,
                                    "maxSalesPrice",
                                    2000)));
        }
        var record = data.fixture("sheet-price", "Items", values);
        var stored = data.read(record);
        sameNumber(stored.get("minSalesPrice"), "50");
        sameNumber(stored.get("salesPrice"), "100");
        for (Object value : (List<?>) stored.get("stores"))
            sameNumber(((Map<?, ?>) value).get("costPrice"), "0");
        if (majorUnit) {
            var units = (List<?>) stored.get("subUnits");
            Assert.assertEquals(units.size(), 1);
            var unit = (Map<?, ?>) units.getFirst();
            Assert.assertEquals(unit.get("unitId"), data.unit(2).id());
            sameNumber(unit.get("conversionRate"), "10");
            sameNumber(unit.get("minSalesPrice"), "500");
            Assert.assertEquals(unit.get("barcode"), majorBarcode);
        }
        return record;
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

    @AfterClass(alwaysRun = true)
    @Override
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        if (users != null) users.close();
    }
}

package Invoice;

import FinancialMovementsTest.FinancialWorkflow;
import TestSupport.BasicDataFixtures;
import TestSupport.OwnedBranchOptions;
import TestSupport.WorkflowCleanupOrder;
import io.qameta.allure.Allure;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.*;

/** R-03: owner-confirmed strict exceedance, admin flag, operator permission and payment retry. */
public final class SalesCreateCreditLimitTest extends SalesScenarioTest {
    private BasicDataFixtures users;
    private final List<FinancialWorkflow> receipts = new ArrayList<>();

    @DataProvider
    public Object[][] boundaries() {
        return new Object[][] {
            {true, false, false, "1", true},
            {true, false, false, "1.01", false},
            {true, false, true, "1.01", true},
            {false, false, true, "1.01", false},
            {false, true, false, "1.01", true}
        };
    }

    @Test(dataProvider = "boundaries", groups = "sales-create-sheet")
    public void creditBoundaryUsesAdminBranchFlagOrOperatorPermission(
            boolean admin,
            boolean permission,
            boolean branchBypass,
            String quantity,
            boolean accepted)
            throws Exception {
        if (users == null) users = new BasicDataFixtures(driver);
        try (var policy =
                        new OwnedBranchOptions(
                                driver, Map.of("allowBypassCreditLimit", branchBypass));
                var session =
                        new SalesCreateUserSession(
                                this,
                                users,
                                admin,
                                permission
                                        ? Set.of("allowBypassCreditLimitInReservations")
                                        : Set.of())) {
            prepare("Credit");
            setLimit(salesNet("100"));
            prepare("Credit");
            var before = data.read(customer);
            add(item, "picker");
            page.slQuantity(item.name(), quantity);
            String base = number(quantity).multiply(number("100")).toPlainString();
            page.slWaitNet(salesNet(base));
            Allure.label("sheetCase", "R-03");
            if (accepted) {
                var stored = data.read(save(false));
                sameNumber(firstLine(stored).get("quantity"), quantity);
                TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet(base));
                assertStock(quantity);
                assertCustomerDelta(before, base);
            } else {
                rejectSave();
                Assert.assertEquals(customerBalance(data.read(customer)), customerBalance(before));
                Allure.addAttachment(
                        "Credit rejection", page.slSaveErrors());
            }
        }
    }

    @Test(groups = "sales-create-sheet")
    public void collectionRestoresCreditHeadroomForThePreviouslyRejectedSale() throws Exception {
        try (var policy = new OwnedBranchOptions(driver, Map.of("allowBypassCreditLimit", false))) {
            prepare("Credit");
            setLimit(salesNet("200"));
            prepare("Credit");
            var zeroDebt = data.read(customer);
            add(item, "picker");
            page.slWaitNet(salesNet("100"));
            var source = save(false);
            assertCustomerDelta(zeroDebt, "100");
            marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
            prepare("Credit");
            add(item, "picker");
            page.slQuantity(item.name(), "2");
            page.slWaitNet(salesNet("200"));
            rejectSave();
            assertCustomerDelta(zeroDebt, "100");
            var receipt =
                    new FinancialWorkflow(
                            driver,
                            false,
                            customer.id(),
                            customer.name(),
                            agent.name(),
                            source.id(),
                            data.read(source).get("code"));
            receipts.add(receipt);
            receipt.pay(salesNet("100"));
            assertCustomerDelta(zeroDebt, "0");
            marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
            prepare("Credit");
            add(item, "picker");
            page.slQuantity(item.name(), "2");
            page.slWaitNet(salesNet("200"));
            var retry = data.read(save(false));
            sameNumber(firstLine(retry).get("quantity"), "2");
            assertStock("2");
            assertCustomerDelta(zeroDebt, "200");
        }
    }

    private void setLimit(String limit) {
        var record = data.customer();
        var values = new LinkedHashMap<>(data.read(record));
        Assert.assertTrue(data.owns(record, values));
        values.put("creditLimit", number(limit));
        data.call("update", "Customers", values);
        sameNumber(data.read(record).get("creditLimit"), limit);
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void cleanSalesScenario(ITestResult result) {
        for (var flow : receipts) flow.capture();
        super.cleanSalesScenario(result);
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void retrySalesCleanup() {
        WorkflowCleanupOrder.closeChildrenBeforeParents(receipts, () -> super.retrySalesCleanup());
        if (users != null) users.close();
    }
}

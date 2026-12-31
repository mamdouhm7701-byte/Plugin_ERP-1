package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.ClosedPeriod;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ReceiptClosedPeriodTest extends FinancialScenarioTest {
    private final ClosedPeriod period =
            new ClosedPeriod(
                    "viewCollectionTransactions",
                    "addCollectionTransactions",
                    "enableSaveCollectionWithoutAllocation",
                    "viewCustomers",
                    "viewAgents",
                    "viewSafes",
                    "viewPaymentMethods");

    protected FinancialMovementKind kind() {
        return FinancialMovementKind.RECEIPT;
    }

    protected FinancialMovementPage movementPage() {
        return new CustomerReceiptPage(driver);
    }

    @Test(
            description = "ERP-8653-03 | Azure 8653",
            dataProvider = "closedPeriod",
            dataProviderClass = ClosedPeriod.class)
    public void saveRespectsClosedPeriod(ClosedPeriod.Case scenario) throws Exception {
        period.run(
                driver,
                scenario,
                () -> {},
                actor -> {
                    var original = page;
                    page = new CustomerReceiptPage(actor);
                    try {
                        prepare(false);
                        fill("100", false, false);
                        period.draft(actor);
                        if (scenario.allowed) {
                            period.saved(data.read(persist(false, "100")), marker);
                            Assert.assertEquals(page.capturedSaves().size(), 1);
                        } else {
                            period.rejected(
                                    actor, page::saveMovement, ClosedPeriod.Capture.RECEIPT);
                        }
                    } finally {
                        try {
                            if (marker.equals(page.captureMarker())) {
                                page.awaitSavesSettled();
                                var records = capture();
                                if (!scenario.allowed)
                                    Assert.assertTrue(records.isEmpty(), "Unexpected document");
                            }
                        } finally {
                            page = original;
                        }
                    }
                });
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retryFinancialCleanup() {
        super.retryFinancialCleanup();
        period.close();
    }
}

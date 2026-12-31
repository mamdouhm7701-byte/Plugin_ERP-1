package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.*;
import TestSupport.ClosedPeriod;
import org.testng.Assert;
import org.testng.annotations.*;

public final class SalesClosedPeriodTest extends SalesScenarioTest {
    private final ClosedPeriod period =
            new ClosedPeriod(
                    "viewTransactions",
                    "viewSalesTransactions",
                    "addSalesTransactions",
                    "editPriceInSalesTransactions",
                    "allowCreditSales",
                    "saveInvoiceWithRemainder",
                    "viewItems",
                    "viewStores",
                    "viewCustomers",
                    "viewAgents",
                    "viewUnits",
                    "viewPriceLists",
                    "viewPaymentMethods");

    @Test(
            description = "ERP-8653-01 | Azure 8653",
            dataProvider = "closedPeriod",
            dataProviderClass = ClosedPeriod.class)
    public void saveRespectsClosedPeriod(ClosedPeriod.Case scenario) throws Exception {
        period.run(
                driver,
                scenario,
                () -> {
                    data.store(1);
                    data.store(2);
                },
                actor -> {
                    var original = page;
                    page = new SalesModulePage(actor);
                    try {
                        prepare("Credit");
                        fill("picker");
                        period.draft(actor);
                        if (scenario.allowed) {
                            period.saved(data.read(save(false)), marker);
                            Assert.assertEquals(page.slSaves().size(), 1);
                        } else {
                            period.rejected(
                                    actor, () -> page.slSave(false), ClosedPeriod.Capture.SALES);
                        }
                    } finally {
                        try {
                            if (marker.equals(page.slCaptureMarker())) {
                                page.slSettled();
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
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        period.close();
    }
}

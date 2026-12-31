package Purches;

import Plugin_ERP.System_Modules.Login.purches.*;
import TestSupport.ClosedPeriod;
import org.testng.Assert;
import org.testng.annotations.*;

public final class PurchaseClosedPeriodTest extends PurchaseScenarioTest {
    private final ClosedPeriod period =
            new ClosedPeriod(
                    "viewPurchTransactions",
                    "addPurchTransactions",
                    "viewItems",
                    "viewStores",
                    "viewSuppliers",
                    "viewAgents",
                    "viewUnits",
                    "viewPaymentMethods");

    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    @Test(
            description = "ERP-8653-02 | Azure 8653",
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
                    page = new PurchaseModulePage(actor);
                    try {
                        prepare("Credit");
                        fill("picker");
                        period.draft(actor);
                        if (scenario.allowed) {
                            period.saved(data.read(save(false)), marker);
                            Assert.assertEquals(page.puSaves().size(), 1);
                        } else {
                            period.rejected(
                                    actor, () -> page.puSave(false), ClosedPeriod.Capture.PURCHASE);
                        }
                    } finally {
                        try {
                            if (marker.equals(page.puCaptureMarker())) {
                                page.puSettled();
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
    public void cleanPurchasePage() {
        super.cleanPurchasePage();
        period.close();
    }
}

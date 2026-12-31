package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.*;
import TestSupport.ClosedPeriod;
import org.testng.Assert;
import org.testng.annotations.*;

public final class AdditionClosedPeriodTest extends StoreMovementScreenTest {
    private final ClosedPeriod period =
            new ClosedPeriod(
                    "viewAdditionOrders",
                    "addAdditionOrders",
                    "viewItems",
                    "viewStores",
                    "viewSuppliers",
                    "viewUnits");

    protected StoreMovementKind kind() {
        return StoreMovementKind.ADDITION;
    }

    protected StoreModulePage movementPage() {
        return new AdditionOrderPage(driver);
    }

    @Test(
            description = "ERP-8653-05 | Azure 8653",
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
                    page = new AdditionOrderPage(actor);
                    try {
                        prepare(null, "Suppliers");
                        fill("picker");
                        period.draft(actor);
                        if (scenario.allowed) {
                            period.saved(data.read(save(false)), marker);
                            Assert.assertEquals(page.smSaves().size(), 1);
                        } else {
                            period.rejected(
                                    actor, () -> page.smSave(false), ClosedPeriod.Capture.ADDITION);
                        }
                    } finally {
                        try {
                            if (marker.equals(page.smCaptureMarker())) {
                                page.smSettled();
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
    public void retryStoreCleanup() {
        super.retryStoreCleanup();
        period.close();
    }
}

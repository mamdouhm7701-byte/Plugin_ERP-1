package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import TestSupport.*;
import org.openqa.selenium.By;
import org.testng.annotations.*;

public final class StocktakingClosedPeriodTest extends BasicDataScenarioTest {
    private final ClosedPeriod period =
            new ClosedPeriod(
                    "viewStocktaking",
                    "addStocktaking",
                    // The form hides its save button without the close permission.
                    "closeStocktaking",
                    "viewStores",
                    "viewItems",
                    "viewUnits");

    @Test(
            description = "ERP-8653-06 | Azure 8653",
            dataProvider = "closedPeriod",
            dataProviderClass = ClosedPeriod.class)
    public void saveRespectsClosedPeriod(ClosedPeriod.Case scenario) throws Exception {
        // A store can only have one open draft, including when previous data is retained.
        try (var refs = new StoreTestData(driver)) {
            refs.beginScenario();
            period.run(
                    driver,
                    scenario,
                    () -> refs.store(1),
                    actor -> {
                        var item = refs.inventoryItem(1);
                        var marker = basicData().reserveName("Stocktakings", "closed-period");
                        var page = new ScreenPage(actor);
                        page.open("inventory/new", "انشاء محضر جديد");
                        page.choose("المخزن", refs.store(1).name());
                        page.notes(marker);
                        page.addItem(item.name());
                        page.tableLine(item.name(), "الرصيد الفعلي", "2");
                        period.basicSave(
                                actor,
                                basicData(),
                                "Stocktakings",
                                marker,
                                () -> {
                                    page.click("حفظ");
                                    // Saving asks first. Do not wait for popups to close: the
                                    // server rejection is a popup too.
                                    page.visibleElement(By.cssSelector(".swal2-cancel"));
                                    page.click(By.cssSelector(".swal2-confirm"));
                                });
                    });
            basicData().close();
        }
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void cleanBasicDataFixtures() {
        super.cleanBasicDataFixtures();
        period.close();
    }
}

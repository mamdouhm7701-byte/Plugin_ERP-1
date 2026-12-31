package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import TestSupport.BasicDataScenarioTest;
import TestSupport.ConcreteMasterFixtureValues;
import io.qameta.allure.Story;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class VehicleDirectoryTest extends BasicDataScenarioTest {
    @Test(description = "ERP-1985")
    @Story("إتاحة السيارات وحفظ سيارة دون تحديد حساب")
    public void unlinkedCarAppearsInVehicleList() {
        check("Cars", "cars/", "السيارات", ConcreteMasterFixtureValues.car(), "plateNumber");
    }

    @Test(description = "ERP-1990")
    @Story("إتاحة السائقين والبحث عن سائق الفرع")
    public void ownedDriverAppearsInDriverList() {
        check(
                "Drivers",
                "drivers/",
                "السائقين",
                ConcreteMasterFixtureValues.driver(),
                "identityNumber");
    }

    private void check(
            String endpoint, String route, String title, Map<String, Object> values, String field) {
        var record = basicData().fixture("vehicle-directory", endpoint, values);
        var stored = basicData().read(record);
        Assert.assertEquals(stored.get("id"), record.id());
        Assert.assertEquals(String.valueOf(stored.get(field)), values.get(field));
        var screen = new ScreenPage(driver);
        screen.open(route, title);
        screen.search(record.name());
        var row = screen.visibleElement(screen.row(record.name()));
        if (endpoint.equals("Cars"))
            Assert.assertTrue(
                    row.getText().contains(values.get(field).toString()), "Missing owned plate");
    }
}

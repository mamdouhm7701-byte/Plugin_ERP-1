package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.*;
import Plugin_ERP.Util.DisplayedTableRow;
import TestSupport.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteMasterReviewTest extends BasicDataScenarioTest {
    private ScreenPage screen;

    @BeforeMethod(alwaysRun = true)
    public void requireConcrete() {
        ConcreteReviewScope.require(driver);
        screen = new ScreenPage(driver);
    }

    @AfterMethod(alwaysRun = true)
    public void verifyBrowseReferences() {
        basicData().readOnlyMasters().verify();
    }

    @Test(description = "ERP-1773")
    public void sharedProjectSearchRetainsBothIdentities() {
        var first = basicData().readOnlyMasters().fixture("project", "Projects", Map::of);
        var second = basicData().readOnlyMasters().fixture("project-new", "Projects", Map::of);
        int n = 0;
        while (n < Math.min(first.name().length(), second.name().length())
                && first.name().charAt(n) == second.name().charAt(n)) n++;
        Assert.assertTrue(n > 0, "Owned project names must share a search term");
        String query = first.name().substring(0, n);
        screen.open("projects", "المشاريع");
        screen.search(query);
        verifyRow(first, "اسم المشروع");
        verifyRow(second, "اسم المشروع");
        edit(second);
        screen.open("projects", "المشاريع");
        screen.search(query);
        verifyRow(first, "اسم المشروع");
        verifyRow(second, "اسم المشروع");
    }

    @Test(description = "ERP-1776")
    public void temperatureCodeSurvivesLeavingAndReopeningList() {
        var first = basicData().readOnlyMasters().fixture("limit-one", "MaxTemperatures", Map::of);
        var second = basicData().readOnlyMasters().fixture("limit-two", "MaxTemperatures", Map::of);
        screen.open("maxTemperature", "اقصي درجة حرارة");
        verifyRow(first, "الاسم");
        verifyRow(second, "الاسم");
        screen.open("castingTypes", "نوع الصبة");
        screen.open("maxTemperature", "اقصي درجة حرارة");
        verifyRow(second, "الاسم");
        edit(second);
    }

    @Test(description = "ERP-1781")
    public void mixerAndPumpDoNotShareReopenedNature() {
        var mixer = new HashMap<>(ConcreteMasterFixtureValues.driver());
        mixer.put("type", "MixerDriver");
        var first = basicData().readOnlyMasters().fixture("mixer", "Drivers", () -> mixer);
        var second =
                basicData()
                        .readOnlyMasters()
                        .fixture("pump", "Drivers", ConcreteMasterFixtureValues::driver);
        verifyDriver(first, "MixerDriver", "خلاطة");
        verifyDriver(second, "PumpDriver", "مضخة");
    }

    private void verifyDriver(BasicDataFixtures.Record record, String type, String nature) {
        screen.open("drivers/", "السائقين");
        screen.search(record.name());
        var row = verifyRow(record, "اسم السائق");
        Assert.assertTrue(row.get("طبيعة السائق").contains(nature));
        var form = new ConcreteMasterFormPage(driver, screen);
        form.driverRowAction(record.name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d -> form.driverNatureSelected(type));
        Assert.assertEquals(
                form.driverIdentityValue(),
                basicData().read(record).get("identityNumber").toString());
    }

    private Map<String, String> verifyRow(BasicDataFixtures.Record record, String column) {
        var row = DisplayedTableRow.findByText(driver, column, record.name());
        Assert.assertEquals(row.get(column), record.name());
        Assert.assertEquals(row.get("الكود"), basicData().read(record).get("code").toString());
        return row;
    }

    private void edit(BasicDataFixtures.Record record) {
        screen.rowAction(record.name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(
                        d ->
                                record.name()
                                        .equals(
                                                screen.value(
                                                        By.cssSelector(
                                                                "input[name='arabicName']"))));
    }
}

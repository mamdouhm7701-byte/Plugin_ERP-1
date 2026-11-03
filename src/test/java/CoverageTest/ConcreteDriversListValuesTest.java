/* شرح الملف: يراجع كود واسم سجلين في شاشة السائقين، وباقي الأعمدة الظاهرة، والبحث المحدد وغير المطابق ومسح البحث بحالات مستقلة وتنظيف بيانات الحالة. */
package CoverageTest;

import TestSupport.BasicDataFixtures;
import TestSupport.ConcreteMasterFixtureValues;

import org.testng.Assert;

import java.util.Map;

public final class ConcreteDriversListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "Drivers";
    }

    protected String route() {
        return "drivers/";
    }

    protected String title() {
        return "السائقين";
    }

    protected String nameHeading() {
        return "اسم السائق";
    }

    protected Map<String, Object> fixtureValues() {
        return ConcreteMasterFixtureValues.driver();
    }

    protected void verifyAdditionalColumns(
            BasicDataFixtures.Record record, Map<String, String> row) {
        Assert.assertEquals(row.get("طبيعة السائق"), "سائق المضخة", "طبيعة السائق في الاستعراض");
    }
}

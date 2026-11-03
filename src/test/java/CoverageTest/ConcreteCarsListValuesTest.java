/* شرح الملف: يراجع كود واسم سجلين في شاشة السيارات، وباقي الأعمدة الظاهرة، والبحث المحدد وغير المطابق ومسح البحث بحالات مستقلة وتنظيف بيانات الحالة. */
package CoverageTest;

import TestSupport.BasicDataFixtures;
import TestSupport.ConcreteMasterFixtureValues;

import org.testng.Assert;

import java.util.Map;

public final class ConcreteCarsListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "Cars";
    }

    protected String route() {
        return "cars/";
    }

    protected String title() {
        return "السيارات";
    }

    protected String nameHeading() {
        return "الاسم";
    }

    protected Map<String, Object> fixtureValues() {
        return ConcreteMasterFixtureValues.car();
    }

    protected void verifyAdditionalColumns(
            BasicDataFixtures.Record record, Map<String, String> row) {
        Assert.assertEquals(
                row.get("رقم السيارة"),
                record.values().get("plateNumber").toString(),
                "رقم السيارة في الاستعراض");
    }
}

/* شرح الملف: يطابق اسم وكود ونسبة تعريف الضريبة، والبحث والترتيب دون استخدام سجلات المستخدم. */
package CoverageTest;

import TestSupport.BasicDataFixtures;
import java.util.Map;

public final class TaxTypesListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "TaxTypes";
    }

    protected String route() {
        return "taxs";
    }

    protected String title() {
        return "الضرائب";
    }

    protected String nameHeading() {
        return "اسم الضريبة";
    }

    protected Map<String, Object> fixtureValues() {
        return Map.of("taxPercentage", 15);
    }

    protected void verifyAdditionalColumns(
            BasicDataFixtures.Record record, Map<String, String> row) {
        TestSupport.DecimalAmountAssertions.amount(row.get("القيمة"), "15");
    }
}

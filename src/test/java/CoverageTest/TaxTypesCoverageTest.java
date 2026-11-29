/* شرح الملف: يراجع دورة تعريف ضريبة بنسبة 15 مع التحقق من النسبة المحفوظة وملكية سجلات التجربة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import java.util.Map;

public final class TaxTypesCoverageTest extends MasterCoverageScenario {
    @org.testng.annotations.Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }

    protected String endpoint() {
        return "TaxTypes";
    }

    protected String route() {
        return "taxs";
    }

    protected String title() {
        return "الضرائب";
    }

    protected Map<String, Object> seedValues() {
        return Map.of("taxPercentage", 15);
    }

    protected void fillAdditionalFields(ScreenPage page) {
        page.field("value", "15");
    }

    protected void verifyAdditionalStoredFields(Map<String, Object> stored) {
        TestSupport.DecimalAmountAssertions.amount(
                java.util.Objects.toString(stored.get("taxPercentage"), ""), "15");
    }
}

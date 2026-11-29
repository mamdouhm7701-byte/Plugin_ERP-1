/* شرح الملف: يراجع دورة سجل نوع السيارة ببيانات مستقلة مملوكة للتجربة وتنظيفها عبر المكونات الحالية. */
package CoverageTest;

public final class CarTypesCoverageTest extends MasterCoverageScenario {
    @org.testng.annotations.Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }

    protected String endpoint() {
        return "CarTypes";
    }

    protected String route() {
        return "cars-types";
    }

    protected String title() {
        return "انواع السيارات";
    }
}

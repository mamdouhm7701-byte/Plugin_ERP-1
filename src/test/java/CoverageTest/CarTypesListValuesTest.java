/* شرح الملف: يراجع اسم وكود نوع السيارة والبحث ومسحه وترتيب القائمة بسجلين مملوكين للتجربة. */
package CoverageTest;

public final class CarTypesListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "CarTypes";
    }

    protected String route() {
        return "cars-types";
    }

    protected String title() {
        return "انواع السيارات";
    }

    protected String nameHeading() {
        return "السيارة";
    }
}

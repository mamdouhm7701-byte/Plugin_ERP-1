/* شرح الملف: يراجع كود ولون سجلين في استعراض ألوان السيارات، والبحث عن لون واحد، والبحث دون نتائج، ومسح البحث لإعادة اللونين؛ كل حالة مستقلة ببيانات تُنظف بعدها. */
package CoverageTest;

public final class CarColorsListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "CarColors";
    }

    protected String route() {
        return "car-colors";
    }

    protected String title() {
        return "الوان السيارات";
    }

    protected String nameHeading() {
        return "اللون";
    }
}

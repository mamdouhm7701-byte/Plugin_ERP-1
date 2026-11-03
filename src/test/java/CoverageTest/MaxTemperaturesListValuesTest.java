/* شرح الملف: يراجع كود واسم سجلين في شاشة اقصي درجة حرارة، وباقي الأعمدة الظاهرة، والبحث المحدد وغير المطابق ومسح البحث بحالات مستقلة وتنظيف بيانات الحالة. */
package CoverageTest;

public final class MaxTemperaturesListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "MaxTemperatures";
    }

    protected String route() {
        return "maxTemperature";
    }

    protected String title() {
        return "اقصي درجة حرارة";
    }

    protected String nameHeading() {
        return "الاسم";
    }
}

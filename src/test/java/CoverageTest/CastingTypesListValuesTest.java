/* شرح الملف: يراجع كود واسم سجلين في شاشة نوع الصبة، والبحث الصحيح وغير المطابق ومسح البحث بحالات منفصلة وبيانات تُنظف بعد الاختبار. */
package CoverageTest;

public final class CastingTypesListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "CastingTypes";
    }

    protected String route() {
        return "castingTypes";
    }

    protected String title() {
        return "نوع الصبة";
    }
}

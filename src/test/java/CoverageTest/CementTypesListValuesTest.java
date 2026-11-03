/* شرح الملف: يراجع كود واسم سجلين في شاشة نوع الأسمنت، والبحث الصحيح وغير المطابق ومسح البحث بحالات منفصلة وبيانات تُنظف بعد الاختبار. */
package CoverageTest;

public final class CementTypesListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "CementTypes";
    }

    protected String route() {
        return "cementTypes";
    }

    protected String title() {
        return "نوع الأسمنت";
    }
}

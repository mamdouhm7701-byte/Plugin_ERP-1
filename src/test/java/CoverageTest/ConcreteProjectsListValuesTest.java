/* شرح الملف: يراجع كود واسم سجلين في شاشة المشاريع، وباقي الأعمدة الظاهرة، والبحث المحدد وغير المطابق ومسح البحث بحالات مستقلة وتنظيف بيانات الحالة. */
package CoverageTest;

public final class ConcreteProjectsListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "Projects";
    }

    protected String route() {
        return "projects";
    }

    protected String title() {
        return "المشاريع";
    }

    protected String nameHeading() {
        return "اسم المشروع";
    }
}

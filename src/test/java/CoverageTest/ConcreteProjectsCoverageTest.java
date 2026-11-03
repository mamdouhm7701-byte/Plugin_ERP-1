/* شرح الملف: يراجع شاشة المشاريع بحالات مستقلة للإضافة والملاحظات والتعديل والاسم المطلوب والإغلاق دون حفظ وإلغاء التعديل وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. السجلات خاصة بالتجربة ولا ترتبط بحركات. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import org.testng.annotations.Test;

public final class ConcreteProjectsCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "Projects";
    }

    protected String route() {
        return "projects";
    }

    protected String title() {
        return "المشاريع";
    }

    @Override
    protected void performRowAction(ScreenPage page, String text, String action) {
        page.search(text);
        page.rowAction(text, action);
    }

    @Override
    protected void abandonForm(ScreenPage page) {
        page.open(route(), title());
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}

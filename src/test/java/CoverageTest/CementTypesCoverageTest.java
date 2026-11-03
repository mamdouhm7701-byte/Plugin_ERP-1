/* شرح الملف: يراجع أنواع الأسمنت المستخدمة في شغل الخرسانة بحالات مستقلة للإضافة، وإعادة فتح الملاحظات، والتعديل، والاسم المطلوب، والإغلاق دون حفظ، وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. كل حالة تُجهز سجلاتها وتُنظفها بطريقة المشروع. */
package CoverageTest;

import org.testng.annotations.Test;

public final class CementTypesCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "CementTypes";
    }

    protected String route() {
        return "cementTypes";
    }

    protected String title() {
        return "نوع الأسمنت";
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}

/* شرح الملف: يراجع أنواع الصبات المستخدمة في شغل الخرسانة بحالات مستقلة للإضافة، وإعادة فتح الملاحظات، والتعديل، والاسم المطلوب، والإغلاق دون حفظ، وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. كل حالة تُجهز سجلاتها وتُنظفها بطريقة المشروع. */
package CoverageTest;

import org.testng.annotations.Test;

public final class CastingTypesCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "CastingTypes";
    }

    protected String route() {
        return "castingTypes";
    }

    protected String title() {
        return "نوع الصبة";
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}

/* شرح الملف: يراجع ألوان السيارات المستخدمة في المعرض بحالات مستقلة للإضافة، وإعادة فتح الملاحظات، والتعديل، والاسم المطلوب، والإغلاق دون حفظ، وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. كل حالة تُجهز سجلاتها وتُنظفها بطريقة المشروع. */
package CoverageTest;

import org.testng.annotations.Test;

public final class CarColorsCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "CarColors";
    }

    protected String route() {
        return "car-colors";
    }

    protected String title() {
        return "الوان السيارات";
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}

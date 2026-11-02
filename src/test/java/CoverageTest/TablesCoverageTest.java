/* شرح الملف: يراجع إضافة طاولة برقم وعدد كراسي معلومين، وتعديل عدد الكراسي والملاحظات والحقول المطلوبة. الإغلاق دون حفظ وإلغاء الحذف وتأكيده حالات مستقلة؛ الحذف يتحقق من بقاء طاولة المقارنة. */
package CoverageTest;

public final class TablesCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "Tables";
    }

    protected String route() {
        return "tables";
    }

    protected String title() {
        return "الطاولات";
    }
}

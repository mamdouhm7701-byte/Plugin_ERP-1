/* شرح الملف: يراجع إنشاء مجموعة حسابات وتعديل اسمها وملاحظاتها، ومنع الحفظ دون الاسم، والإغلاق دون حفظ، وإلغاء الحذف ثم حذف المجموعة المملوكة للتجربة. مطابقة كود واسم الاستعراض لها حالة منفصلة في AccountGroupListValuesTest.
 */
package CoverageTest;

public final class AccountGroupsCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "AccountGroups";
    }

    protected String route() {
        return "accountGroups";
    }

    protected String title() {
        return "مجموعات الحسابات";
    }
}

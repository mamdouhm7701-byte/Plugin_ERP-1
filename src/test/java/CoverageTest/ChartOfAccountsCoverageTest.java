/* شرح الملف: ينشئ حسابًا فرعيًا تحت حساب رئيسي خاص بالتجربة، ويراجع الاسم والملاحظات والتعديل والحقول المطلوبة، ثم إلغاء الإنشاء وإلغاء الحذف والحذف في حالات مستقلة مع حماية سجل المقارنة. */
package CoverageTest;

public final class ChartOfAccountsCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "Accounts";
    }

    protected String route() {
        return "chart-of-account";
    }

    protected String title() {
        return "دليل الحسابات";
    }
}

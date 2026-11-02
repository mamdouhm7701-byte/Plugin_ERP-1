/* شرح الملف: ينشئ مركز تكلفة فرعيًا تحت مركز رئيسي خاص بالتجربة، ويراجع حفظ الاسم والملاحظات وتعديل الاسم، ورفض الحقول المطلوبة والإغلاق دون حفظ، وإلغاء الحذف وتأكيده كل منهما في حالة مستقلة. */
package CoverageTest;

public final class CostCentersCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "CostCenters";
    }

    protected String route() {
        return "cost-center";
    }

    protected String title() {
        return "مراكز التكلفة";
    }
}

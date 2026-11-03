/* شرح الملف: يراجع شاشة اقصي درجة حرارة بحالات مستقلة للإضافة والملاحظات والتعديل والاسم المطلوب والإغلاق دون حفظ وإلغاء التعديل وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. السجلات خاصة بالتجربة ولا ترتبط بحركات. */
package CoverageTest;

import org.testng.annotations.Test;

public final class MaxTemperaturesCoverageTest extends MasterCoverageScenario {
    protected String endpoint() {
        return "MaxTemperatures";
    }

    protected String route() {
        return "maxTemperature";
    }

    protected String title() {
        return "اقصي درجة حرارة";
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}

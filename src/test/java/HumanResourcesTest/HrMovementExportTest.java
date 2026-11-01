/* شرح الملف: يراجع إكسيل السلف والاستحقاقات والاستقطاعات والإجازات، بحركة خاصة بكل حالة. يطابق الموظف والقيمة المعروفة ثم يقارن كل أعمدة ملف الإكسيل بصف الاستعراض الصحيح. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;
import org.testng.annotations.*;

public final class HrMovementExportTest extends HrCaseTest {
    @DataProvider
    public Object[][] movements() {
        return new Object[][] {
            {"ADVANCE", "600"}, {"earning", "100"}, {"deduction", "50"}, {"VACATION", "2"}
        };
    }

    @Test(dataProvider = "movements")
    public void movementExcelMatchesEveryDisplayedColumn(String type, String amount)
            throws Exception {
        var scenario = HrMovementScenario.prepare(data, type, amount);
        var row =
                new HrMovementRecords(driver, scenario.kind())
                        .displayed(scenario.saved().get("code"));
        var labels = new HrTablePage(driver);
        boolean vacation = scenario.kind() == HrMovementRecords.Kind.VACATION;
        TestSupport.DisplayedRowAssertions.text(
                row,
                scenario.employee().name(),
                labels.label(vacation ? "employee" : "employeeName"));
        if (vacation) {
            TestSupport.DisplayedRowAssertions.text(
                    row, "2026-11-01", labels.label("startVacationForm"));
            TestSupport.DisplayedRowAssertions.text(
                    row, "2026-11-02", labels.label("endVacationAt"));
        } else
            TestSupport.DisplayedRowAssertions.amount(
                    row,
                    amount,
                    labels.label(
                            scenario.kind() == HrMovementRecords.Kind.ADVANCE
                                    ? "advancePaymentValue"
                                    : "value"));
        var expected = new LinkedHashMap<>(row);
        for (String action : List.of("actions", "الإجراءات", "العمليات", ""))
            expected.remove(action);
        String codeTitle =
                labels.label(
                        scenario.kind() == HrMovementRecords.Kind.ADVANCE
                                ? "transactionNumber"
                                : "code");
        io.qameta.allure.Allure.step(
                "تنزيل إكسيل الحركة رقم "
                        + scenario.saved().get("code")
                        + " ومراجعة كل أعمدته مقابل الاستعراض؛ الموظف "
                        + scenario.employee().name()
                        + " والقيمة "
                        + amount);
        HrExportAssertions.workbookRow(
                new HrTableExportPage(driver).download("excel"),
                codeTitle,
                Objects.toString(scenario.saved().get("code")),
                expected);
    }
}

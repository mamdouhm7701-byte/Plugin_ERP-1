/* شرح الملف: يضغط طباعة حركة الموظف من صفها الحقيقي ويقرأ المستند الناتج، ويتحقق من الموظف ورقم الحركة وقيمتها. السلفة والاستحقاق والاستقطاع والإجازة حالات منفصلة، وتغلق نافذة الطباعة بعد المراجعة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMovementPrintingTest extends HrCaseTest {
    @DataProvider
    public Object[][] documents() {
        return new Object[][] {
            {"ADVANCE", "600"}, {"earning", "100"}, {"deduction", "50"}, {"VACATION", "2"}
        };
    }

    @Test(dataProvider = "documents")
    public void printedMovementContainsSavedEmployeeAndValues(String type, String value)
            throws Exception {
        var scenario = HrMovementScenario.prepare(data, type, value);
        var employee = scenario.employee();
        var kind = scenario.kind();
        var saved = scenario.saved();
        Allure.step(
                "طباعة الحركة رقم "
                        + saved.get("code")
                        + " للموظف "
                        + employee.name()
                        + "؛ القيمة المتوقعة "
                        + value);
        try (var report = new HrMovementRecords(driver, kind).print(employee.id(), saved)) {
            var cells = report.cells();
            Assert.assertTrue(
                    cells.stream()
                            .anyMatch(c -> compact(c.text()).contains(compact(employee.name()))),
                    "المستند المطبوع لا يعرض موظف الحركة");
            String key = kind == HrMovementRecords.Kind.VACATION ? "vacationRequestId" : "id";
            Assert.assertEquals(
                    Objects.toString(report.requestedFilters().get(key)),
                    Objects.toString(saved.get("id")),
                    "طبع سجلًا مختلفًا عن الحركة المختارة");
            Assert.assertTrue(
                    cells.stream().anyMatch(c -> numberEquals(c.text(), value)),
                    "المستند لا يعرض قيمة الحركة المتوقعة " + value);
        }
    }

    private String compact(String text) {
        return text.replaceAll("\\s+", "");
    }

    private boolean numberEquals(String actual, String expected) {
        try {
            return new java.math.BigDecimal(actual.replace(",", "").strip())
                            .compareTo(new java.math.BigDecimal(expected))
                    == 0;
        } catch (NumberFormatException notNumber) {
            return false;
        }
    }
}

/* شرح الملف: يجهز حركة واحدة معروفة القيمة لموظف التجربة لمراجعة الطباعة أو التصدير. لا ينفذ خطوات واجهة ولا يجمع الإضافة والتعديل والحذف في حالة واحدة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;

final class HrMovementScenario {
    record Scenario(
            HrTestData.Record employee, HrMovementRecords.Kind kind, Map<String, Object> saved) {}

    private HrMovementScenario() {}

    static Scenario prepare(HrTestData data, String type, String value) throws Exception {
        HrTestData.Record employee;
        HrMovementRecords.Kind kind;
        Map<String, Object> saved;
        if (type.equals("VACATION")) {
            kind = HrMovementRecords.Kind.VACATION;
            var vacation = data.master(HrMasterScreen.VACATION_TYPES);
            var manager = data.employee(Map.of("isDepartment", true));
            employee =
                    data.employee(
                            Map.of(
                                    "vacationsBalances",
                                    List.of(HrEmployeeTabData.balance(vacation, 10))));
            saved =
                    data.movements()
                            .create(
                                    kind,
                                    employee,
                                    Map.of(
                                            "typeVacationId",
                                            vacation.id(),
                                            "adoptedFromId",
                                            manager.id(),
                                            "transactionDate",
                                            "2026-11-01",
                                            "startDate",
                                            "2026-11-01",
                                            "endDate",
                                            "2026-11-02",
                                            "notes",
                                            data.name("document-notes")));
        } else {
            employee = data.employee();
            if (type.equals("ADVANCE")) {
                kind = HrMovementRecords.Kind.ADVANCE;
                saved = data.movements().advance(employee);
            } else {
                kind = HrMovementRecords.Kind.ADJUSTMENT;
                var item =
                        data.master(
                                HrMasterScreen.SALARY_ITEMS,
                                Map.of("itemType", type, "nature", "value"));
                saved = data.movements().adjustment(employee, item, type, "value", value, value);
            }
        }
        return new Scenario(employee, kind, saved);
    }
}

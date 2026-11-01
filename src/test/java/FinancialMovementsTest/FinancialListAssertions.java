/* شرح الملف: يطابق بيانات السند الظاهرة في الاستعراض مع البيانات التي أدخلناها؛ لا يكتفي بوجود الصف أو بيانات API. */
package FinancialMovementsTest;

import static TestSupport.DisplayedRowAssertions.*;

import java.util.*;

final class FinancialListAssertions {
    private FinancialListAssertions() {}

    static void verify(FinancialScenarioTest owner, String amount) {
        var row = owner.page.displayedMovement(owner.marker);
        text(row, owner.expectedNotes, "الملاحظات", "ملاحظات");
        TestSupport.DecimalAmountAssertions.amount(column(row, "القيمة", "المبلغ", "قيمة"), amount);
        if (owner.kind()
                        == Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind
                                .RECEIPT
                || owner.kind()
                        == Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind
                                .PAYMENT) {
            boolean purchase =
                    owner.kind()
                            == Plugin_ERP.System_Modules.Login.FinancialMovements
                                    .FinancialMovementKind.PAYMENT;
            text(row, owner.party.name(), purchase ? "المورد" : "العميل");
            text(row, owner.data.agent(purchase).name(), "المندوب", "مندوب");
            text(row, owner.data.payment().name(), "طريقة الدفع", "طريقه الدفع");
        }
    }
}

/* شرح الملف: يطابق بيانات السند الظاهرة في الاستعراض مع البيانات التي أدخلناها؛ لا يكتفي بوجود الصف أو بيانات API. */
package FinancialMovementsTest;

import static TestSupport.DisplayedRowAssertions.*;

import Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind;

import java.util.*;

final class FinancialListAssertions {
    private FinancialListAssertions() {}

    static void verify(FinancialScenarioTest owner, String amount) {
        var row = owner.page.displayedMovement(owner.marker);
        if (owner.kind() == FinancialMovementKind.EXPENSE
                || owner.kind() == FinancialMovementKind.INCOME) {
            typedMovement(
                    row,
                    owner.party.name(),
                    "آخرى",
                    owner.directAccountMode ? owner.party.name() : "",
                    owner.directAccountMode,
                    owner.kind() == FinancialMovementKind.EXPENSE
                            ? "أنواع المصروفات"
                            : "أنواع الإيرادات");
        } else text(row, owner.expectedNotes, "الملاحظات", "ملاحظات");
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

    static void expense(
            Map<String, String> row,
            String party,
            String payment,
            String account,
            boolean directAccount) {
        typedMovement(row, party, payment, account, directAccount, "أنواع المصروفات");
    }

    static void typedMovement(
            Map<String, String> row,
            String party,
            String payment,
            String account,
            boolean directAccount,
            String typeHeading) {
        text(row, payment, "طريقة الدفع");
        if (!directAccount) text(row, party, typeHeading);
        text(row, account, "اسم الحساب");
    }
}

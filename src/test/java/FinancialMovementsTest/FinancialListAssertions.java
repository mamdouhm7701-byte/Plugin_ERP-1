/* شرح الملف: يطابق بيانات السند الظاهرة في الاستعراض مع البيانات التي أدخلناها؛ لا يكتفي بوجود الصف أو بيانات API. */
package FinancialMovementsTest;

import static TestSupport.DisplayedRowAssertions.*;

import Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind;

import java.util.*;

final class FinancialListAssertions {
    private FinancialListAssertions() {}

    static void verify(FinancialScenarioTest owner, String amount) {
        var row =
                owner.kind() == FinancialMovementKind.TRANSFER
                        ? owner.page.displayedTransfer(owner.marker)
                        : owner.page.displayedMovement(owner.marker);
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
        } else if (owner.kind().discount()) {
            text(row, owner.party.name(), owner.kind().partyLabel);
        } else if (owner.kind() == FinancialMovementKind.TRANSFER) {
            transferParties(
                    row,
                    owner.fromType,
                    owner.data.party(owner.fromType, 1).name(),
                    owner.toType,
                    owner.data.party(owner.toType, 2).name());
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

    static void transferParties(
            Map<String, String> row,
            String fromType,
            String fromName,
            String toType,
            String toName) {
        var headings =
                Map.of(
                        "Safe",
                        "خزينة",
                        "Bank",
                        "البنك",
                        "Customer",
                        "العميل",
                        "Supplier",
                        "المورد");
        if (!headings.containsKey(fromType) || !headings.containsKey(toType))
            throw new IllegalArgumentException("Unsupported transfer party type");
        headings.forEach(
                (type, heading) -> {
                    text(row, type.equals(fromType) ? fromName : "", "من " + heading);
                    text(row, type.equals(toType) ? toName : "", "إلى " + heading);
                });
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

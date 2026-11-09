/* شرح الملف: يحفظ سند قبض أو صرف ويفتحه من الاستعراض لمطابقة المتعامل والمندوب وطريقة الدفع والقيمة والملاحظات، ويراجع ثبات كود السند بعد تعديله. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.FinancialMovementKind;
import io.qameta.allure.Allure;
import java.util.Map;
import org.testng.Assert;

final class FinancialReopenAssertions {
    private FinancialReopenAssertions() {}

    static void verify(FinancialScenarioTest owner, boolean revise) {
        String amount = "125.50";
        owner.prepare(false);
        owner.fill(amount, false, false);
        var original = owner.persist(false, amount);
        Object code = owner.data.read(original).get("code");
        if (revise) {
            owner.page.editOwned(owner.marker);
            owner.page.captureSaves(owner.marker);
            amount = "184.75";
            owner.expectedNotes = owner.marker + "-updated";
            owner.page.amount(amount);
            owner.page.notes(owner.expectedNotes);
            var updated = owner.persist(false, amount);
            Assert.assertEquals(updated.id(), original.id(), "التعديل يحافظ على نفس السند");
        }
        owner.page.openList(owner.kind().route);
        owner.page.waitForList();
        Map<String, Object> persisted = owner.data.read(original);
        Assert.assertEquals(persisted.get("code"), code, "السند يحتفظ بالكود الأصلي");
        Assert.assertEquals(persisted.get("notes"), owner.expectedNotes, "الملاحظات محفوظة");
        owner.page.identifyMovement(owner.expectedNotes, code);
        FinancialListAssertions.verify(owner, amount);
        Allure.step("فتح السند من الاستعراض باستخدام كوده الأصلي");
        owner.page.editOwned(owner.expectedNotes);
        owner.page.verifyReopenedPayment(
                owner.kind().partyLabel,
                owner.party.name(),
                owner.data.agent(owner.kind() == FinancialMovementKind.PAYMENT).name(),
                owner.data.payment().name(),
                amount);
        Assert.assertEquals(owner.page.notesValue(), owner.expectedNotes, "الملاحظات الظاهرة");
    }
}

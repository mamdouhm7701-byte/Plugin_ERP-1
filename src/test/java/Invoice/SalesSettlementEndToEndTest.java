/* شرح الملف: اختبارات تعديل سند القبض وحذفه يعيدان حساب مديونية العميل: تعديل سند القبض وحذفه
 * يعيدان حساب مديونية العميل؛ بيع آجل ثم تحصيل كامل ثم حذف التحصيل يعيد المديونية؛ تحصيل جزئي ثم
 * كامل لفاتورة بيع آجلة.
 */
package Invoice;

import FinancialMovementsTest.FinancialWorkflow;
import Plugin_ERP.Util.DisplayedTableRow;
import TestSupport.DisplayedRowAssertions;
import TestSupport.WorkflowCleanupOrder;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

public final class SalesSettlementEndToEndTest extends SalesScenarioTest {
    private final List<FinancialWorkflow> settlements = new ArrayList<>();

    private FinancialWorkflow settlement(SalesTestData.Record invoice) {
        var flow =
                new FinancialWorkflow(
                        driver,
                        false,
                        customer.id(),
                        customer.name(),
                        agent.name(),
                        invoice.id(),
                        data.read(invoice).get("code"));
        settlements.add(flow);
        return flow;
    }

    @Test
    @Story("E2E بيع آجل ثم قبض جزئي ثم استكمال التحصيل")
    @Description(
            "فاتورة أساسها قبل الضريبة 300 ثم سندا قبض أساسهما 100 و200، وتضاف ضريبة الفرع إلى"
                    + " المبالغ مخصصان لنفس الفاتورة؛ المديونية 300 ثم200 ثم صفر والمخزون لا يتغير"
                    + " بالقبض.")
    public void creditSaleThenPartialAndFinalCollection() {
        prepare("Credit");
        var before = data.read(customer);
        fill("picker");
        var invoice = save(false);
        assertStock("3");
        assertCustomerDelta(before, "300");
        var flow = settlement(invoice);
        flow.pay(salesNet("100"));
        assertCustomerDelta(before, "200");
        assertStock("3");
        flow.pay(salesNet("200"));
        assertCustomerDelta(before, "0");
        assertStock("3");
    }

    @Test
    @Story("E2E بيع آجل ثم تعديل سند القبض وعكسه بالحذف")
    @Description(
            "يحصل أساس100 ثم يعدل أساس نفس السند إلى150 ثم يحذفه، مع احتساب ضريبة الفرع في المبالغ؛"
                    + " المديونية 200 ثم150 ثم300، مع ثبات حركة مخزون الفاتورة.")
    public void collectionEditAndDeleteRecalculateCustomerDebt() {
        prepare("Credit");
        var before = data.read(customer);
        fill("picker");
        var invoice = save(false);
        assertCustomerDelta(before, "300");
        var flow = settlement(invoice);
        var receipt = flow.pay(salesNet("100"));
        assertCustomerDelta(before, "200");
        receipt = flow.edit(receipt, salesNet("150"));
        assertCustomerDelta(before, "150");
        flow.delete(receipt);
        assertCustomerDelta(before, "300");
        assertStock("3");
    }

    @Test
    @Story("E2E بيع آجل ثم تحصيل كامل ثم حذف التحصيل يعيد المديونية")
    public void fullCollectionThenDeletionRestoresOutstandingDebt() {
        prepare("Credit");
        var before = data.read(customer);
        fill("picker");
        var invoice = save(false);
        assertCustomerDelta(before, "300");
        var flow = settlement(invoice);
        var receipt = flow.pay(salesNet("300"));
        assertCustomerDelta(before, "0");
        flow.delete(receipt);
        assertCustomerDelta(before, "300");
        assertStock("3");
    }

    @Test
    @Story("استعراض المبيعات يحدّث المدفوع والمتبقي بعد القبض وحذفه")
    @Description(
            "نحفظ فاتورة آجلة بثلاث وحدات بسعر 100. نراجع أنها غير مدفوعة، ثم نخصص لها قبضًا بقيمة"
                    + " وحدة فنراجع المدفوع والمتبقي تحت فلتر المدفوعة جزئيًا. بعد حذف السند ترجع"
                    + " الفاتورة إلى غير المدفوعة.")
    public void collectionChangesInvoiceListStatusAndAmounts() {
        prepare("Credit");
        var before = data.read(customer);
        fill("picker");
        var invoice = save(false);
        String code = data.read(invoice).get("code").toString();
        var flow = settlement(invoice);
        Allure.step(
                "التحقق من ظهور الفاتورة كغير مدفوعة ومطابقة الصافي والمتبقي",
                () -> {
                    verifyListSettlement(invoice, code, "0", "0", salesNet("300"));
                    page.slListRadio("status", "1");
                    page.slWaitListIds(Set.of());
                });
        var receipt = flow.pay(salesNet("100"));
        assertCustomerDelta(before, "200");
        Allure.step(
                "التحقق من ظهور الفاتورة كمدفوعة جزئيًا ومطابقة المبلغ المقبوض",
                () -> {
                    verifyListSettlement(invoice, code, "1", salesNet("100"), salesNet("200"));
                    page.slListRadio("status", "0");
                    page.slWaitListIds(Set.of());
                });
        flow.delete(receipt);
        assertCustomerDelta(before, "300");
        Allure.step(
                "التحقق من عودة الفاتورة إلى غير المدفوعة بعد حذف سند القبض",
                () -> {
                    verifyListSettlement(invoice, code, "0", "0", salesNet("300"));
                    page.slListRadio("status", "1");
                    page.slWaitListIds(Set.of());
                });
        assertStock("3");
    }

    private void verifyListSettlement(
            SalesTestData.Record invoice,
            String code,
            String status,
            String paid,
            String remaining) {
        page.slListScope(customer.name());
        page.slListRadio("status", status);
        page.slWaitListIds(Set.of(invoice.id()));
        var row = DisplayedTableRow.findByCode(driver, code);
        DisplayedRowAssertions.text(row, customer.name(), "المتعامل");
        DisplayedRowAssertions.amount(row, salesNet("300"), "الصافي", "الصافى");
        DisplayedRowAssertions.amount(row, paid, "المدفوع");
        DisplayedRowAssertions.amount(row, remaining, "الباقي", "المتبقي");
    }

    @Override
    @AfterMethod(alwaysRun = true)
    public void cleanSalesScenario(ITestResult result) {
        for (var flow : settlements) flow.capture();
        super.cleanSalesScenario(result);
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        WorkflowCleanupOrder.closeChildrenBeforeParents(
                settlements, () -> super.retrySalesCleanup());
    }
}

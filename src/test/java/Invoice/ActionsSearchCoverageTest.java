/* شرح الملف: حالتان مستقلتان للبحث عن فاتورة مملوكة من الإجراءات: مطابقة كودها ونوعها وتاريخها وسدادها، واختفاء النتيجة القديمة عند البحث بكود غير موجود. فاتورة ثابتة داخل المجموعة، مع مراجعة عدم تغيير الأصل أو المخزون والتنظيف بعدها. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.SalesActionsPage;
import Plugin_ERP.Util.DocumentDates;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigInteger;
import java.time.LocalDate;

public final class ActionsSearchCoverageTest extends SalesScenarioTest {
    private SalesTestData.Record source;
    private String code, date;

    @Override
    @BeforeMethod(alwaysRun = true)
    public void beginSalesScenario() {
        if (data == null || source == null) super.beginSalesScenario();
        else requirePreparedSession();
    }

    private void prepareSource() {
        if (source != null) return;
        prepare("Credit");
        fill("picker");
        source = save(false);
        var saved = data.read(source);
        code = saved.get("code").toString();
        date = saved.get("transactionDate").toString().substring(0, 10);
        Assert.assertEquals(date, LocalDate.now().toString());
    }

    @Test
    public void codeSearchReturnsOnlyOwnedInvoiceWithCorrectTypeDateAndPayment() {
        prepareSource();
        var actions = new SalesActionsPage(driver);
        actions.openInvoices();
        actions.search(code);
        Assert.assertEquals(actions.visibleInvoices().size(), 1, "فاتورة واحدة تطابق الكود");
        var summary = actions.summary(code);
        Assert.assertEquals(summary.get("نوع الحركة"), "فاتورة مبيعات");
        Assert.assertEquals(
                DocumentDates.parse(summary.get("تاريخ الحركة")), LocalDate.parse(date));
        Assert.assertEquals(summary.get("نوع السداد"), "آجل");
        assertSourceUnchanged();
        Allure.addAttachment(
                "بيانات بطاقة الفاتورة الظاهرة",
                "application/json",
                new org.json.JSONObject(summary).toString(),
                ".json");
    }

    @Test
    public void missingCodeClearsThePreviouslyDisplayedInvoice() {
        prepareSource();
        var actions = new SalesActionsPage(driver);
        actions.openInvoices();
        actions.search(code);
        Assert.assertEquals(
                actions.visibleInvoices().size(), 1, "الفاتورة موجودة قبل البحث المختلف");
        actions.summary(code);
        String missing = new BigInteger(code).add(BigInteger.valueOf(1000000)).toString();
        actions.search(missing);
        Assert.assertTrue(
                actions.visibleInvoices().isEmpty(),
                "لا تبقى نتيجة البحث السابق بعد اكتمال البحث بكود مختلف");
        assertSourceUnchanged();
        Allure.parameter("كود الفاتورة المحفوظة", code);
        Allure.parameter("الكود الذي لا يطابقها", missing);
    }

    private void assertSourceUnchanged() {
        var saved = data.read(source);
        Assert.assertEquals(saved.get("id"), source.id());
        Assert.assertEquals(saved.get("code").toString(), code);
        Assert.assertEquals(saved.get("notes"), source.name());
        sameNumber(firstLine(saved).get("quantity"), "3");
        assertStock("3");
    }
}

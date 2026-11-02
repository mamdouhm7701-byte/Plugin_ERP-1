/* شرح الملف: أربع حالات مستقلة لقائمة الدخل وتجميع حساب الإيراد والميزانية الطولية والعرضية. تقارن الصفوف والأكواد والإيراد والتكلفة والضريبة والإجماليات بحسبة مستقلة. تشترك القراءات فقط في فاتورة ثابتة واحدة داخل المجموعة، ثم يُلغى ترحيلها وتُنظّف بياناتها بعد كل المراجعات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.StatementReportAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.util.*;

public final class FinancialStatementReportContentTest extends SalesScenarioTest {
    private PostedStatementFixture statement;

    @Override
    @BeforeMethod(alwaysRun = true)
    public void beginSalesScenario() {
        if (statement == null) super.beginSalesScenario();
        else {
            requirePreparedSession();
            Assert.assertTrue(
                    statement.posted(),
                    "فاتورة قراءة التقارير لم تعد مرحلة؛ لا تواصل على بيانات متغيرة");
        }
    }

    private PostedStatementFixture fixture() throws Exception {
        if (statement == null) {
            statement = new PostedStatementFixture(this);
            statement.post();
        }
        Assert.assertTrue(statement.posted(), "فاتورة التجربة مرحلة قبل قراءة التقرير");
        Allure.parameter("كود الفاتورة المرحلة", statement.sourceCode);
        Allure.parameter(
                "نطاق البيانات", "فاتورة واحدة ثابتة لقراءة التقارير داخل هذه المجموعة فقط");
        return statement;
    }

    private List<Cell> read(String key, String title, String button) throws Exception {
        return read(key, title, button, true);
    }

    private List<Cell> read(String key, String title, String button, boolean hideZeros)
            throws Exception {
        fixture();
        try (var report = new ReportCataloguePage(driver)) {
            report.open("accounts-reports", "تقارير الحسابات", title, key);
            report.checkbox("اخفاء الارصدة الصفرية", hideZeros);
            report.show(button);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Object actualFlag = filters.get("hideZeroBalances");
            Assert.assertTrue(
                    actualFlag == null || actualFlag instanceof Boolean,
                    "قيمة اختيار إخفاء الأرصدة الصفرية ليست علامة اختيار معروفة");
            Assert.assertEquals(
                    Boolean.TRUE.equals(actualFlag),
                    hideZeros,
                    "اختيار إخفاء الأرصدة الصفرية أرسل بنفس قيمته الظاهرة في الشاشة");
            return report.allPages(20);
        }
    }

    private void account(
            List<Cell> cells, PostedStatementFixture.Account account, BigDecimal expected) {
        StatementReportAssertions.accountAmount(
                cells, account.name(), account.code(), expected.toPlainString());
    }

    private void optionalZeroAccount(
            List<Cell> cells, PostedStatementFixture.Account account, BigDecimal expected) {
        if (expected.signum() != 0
                || StatementReportAssertions.containsAccount(cells, account.name()))
            account(cells, account, expected);
    }

    @Test
    public void incomeStatementLeafRowsAndProfitMatchIndependentPostingRecipe() throws Exception {
        // Keep zero expense rows and their total visible for periodic inventory as well.
        var cells = read("incomeStatementReport", "تقرير قائمة الدخل", "استعراض", false);
        account(cells, statement.revenue, statement.expected.amount("revenue"));
        optionalZeroAccount(cells, statement.cost, statement.expected.amount("cost"));
        StatementReportAssertions.total(
                cells, "اجمالي الدائن", statement.expected.amount("revenue").toPlainString());
        StatementReportAssertions.total(
                cells, "اجمالي المدين", statement.expected.amount("cost").toPlainString());
        StatementReportAssertions.total(
                cells, "صافي ربح", statement.expected.profitSigned().toPlainString());
        Assert.assertFalse(
                StatementReportAssertions.containsAccount(cells, statement.vat.name()),
                "ضريبة القيمة المضافة ليست إيرادًا أو تكلفة في قائمة الدخل");
    }

    @Test
    public void incomeStatementRevenueParentEqualsOnlyItsOwnPostedChild() throws Exception {
        var cells = read("incomeStatementReport", "تقرير قائمة الدخل", "استعراض", false);
        account(cells, statement.revenue, statement.expected.amount("revenue"));
        Assert.assertTrue(
                StatementReportAssertions.containsAccount(cells, statement.revenueParent.name()),
                "قائمة الدخل لا تعرض حساب الإيراد الرئيسي المحفوظ رغم ظهور ابنه المرحل وإظهار"
                        + " الأرصدة الصفرية؛ الكود "
                        + statement.revenueParent.code());
        Allure.step(
                "مراجعة الحساب الرئيسي "
                        + statement.revenueParent.name()
                        + " كوده "
                        + statement.revenueParent.code()
                        + "؛ المتوقع "
                        + statement.expected.amount("revenue"));
        String actual =
                StatementReportAssertions.accountValue(
                        cells, statement.revenueParent.name(), statement.revenueParent.code());
        try {
            TestSupport.DecimalAmountAssertions.amount(
                    actual, statement.expected.amount("revenue").toPlainString());
        } catch (AssertionError mismatch) {
            throw new AssertionError(
                    "إجمالي حساب إيراد المبيعات الرئيسي في قائمة الدخل لا يساوي إيراد ابنه المرحل"
                            + " قبل الضريبة؛ المتوقع "
                            + statement.expected.amount("revenue")
                            + "، الفعلي "
                            + actual,
                    mismatch);
        }
    }

    @DataProvider
    public Object[][] balanceLayouts() {
        return new Object[][] {{"استعراض طولي"}, {"استعراض عرضي"}};
    }

    @Test(dataProvider = "balanceLayouts")
    public void balanceSheetAccountRowsAndBothSidesMatchIndependentRecipe(String button)
            throws Exception {
        var cells = read("balanceSheetReport", "تقرير الميزانية العمومية", button);
        account(cells, statement.customer, statement.expected.amount("customer"));
        optionalZeroAccount(cells, statement.inventory, statement.expected.amount("inventory"));
        optionalZeroAccount(cells, statement.vat, statement.expected.amount("vat"));
        StatementReportAssertions.total(
                cells, "اجمالي المدين", statement.expected.assets().toPlainString());
        StatementReportAssertions.total(
                cells, "اجمالي الدائن", statement.expected.liabilities().toPlainString());
        Assert.assertEquals(
                statement
                        .expected
                        .assets()
                        .add(statement.expected.liabilities())
                        .compareTo(BigDecimal.ZERO),
                0,
                "جانبا الميزانية متوازنان بعد فصل الربح والضريبة");
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        if (statement != null) {
            try {
                statement.close();
            } catch (Exception failure) {
                throw new AssertionError(
                        "استرجاع ترحيل قراءة القوائم المالية لم يكتمل؛ البيانات وسجلات الاسترجاع"
                                + " محفوظة",
                        failure);
            }
            if (!statement.restored())
                throw new AssertionError("لا تنظف الحسابات قبل حسم الترحيل والربط المحاسبي");
        }
        super.retrySalesCleanup();
    }
}

/* شرح الملف: ست مراجعات لبيانات استعراض المصروفات والإيرادات، بالنوع أو بالحساب المباشر. يطابق الكود والتاريخ والقيمة وطريقة الدفع والنوع والحساب، ويتأكد أن العمود غير المستخدم فارغ. ينظف حركات التجربة وبياناتها بعد المجموعة. يراجع علامة الضريبة صح و× وحسبة المصروف الخاضع100+15=115. حالة الترحيل تحتاج مراجعة منفصلة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;

public final class FinancialTypedListValuesTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.EXPENSE;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @DataProvider
    public Object[][] movementKinds() {
        return new Object[][] {{false}, {true}};
    }

    @Test(dataProvider = "movementKinds")
    public void typedMovementShowsItsTypeAndLeavesAccountColumnEmpty(boolean income) {
        review(income, false);
    }

    @Test(dataProvider = "movementKinds")
    public void directMovementShowsItsAccountAndLeavesTypeColumnEmpty(boolean income) {
        review(income, true);
    }

    @Test
    public void taxableExpenseShowsCheckAndIndependentTaxAmounts() {
        reviewTaxFlag(true);
    }

    @Test
    public void untaxableExpenseShowsCrossAndKeepsEnteredValue() {
        reviewTaxFlag(false);
    }

    private void reviewTaxFlag(boolean taxable) {
        selected = FinancialMovementKind.EXPENSE;
        prepare(false);
        fill("115", false, taxable);
        if (taxable) {
            var amounts = page.taxValues();
            TestSupport.DecimalAmountAssertions.amount(amounts[0], "100");
            TestSupport.DecimalAmountAssertions.amount(amounts[1], "15");
            TestSupport.DecimalAmountAssertions.amount(amounts[2], "115");
        }
        var movement = persist(false, "115");
        Assert.assertEquals(
                data.read(movement).get("isTaxApplied"), taxable, "اختيار الخضوع محفوظ");
        Assert.assertEquals(
                page.taxAppliedInList(marker),
                taxable,
                "علامة الاستعراض تطابق الخضوع الذي اخترناه");
        Allure.parameter("الخضوع للضريبة", taxable ? "خاضع: علامة صح" : "غير خاضع: علامة ×");
        Allure.parameter("القيمة المطلوبة", "115");
    }

    private void review(boolean income, boolean directAccount) {
        selected = income ? FinancialMovementKind.INCOME : FinancialMovementKind.EXPENSE;
        String today = LocalDate.now().toString();
        prepare(directAccount);
        fill("100.25", directAccount, false);
        var movement = persist(false, "100.25");
        var saved = data.read(movement);
        var row = page.displayedMovement(marker);
        String typeHeading = income ? "أنواع الإيرادات" : "أنواع المصروفات";
        Assert.assertEquals(
                saved.get("transactionDate").toString().substring(0, 10),
                today,
                "الحركة محفوظة بتاريخ يوم التجربة");
        DisplayedRowAssertions.text(row, saved.get("code").toString(), "الكود");
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(DisplayedRowAssertions.column(row, "التاريخ")),
                LocalDate.parse(today),
                "تاريخ الحركة ظاهر صحيحًا");
        FinancialListAssertions.typedMovement(
                row,
                party.name(),
                "آخرى",
                directAccount ? party.name() : "",
                directAccount,
                typeHeading);
        DisplayedRowAssertions.text(row, directAccount ? "" : party.name(), typeHeading);
        DisplayedRowAssertions.amount(row, "100.25", "القيمة");
        Allure.parameter("الحركة", income ? "إيراد" : "مصروف");
        Allure.parameter("طريقة الإضافة", directAccount ? "حساب مباشر" : "نوع الحركة");
        Allure.parameter("اسم النوع أو الحساب المطلوب", party.name());
        Allure.parameter("الكود المطلوب", saved.get("code"));
        Allure.parameter("التاريخ المطلوب", today);
        Allure.parameter("القيمة المطلوبة", "100.25");
        Allure.addAttachment(
                "الأعمدة الظاهرة لنفس حركة التجربة",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }
}

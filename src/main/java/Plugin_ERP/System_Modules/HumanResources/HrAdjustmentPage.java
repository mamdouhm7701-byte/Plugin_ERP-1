/* شرح الملف: يسجل استحقاقًا أو استقطاعًا لموظف التجربة، ويعرض حساب القيمة على الأساسي، ويعيد فتح نفس الحركة لتعديلها. القراءة والحذف في صفحة حركات الموظف. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrAdjustmentPage {
    private final WebDriver driver;
    private final HrFormFields fields;
    private HrMovementWrite write;

    public HrAdjustmentPage(WebDriver driver) {
        this.driver = driver;
        fields = new HrFormFields(driver);
    }

    public void open(Object employeeId, String employeeName, String type, String itemName) {
        new HrWorkspace(driver).open("benefitsAndDeductions/new");
        fields.choose("employee", employeeName);
        fields.choose(
                "benefitsAndDeductionsTypes", type.equals("earning") ? "إستحقاقات" : "إستقطاعات");
        fields.choose(type.equals("earning") ? "benfits" : "deductions", itemName);
        fields.choose("fromMonth", "يناير");
        fields.choose("toMonth", "يناير");
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.ADJUSTMENT);
    }

    public void edit(Object employeeId, Object movementId) {
        new HrMovementRecords(driver, HrMovementRecords.Kind.ADJUSTMENT)
                .detail(employeeId, movementId);
        new HrWorkspace(driver).open("benefitsAndDeductions/edit/" + movementId);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                    const view=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                    const form=view?.selectedItem;
                    return String(form?.id)===String(arguments[0])
                      &&view.employees?.some(e=>String(e.id)===String(arguments[1]))
                      &&view.salaryItems?.some(item=>String(item.id)===String(form.salaryItemId));
                    """,
                                                movementId,
                                                employeeId)));
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.ADJUSTMENT);
    }

    public void value(String amount) {
        fields.type("value", amount);
    }

    public String total() {
        return fields.value("total");
    }

    public String value() {
        return fields.value("value");
    }

    public void awaitTotal(String expected) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .withMessage("إجمالي البند لم يتحدث إلى " + expected)
                    .until(
                            d ->
                                    new java.math.BigDecimal(total().replace(",", ""))
                                                    .compareTo(new java.math.BigDecimal(expected))
                                            == 0);
        } catch (org.openqa.selenium.TimeoutException failure) {
            Object evidence =
                    VueComponentAccess.execute(
                            driver,
                            """
               const view=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
               const form=view?.selectedItem;
               return {form:form?Object.fromEntries(['id','employeeId','salaryItemId','itemType','nature','value','total','fromMonth','toMonth','fromYear','toYear'].map(k=>[k,form[k]])):null,
                  calculationNature:view?.benefitAndDeductionObject?.nature,basicSalary:view?.employeeObject?.basicSalary,
                  employeeLookupLoaded:view?.employees?.some(e=>String(e.id)===String(form?.employeeId)),
                  lookupBasicSalary:view?.employees?.find(e=>String(e.id)===String(form?.employeeId))?.basicSalary,
                  salaryItemLookupLoaded:view?.salaryItems?.some(item=>String(item.id)===String(form?.salaryItemId))};
               """);
            io.qameta.allure.Allure.addAttachment(
                    "مراجعة حساب بند الموظف قبل الحفظ",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(evidence),
                    ".json");
            throw new AssertionError(
                    "إجمالي البند المتوقع " + expected + "، والمعروض " + total(), failure);
        }
    }

    public void save() {
        fields.save();
        write.awaitSaved();
        new HrMasterPage(driver).dismiss();
    }
}

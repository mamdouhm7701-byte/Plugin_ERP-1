/* شرح الملف: يراجع ملف إكسيل الموظفين عمودًا بعمود: البيانات الشخصية والتعريفات وحالة العمل والتابعون والاستحقاقات والاستقطاعات. يستخدم موظفًا معروف البيانات ولا يعتبر تنزيل الملف وحده نجاحًا. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.annotations.Test;

public final class HrEmployeeExportTest extends HrCaseTest {
    @Test
    public void employeeExcelContainsEveryColumn() throws Exception {
        var earning =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of("itemType", "earning", "nature", "value"));
        var deduction =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of("itemType", "deduction", "nature", "value"));
        var employee =
                data.employee(
                        Map.ofEntries(
                                Map.entry("mobileNumber", "0500000017"),
                                Map.entry("email", "qa.hr@example.invalid"),
                                Map.entry("passportNumber", "QA1234567"),
                                Map.entry("passportExpirationDate", "2027-01-01"),
                                Map.entry("residenceNumber", "1234567890"),
                                Map.entry("residenceExpirationDate", "2027-02-01"),
                                Map.entry("jobNumber", "1234567"),
                                Map.entry("isSuspended", false),
                                Map.entry("isDepartment", true),
                                Map.entry("isShared", false),
                                Map.entry(
                                        "affiliateInformations",
                                        List.of(
                                                HrEmployeeTabData.dependent(
                                                        data.name("dependent")))),
                                Map.entry(
                                        "salaryItems",
                                        List.of(
                                                HrEmployeeTabData.salaryItem(earning, "100", "100"),
                                                HrEmployeeTabData.salaryItem(
                                                        deduction, "50", "50")))));
        var page = new HrEmployeeListPage(driver);
        page.open();
        page.text("employeeName", employee.name());
        var labels = new HrTablePage(driver);
        labels.awaitName(employee.name());
        var expected = new LinkedHashMap<String, String>();
        expected.put(labels.label("code"), employee.code());
        expected.put(labels.label("arabicName"), employee.name());
        expected.put(labels.label("englishName"), employee.name() + "-en");
        expected.put(labels.label("hireDate"), "2026-01-01");
        expected.put(labels.label("gender"), labels.label("male"));
        expected.put(labels.label("basicSalary"), "3000");
        for (var field :
                Map.of(
                                "mobile",
                                "0500000017",
                                "email",
                                "qa.hr@example.invalid",
                                "passportNumber",
                                "QA1234567",
                                "passportExpirationDate",
                                "2027-01-01",
                                "residenceNumber",
                                "1234567890",
                                "residenceExpirationDate",
                                "2027-02-01",
                                "jobNumber",
                                "1234567")
                        .entrySet()) expected.put(labels.label(field.getKey()), field.getValue());
        for (var field :
                data.employeeReferenceNames(new HrEmployeePage(driver).readId(employee.id()))
                        .entrySet()) expected.put(labels.label(field.getKey()), field.getValue());
        expected.put(labels.label("employeeWorkSituation"), labels.label("unSuspended"));
        expected.put(labels.label("accountName"), "");
        expected.put(labels.label("isEmployeeBelongsToManagement"), labels.label("yes"));
        expected.put(labels.label("isEmployeeShared"), labels.label("no"));
        expected.put(labels.label("affiliateCount"), "1");
        expected.put(labels.label("totalBenefits"), "100");
        expected.put(labels.label("totalDeductions"), "50");
        Allure.step(
                "تنزيل إكسيل الموظف "
                        + employee.name()
                        + " ومراجعة كل الأعمدة، ومنها الأساسي 3000 والاستحقاقات 100 والاستقطاعات 50 وتابع واحد");
        HrExportAssertions.workbookRow(
                new HrTableExportPage(driver).download("excel"), employee.code(), expected);
    }
}

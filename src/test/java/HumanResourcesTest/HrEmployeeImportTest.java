/* شرح الملف: حالات استيراد الموظفين المستقلة: قالب صالح وموظف صحيح ورفض الملف الناقص أو غير المناسب ورفض بيانات كل حقل على حدة. لا يرفع ملفات أو أسماء خارج تجربة الحالة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeImportTest extends HrCaseTest {
    @Test
    @Story("تنزيل قالب استيراد الموظفين بأعمدته المطلوبة")
    public void downloadsEmployeeTemplate() throws Exception {
        var page = new HrEmployeeImportPage(driver);
        page.openList();
        Path file = page.downloadTemplate();
        try (var workbook = WorkbookFactory.create(file.toFile())) {
            Assert.assertNotNull(
                    workbook.getSheet("documentation"), "ورقة تعليمات الاستيراد غير موجودة");
            var sheet = workbook.getSheet("employees");
            Assert.assertNotNull(sheet, "ورقة الموظفين غير موجودة");
            Assert.assertEquals(
                    sheet.getRow(0).getLastCellNum(), (short) 22, "عدد أعمدة القالب تغير");
            Assert.assertEquals(sheet.getRow(0).getCell(1).getStringCellValue(), "الاسم بالعربي");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    @Story("استيراد موظف ببيانات صحيحة يعرض نفس بياناته")
    public void importsOneOwnedEmployee() throws Exception {
        var page = new HrEmployeeImportPage(driver);
        page.openList();
        Path template = page.downloadTemplate();
        String name = data.expectEmployee();
        try (var file = HrImportWorkbook.prepare(driver, data, template, name, "")) {
            page.openUpload();
            page.file(file.file);
            Allure.step("رفع موظف " + name + "؛ أساسي 3000 وجوال 0500000017 وتعريفات التجربة");
            page.attemptImport();
            page.awaitImportFinished(true);
            var saved =
                    new WebDriverWait(driver, Duration.ofSeconds(30))
                            .withMessage("موظف الاستيراد الصحيح لم يحفظ")
                            .until(d -> data.find("employees", name));
            var actual = new HrEmployeePage(driver).readId(saved.get("id"));
            Assert.assertEquals(actual.get("arabicName"), name);
            Assert.assertEquals(actual.get("mobileNumber"), "0500000017");
            TestSupport.DecimalAmountAssertions.amount(
                    Objects.toString(actual.get("basicSalary")), "3000");
            for (var ref : HrTestData.EMPLOYEE_REFERENCES.entrySet())
                Assert.assertEquals(
                        Objects.toString(actual.get(ref.getKey() + "Id")),
                        Objects.toString(data.employeeFields().get(ref.getKey() + "Id")),
                        "تعريف موظف الاستيراد غير صحيح: " + ref.getKey());
        } finally {
            Files.deleteIfExists(template);
        }
    }

    @DataProvider
    public Object[][] invalidFields() {
        return new Object[][] {
            {"mobile"}, {"arabicName"}, {"basicSalary"}, {"hireDate"}, {"email"}, {"department"}
        };
    }

    @Test(dataProvider = "invalidFields")
    @Story("رفض استيراد موظف بحقل غير صحيح دون حفظه")
    public void rejectsInvalidEmployeeWorkbook(String field) throws Exception {
        var page = new HrEmployeeImportPage(driver);
        page.openList();
        Path template = page.downloadTemplate();
        String name = data.expectEmployee();
        try (var file = HrImportWorkbook.prepare(driver, data, template, name, field)) {
            page.openUpload();
            page.file(file.file);
            Allure.step("استيراد موظف " + name + " مع خطأ واحد في " + field);
            page.attemptImport();
            page.awaitImportFinished(false);
            Assert.assertFalse(page.alert().isBlank(), "لم تظهر رسالة نتيجة الاستيراد");
            data.attachCaseEvidence();
            Assert.assertNull(data.find("employees", name), "حُفظ موظف رغم عدم صحة حقل " + field);
        } finally {
            Files.deleteIfExists(template);
        }
    }

    @Test
    @Story("رفض الاستيراد قبل اختيار الملف")
    public void rejectsImportWithoutFile() {
        var page = new HrEmployeeImportPage(driver);
        page.openList();
        page.openUpload();
        page.attemptImport();
        Assert.assertEquals(page.alert(), new HrTablePage(driver).label("addFileFirst"));
    }

    @Test
    @Story("رفض رفع ملف نصي بدل إكسيل")
    public void rejectsUnsupportedFile() throws Exception {
        Path root = Path.of("target", "hr-import-workbooks");
        Files.createDirectories(root);
        Path file = Files.createTempFile(root, "invalid-", ".txt");
        try {
            Files.writeString(file, "HR owned invalid file");
            var page = new HrEmployeeImportPage(driver);
            page.openList();
            page.openUpload();
            page.file(file);
            Assert.assertFalse(page.alert().isBlank(), "صيغة الملف غير المدعومة لم تعرض تنبيهًا");
        } finally {
            Files.deleteIfExists(file);
        }
    }
}

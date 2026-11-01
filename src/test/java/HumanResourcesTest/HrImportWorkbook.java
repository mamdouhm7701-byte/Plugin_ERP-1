/* شرح الملف: يملأ نسخة من قالب الموظفين الذي ينزله البرنامج بموظف تجربة واحد وتعريفاته المعروفة. يراجع ملكية الاسم ومحتوى الملف قبل السماح برفعه وينظف الملف المحلي بعد الحالة. */
package HumanResourcesTest;

import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.openqa.selenium.WebDriver;

final class HrImportWorkbook implements AutoCloseable {
    final Path file;

    private HrImportWorkbook(Path file) {
        this.file = file;
    }

    static HrImportWorkbook prepare(
            WebDriver driver, HrTestData data, Path template, String name, String invalidField)
            throws Exception {
        if (!name.equals(data.name("EMP")))
            throw new IllegalArgumentException("اسم الاستيراد خارج حالة التجربة");
        var fields = data.employeeFields();
        Path directory = Path.of("target", "hr-import-workbooks").toAbsolutePath();
        Files.createDirectories(directory);
        Path output = Files.createTempFile(directory, "owned-employees-", ".xlsx");
        try (var workbook = WorkbookFactory.create(template.toFile())) {
            var sheet = workbook.getSheet("employees");
            if (sheet == null || sheet.getRow(0).getLastCellNum() != 22)
                throw new IllegalStateException(
                        "قالب الموظفين تغير؛ لن نرفع ملفًا بأعمدة غير معروفة");
            while (sheet.getLastRowNum() > 0) sheet.removeRow(sheet.getRow(sheet.getLastRowNum()));
            var row = sheet.createRow(1);
            String[] values = {
                "",
                name,
                name,
                "2026-01-01",
                "1",
                "3000",
                "0500000017",
                "qa.hr@example.invalid",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "1234567",
                "0",
                data.name("import-notes")
            };
            var keys =
                    List.of(
                            "department",
                            "division",
                            "qualification",
                            "job",
                            "religion",
                            "maritalStatus",
                            "nationality");
            for (int i = 0; i < keys.size(); i++) {
                String key = keys.get(i);
                var screen = HrTestData.EMPLOYEE_REFERENCES.get(key);
                String ref = data.referenceName(screen.endpoint, fields.get(key + "Id"));
                values[12 + i] = Objects.toString(data.find(screen.endpoint, ref).get("code"));
            }
            if (invalidField.equals("mobile")) values[6] = "123";
            if (invalidField.equals("arabicName")) values[1] = "";
            if (invalidField.equals("basicSalary")) values[5] = "";
            if (invalidField.equals("hireDate")) values[3] = "not-a-date";
            if (invalidField.equals("email")) values[7] = "invalid-address";
            if (invalidField.equals("department")) values[12] = "999999999";
            for (int i = 0; i < values.length; i++) row.createCell(i).setCellValue(values[i]);
            row.getCell(20).setBlank();
            if (!invalidField.equals("hireDate")) {
                row.getCell(3).setCellValue(java.sql.Date.valueOf("2026-01-01"));
                var dateStyle = workbook.createCellStyle();
                dateStyle.setDataFormat(
                        workbook.getCreationHelper().createDataFormat().getFormat("yyyy-mm-dd"));
                row.getCell(3).setCellStyle(dateStyle);
            }
            row.getCell(4).setCellValue(1);
            if (!invalidField.equals("basicSalary")) row.getCell(5).setCellValue(3000);
            for (int i = 12; i <= 18; i++)
                row.getCell(i).setCellValue(Double.parseDouble(values[i]));
            try (var stream = Files.newOutputStream(output)) {
                workbook.write(stream);
            }
        } catch (Exception | AssertionError failure) {
            Files.deleteIfExists(output);
            throw failure;
        }
        byte[] bytes = Files.readAllBytes(output);
        VueComponentAccess.execute(
                driver,
                """
            const cap=window.__hrOwnedCapture,name=arguments[0];
            if(!cap?.names.includes(name))throw Error('Import employee is not reserved');
            cap.importFile={names:[name],name:arguments[1],size:arguments[2],base64:arguments[3]};
            """,
                name,
                output.getFileName().toString(),
                bytes.length,
                Base64.getEncoder().encodeToString(bytes));
        return new HrImportWorkbook(output);
    }

    @Override
    public void close() throws Exception {
        Files.deleteIfExists(file);
    }
}

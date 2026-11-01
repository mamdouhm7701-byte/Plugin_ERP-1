/* شرح الملف: حالات منفصلة لإضافة مرفق الموظف وحفظه وإلغاء المرفق قبل الحفظ ورفض صيغة غير مناسبة وإضافة صورة الموظف. الملفات مصنوعة للتجربة فقط وتحذف محليًا مع بيانات الموظف. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.nio.file.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrEmployeeDocumentsTest extends HrCaseTest {
    private Path image() throws Exception {
        return HrDocumentFiles.image();
    }

    @Test
    public void savesEmployeeAttachment() throws Exception {
        var employee = data.employee();
        Path file = image();
        try {
            var page = new HrEmployeeDocumentsPage(driver);
            page.open(employee.id());
            page.attachment(file);
            page.acceptAttachment();
            page.save();
            data.attachCaseEvidence();
            var saved = new HrEmployeePage(driver).readId(employee.id());
            io.qameta.allure.Allure.addAttachment(
                    "بيانات مرفق الموظف بعد الحفظ",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            Map.of(
                                    "employeeId",
                                    employee.id(),
                                    "attachmentUrl",
                                    Objects.toString(saved.get("attachmentUrl"), ""),
                                    "attachmentFileExtension",
                                    Objects.toString(saved.get("attachmentFileExtension"), ""))),
                    ".json");
            String address = page.awaitSavedAttachment(employee.id());
            page.open(employee.id());
            Assert.assertTrue(
                    page.attachmentAddress().endsWith(address)
                            || page.attachmentAddress().equals(address),
                    "رابط المرفق المعاد فتحه لا يطابق الملف المحفوظ");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void cancelsPendingEmployeeAttachment() throws Exception {
        var employee = data.employee();
        Path file = image();
        try {
            var page = new HrEmployeeDocumentsPage(driver);
            page.open(employee.id());
            page.attachment(file);
            page.cancelAttachment();
            page.save();
            Assert.assertTrue(
                    Objects.toString(
                                    new HrEmployeePage(driver)
                                            .readId(employee.id())
                                            .get("attachmentUrl"),
                                    "")
                            .isBlank(),
                    "حفظ مرفق رغم إلغائه قبل حفظ الموظف");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void rejectsUnsupportedEmployeeAttachment() throws Exception {
        var employee = data.employee();
        Path root = Path.of("target", "hr-test-documents");
        Files.createDirectories(root);
        Path file = Files.createTempFile(root, "invalid-", ".txt");
        try {
            Files.writeString(file, "owned invalid attachment");
            var page = new HrEmployeeDocumentsPage(driver);
            page.open(employee.id());
            page.attachment(file);
            Assert.assertFalse(page.alert().isBlank(), "لم يظهر تنبيه صيغة المرفق");
            Assert.assertTrue(
                    Objects.toString(
                                    new HrEmployeePage(driver)
                                            .readId(employee.id())
                                            .get("attachmentUrl"),
                                    "")
                            .isBlank(),
                    "ملف بصيغة غير مدعومة حفظ في الموظف");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void savesEmployeePhoto() throws Exception {
        var employee = data.employee();
        Path file = image();
        try {
            var page = new HrEmployeeDocumentsPage(driver);
            page.open(employee.id());
            page.image(file);
            page.save();
            var saved = new HrEmployeePage(driver).readId(employee.id());
            Assert.assertFalse(
                    Objects.toString(saved.get("imageUrl"), "").isBlank(), "صورة الموظف لم تحفظ");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void rejectsOversizedEmployeeAttachment() throws Exception {
        var employee = data.employee();
        Path root = Path.of("target", "hr-test-documents");
        Files.createDirectories(root);
        Path file = Files.createTempFile(root, "oversized-", ".png");
        try {
            try (var contents = new java.io.RandomAccessFile(file.toFile(), "rw")) {
                contents.setLength(5L * 1024 * 1024 + 1);
            }
            var page = new HrEmployeeDocumentsPage(driver);
            page.open(employee.id());
            page.attachment(file);
            Assert.assertEquals(
                    page.alert(),
                    new HrTablePage(driver).label("fileSizeExceedsFiveMiB"),
                    "يجب توضيح تجاوز الحد الأقصى للمرفق");
            Assert.assertTrue(
                    Objects.toString(
                                    new HrEmployeePage(driver)
                                            .readId(employee.id())
                                            .get("attachmentUrl"),
                                    "")
                            .isBlank(),
                    "حفظ مرفق أكبر من الحد المسموح");
        } finally {
            Files.deleteIfExists(file);
        }
    }
}

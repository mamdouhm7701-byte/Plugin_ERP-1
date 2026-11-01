/* شرح الملف: يراجع ربط موظف التجربة بحساب فرعي موجود، وظهور الحساب عند إعادة الفتح، وإلغاء الربط. لا ينشئ أو يعدل أو يحذف حسابات مالية. كل عملية حالة مستقلة بموظف خاص بها. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import TestSupport.FixtureSession;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrEmployeeAccountingLinkTest extends HrCaseTest {
    private record Account(Object id, String name) {}

    private Account account() {
        Object response =
                new HrFixtureApi(driver, new FixtureSession(driver))
                        .call("get", "accounts", Map.of())
                        .get("entity");
        if (!(response instanceof List<?> rows))
            throw new AssertionError("تعذر قراءة الحسابات المتاحة لربط الموظف");
        var accounts =
                rows.stream()
                        .filter(Map.class::isInstance)
                        .map(r -> (Map<?, ?>) r)
                        .filter(r -> "sub".equals(r.get("type")))
                        .filter(
                                r ->
                                        r.get("id") != null
                                                && r.get("arabicName") instanceof String name
                                                && !name.isBlank())
                        .toList();
        return accounts.stream()
                .filter(
                        r ->
                                accounts.stream()
                                                .filter(
                                                        a ->
                                                                a.get("arabicName")
                                                                        .toString()
                                                                        .strip()
                                                                        .equals(
                                                                                r.get("arabicName")
                                                                                        .toString()
                                                                                        .strip()))
                                                .count()
                                        == 1)
                .map(r -> new Account(r.get("id"), r.get("arabicName").toString().strip()))
                .findFirst()
                .orElseThrow(
                        () ->
                                new AssertionError(
                                        "لا يوجد حساب فرعي باسم مميز لتجربة الربط؛ لم نغيّر دليل الحسابات"));
    }

    @Test
    public void assignsEmployeeAccountingLink() throws Exception {
        var account = account();
        var employee = data.employee();
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        Allure.step(
                "اختيار الحساب " + account.name() + " للموظف " + employee.name() + " وحفظ الملف");
        page.choose("accountingLinkage", account.name());
        page.save();
        Assert.assertEquals(
                Objects.toString(new HrEmployeePage(driver).readId(employee.id()).get("accountId")),
                Objects.toString(account.id()));
    }

    @Test
    public void reopensEmployeeAccountingLink() throws Exception {
        var account = account();
        var employee = data.employee(Map.of("accountId", account.id()));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        Assert.assertEquals(
                page.selectedChoice("accountingLinkage"),
                account.name(),
                "الحساب المحفوظ لا يظهر عند فتح الموظف");
    }

    @Test
    public void clearsOptionalEmployeeAccountingLink() throws Exception {
        var account = account();
        var employee = data.employee(Map.of("accountId", account.id()));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.clearChoice("accountingLinkage");
        page.save();
        Object actual = new HrEmployeePage(driver).readId(employee.id()).get("accountId");
        Assert.assertTrue(
                actual == null || "0".equals(actual.toString()),
                "بقي الحساب بعد إلغاء الربط الاختياري");
    }
}

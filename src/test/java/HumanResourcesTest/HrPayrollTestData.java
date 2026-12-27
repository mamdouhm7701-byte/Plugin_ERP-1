/* شرح الملف: يجهز راتب موظف الحالة لشهر محدد عبر خدمة البرنامج أو يسجل نية احتسابه من الواجهة، ثم يحذف الراتب غير المرحل نفسه قبل تنظيف الموظف والحركات. */
package HumanResourcesTest;

import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.*;
import java.nio.file.*;
import java.util.*;
import org.openqa.selenium.WebDriver;

final class HrPayrollTestData implements AutoCloseable {
    private final WebDriver driver;
    private final HrFixtureApi api;
    private final FixtureSession session;
    private final String marker;
    private final Path journal;
    private final List<Map<String, Object>> entries = new ArrayList<>();

    HrPayrollTestData(WebDriver driver, HrFixtureApi api, FixtureSession session, String marker) {
        this.driver = driver;
        this.api = api;
        this.session = session;
        this.marker = marker;
        journal = Path.of("target", "hr-case-payrolls", marker + ".json");
    }

    void expect(HrTestData.Record employee, int year, int month) {
        session.verify();
        if (!employee.name().startsWith(marker) || !employee.endpoint().equals("employees"))
            throw new AssertionError("موظف راتب خارج بيانات الحالة");
        var entry = new LinkedHashMap<String, Object>();
        entry.put("origin", session.origin);
        entry.put("branchId", session.branchId);
        entry.put("erpRunBranchId", System.getProperty("erp.active.owned.branch", ""));
        entry.put("employeeId", employee.id());
        entry.put("employeeName", employee.name());
        entry.put("year", year);
        entry.put("month", month);
        entry.put("status", "CREATE_INTENT");
        entries.add(entry);
        FixtureJournals.write(journal, entries);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> records() {
        session.verify();
        Object raw = api.call("get", "CalculateSaleries", Map.of()).get("entity");
        if (!(raw instanceof List<?> rows))
            throw new AssertionError("قائمة الرواتب غير معروفة؛ لا يمكن تأكيد التنظيف");
        return rows.stream().map(r -> (Map<String, Object>) r).toList();
    }

    Map<String, Object> create(HrTestData.Record employee, int year, int month) {
        expect(employee, year, month);
        var entry = entries.getLast();
        entry.put("status", "CREATE_REQUESTED");
        FixtureJournals.write(journal, entries);
        api.call(
                "create",
                "CalculateSaleries",
                Map.of("employeeId", employee.id(), "year", year, "month", month));
        var matches = records().stream().filter(r -> matches(entry, r)).toList();
        if (matches.size() != 1)
            throw new AssertionError("لم يتأكد راتب واحد لموظف التجربة والشهر المطلوب");
        entry.put("id", matches.getFirst().get("id"));
        entry.put("status", "CREATED");
        FixtureJournals.write(journal, entries);
        return matches.getFirst();
    }

    private boolean matches(Map<String, Object> expected, Map<String, Object> actual) {
        return List.of("employeeId", "year", "month").stream()
                .allMatch(
                        k ->
                                Objects.toString(expected.get(k))
                                        .equals(Objects.toString(actual.get(k))));
    }

    @Override
    public void close() throws Exception {
        for (var entry : entries) {
            if ("DELETED".equals(entry.get("status"))) continue;
            session.verify();
            Object write =
                    VueComponentAccess.execute(driver, "return window.__hrPayrollWrite||null");
            if (write instanceof Map<?, ?> state && "PENDING".equals(state.get("status")))
                throw new AssertionError("احتساب الراتب معلق؛ سجل الاسترجاع والموظف محفوظان");
            var salaries = records().stream().filter(r -> matches(entry, r)).toList();
            if (salaries.isEmpty() && "CREATE_REQUESTED".equals(entry.get("status")))
                throw new AssertionError("طلب راتب API غير محسوم؛ نحتفظ بسجله");
            entry.put("salaryIds", salaries.stream().map(r -> r.get("id")).toList());
            FixtureJournals.write(journal, entries);
            if (TestSupport.RunCleanupPolicy.retainOwnedFixtures()) continue;
            for (var salary : salaries) {
                if (Boolean.TRUE.equals(salary.get("isPosted")))
                    throw new AssertionError("راتب التجربة مرحل؛ لن نحذفه تلقائيًا");
                var identity =
                        new HrMovementTestData.Movement(
                                "CalculateSaleries",
                                salary.get("id"),
                                entry.get("employeeName").toString(),
                                salary);
                FixtureRecordDeletion.delete(
                        identity,
                        record ->
                                records().stream()
                                        .filter(r -> record.id().equals(r.get("id")))
                                        .findFirst()
                                        .orElse(null),
                        (record, saved) ->
                                matches(entry, saved)
                                        && !Boolean.TRUE.equals(saved.get("isPosted")),
                        record ->
                                api.call("delete", "CalculateSaleries", Map.of("id", record.id())));
            }
            if (records().stream().anyMatch(r -> matches(entry, r)))
                throw new AssertionError("راتب التجربة ما زال موجودًا بعد التنظيف");
            entry.put("status", "DELETED");
            FixtureJournals.write(journal, entries);
        }
        if (TestSupport.RunCleanupPolicy.cleanupEnabled()) Files.deleteIfExists(journal);
    }
}

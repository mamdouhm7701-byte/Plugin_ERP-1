/* شرح الملف: يجهز حركات موظف الحالة عبر خدمة البرنامج المستخدمة في المشروع، ويتابع حركات الواجهة المتوقعة. ينظف الحركات المؤكدة قبل الموظف، ويحتفظ بالسجل عند طلب معلق أو حذف غير مؤكد. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.*;
import java.nio.file.*;
import java.util.*;
import org.openqa.selenium.WebDriver;

final class HrMovementTestData implements AutoCloseable {
    record Movement(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    private final WebDriver driver;
    private final HrFixtureApi api;
    private final FixtureSession session;
    private final String marker;
    private final Path journal;
    private final List<Map<String, Object>> entries = new ArrayList<>();

    HrMovementTestData(WebDriver driver, HrFixtureApi api, FixtureSession session, String marker) {
        this.driver = driver;
        this.api = api;
        this.session = session;
        this.marker = marker;
        journal = Path.of("target", "hr-case-movements", marker + ".json");
    }

    private void persist() {
        FixtureJournals.write(journal, entries);
    }

    private void owner(HrTestData.Record employee) {
        session.verify();
        if (!employee.endpoint().equals("employees") || !employee.name().startsWith(marker))
            throw new AssertionError("موظف خارج بيانات الحالة");
        Object raw = api.call("get", "employees", Map.of("id", employee.id())).get("entity");
        if (!(raw instanceof Map<?, ?> saved)
                || !employee.name().equals(saved.get("arabicName"))
                || !employee.id().toString().equals(Objects.toString(saved.get("id"))))
            throw new AssertionError("تغيرت هوية موظف حركة HR؛ لن نتابع الحفظ أو التنظيف");
    }

    void expect(HrMovementRecords.Kind kind, HrTestData.Record employee) {
        owner(employee);
        if (entries.stream()
                .anyMatch(
                        e ->
                                kind.name().equals(e.get("kind"))
                                        && employee.id().equals(e.get("employeeId")))) return;
        var entry = new LinkedHashMap<String, Object>();
        entry.put("origin", session.origin);
        entry.put("branchId", session.branchId);
        entry.put("erpRunBranchId", System.getProperty("erp.active.owned.branch", ""));
        entry.put("kind", kind.name());
        entry.put("employeeId", employee.id());
        entry.put("employeeName", employee.name());
        entry.put("status", "UI_CREATE_INTENT");
        entries.add(entry);
        persist();
    }

    Map<String, Object> create(
            HrMovementRecords.Kind kind, HrTestData.Record employee, Map<String, Object> fields) {
        expect(kind, employee);
        var payload = new LinkedHashMap<String, Object>(fields);
        payload.put("employeeId", employee.id());
        var entry =
                entries.stream()
                        .filter(
                                e ->
                                        kind.name().equals(e.get("kind"))
                                                && employee.id().equals(e.get("employeeId")))
                        .findFirst()
                        .orElseThrow();
        entry.put("status", "CREATE_REQUESTED");
        entry.put("values", payload);
        persist();
        var result =
                api.call(
                        "create",
                        kind.endpoint + (kind.advance == null ? "" : "/" + kind.advance),
                        payload);
        if (result.get("id") == null)
            throw new AssertionError("الخدمة لم تؤكد رقم حركة التجهيز؛ نحتفظ بسجلها");
        entry.put("id", result.get("id"));
        entry.put("status", "CREATED");
        persist();
        return new HrMovementRecords(driver, kind).detail(employee.id(), result.get("id"));
    }

    Map<String, Object> advance(HrTestData.Record employee) {
        return create(
                HrMovementRecords.Kind.ADVANCE,
                employee,
                Map.<String, Object>ofEntries(
                        Map.entry("departmentId", employee.values().get("departmentId")),
                        Map.entry("transactionDate", "2026-01-01"),
                        Map.entry("fromMonth", "1"),
                        Map.entry("toMonth", "1"),
                        Map.entry("fromYear", "2026"),
                        Map.entry("toYear", "2026"),
                        Map.entry("total", 600),
                        Map.entry("value", 600),
                        Map.entry("installmentsNumber", 1),
                        Map.entry("isAdvancePayment", true),
                        Map.entry("isFixed", true),
                        Map.entry("itemType", 2)));
    }

    Map<String, Object> adjustment(
            HrTestData.Record employee,
            HrTestData.Record item,
            String type,
            String nature,
            String value,
            String total) {
        if (!item.name().startsWith(marker))
            throw new AssertionError("بند راتب خارج بيانات الحالة");
        return create(
                HrMovementRecords.Kind.ADJUSTMENT,
                employee,
                Map.<String, Object>ofEntries(
                        Map.entry("salaryItemId", item.id()),
                        Map.entry("itemType", type),
                        Map.entry("nature", nature),
                        Map.entry("value", value),
                        Map.entry("total", total),
                        Map.entry("transactionDate", "2026-01-01"),
                        Map.entry("fromMonth", 1),
                        Map.entry("toMonth", 1),
                        Map.entry("fromYear", 2026),
                        Map.entry("toYear", 2026),
                        Map.entry("isAdvancePayment", false)));
    }

    @Override
    public void close() throws Exception {
        var reversed = new ArrayList<>(entries);
        Collections.reverse(reversed);
        for (var entry : reversed) {
            if ("DELETED".equals(entry.get("status"))) continue;
            var kind = HrMovementRecords.Kind.valueOf(entry.get("kind").toString());
            Object employeeId = entry.get("employeeId");
            String employeeName = entry.get("employeeName").toString();
            owner(new HrTestData.Record("employees", employeeName, Map.of("id", employeeId)));
            Object raw =
                    VueComponentAccess.execute(driver, "return window.__hrMovementWrite||null");
            if (raw instanceof Map<?, ?> write
                    && write.get("sent") instanceof Map<?, ?> sent
                    && employeeId.toString().equals(Objects.toString(sent.get("employeeId")))) {
                entry.put("lastWrite", write);
                persist();
                if ("PENDING".equals(write.get("status")))
                    throw new AssertionError("حفظ حركة HR ما زال معلقًا؛ لن نحذف الموظف قبل حسمه");
                if ("SAVED".equals(write.get("status"))
                        && write.get("result") instanceof Number id
                        && (kind.endpoint + (kind.advance == null ? "" : "/" + kind.advance))
                                .equals(write.get("endpoint"))) entry.put("id", id);
            }
            var records = new HrMovementRecords(driver, kind);
            var ids = new LinkedHashSet<Object>();
            if (entry.get("id") != null) ids.add(entry.get("id"));
            for (var row : records.records(employeeId)) ids.add(row.get("id"));
            entry.put("movementIds", new ArrayList<>(ids));
            persist();
            if (ids.isEmpty() && "CREATE_REQUESTED".equals(entry.get("status")))
                throw new AssertionError("نتيجة إنشاء حركة API غير مؤكدة؛ سجلها وموظفها محفوظان");
            if (TestSupport.RunCleanupPolicy.retainOwnedFixtures()) continue;
            var reader =
                    new FixtureRecordReader(
                            (endpoint, values) -> api.call("get", endpoint, values), Set.of());
            for (Object id : ids) {
                var identity =
                        new Movement(
                                kind.endpoint, id, employeeName, Map.of("employeeId", employeeId));
                FixtureRecordDeletion.delete(
                        identity,
                        reader::read,
                        (record, saved) ->
                                employeeId
                                                .toString()
                                                .equals(Objects.toString(saved.get("employeeId")))
                                        && id.toString().equals(Objects.toString(saved.get("id"))),
                        record ->
                                api.call(
                                        "delete",
                                        kind.endpoint
                                                + (kind == HrMovementRecords.Kind.VACATION
                                                        ? ""
                                                        : "/" + employeeId),
                                        Map.of("id", id)));
            }
            if (!records.records(employeeId).isEmpty())
                throw new AssertionError("بقيت حركة لموظف التجربة بعد التنظيف");
            entry.put("status", "DELETED");
            persist();
        }
        if (TestSupport.RunCleanupPolicy.cleanupEnabled()) Files.deleteIfExists(journal);
    }
}

/* شرح الملف: ينظف تعريفات وموظفي تجربة HR من سجل واحد بعد انقطاع التشغيل. يطابق البيئة والفرع والاسم والرقم، ويرفض حذف موظف له حركة أو راتب أو طلب حفظ لم يحسم. يحتفظ بالسجل إذا لم يتأكد الحذف. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import TestSupport.*;
import java.nio.file.*;
import java.util.*;

public final class HrCaseRecovery extends HrBaseTest {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].matches("QA-HR-[a-f0-9-]+"))
            throw new IllegalArgumentException("حدد سجل تجربة HR واحدًا");
        String marker = args[0];
        Path root = Path.of("target", "hr-case-fixtures").toAbsolutePath().normalize();
        Path file = root.resolve(marker + ".json").normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file))
            throw new IllegalArgumentException("سجل التجربة غير موجود");
        for (String directory : List.of("hr-case-movements", "hr-case-payrolls"))
            if (Files.exists(Path.of("target", directory, marker + ".json")))
                throw new IllegalStateException("حركات أو رواتب مسجلة تحتاج حسمًا قبل حذف الموظف");
        var entries =
                (List<Map<String, Object>>)
                        new org.json.simple.parser.JSONParser().parse(Files.readString(file));
        var recovery = new HrCaseRecovery();
        try {
            recovery.startHr();
            var session = new FixtureSession(recovery.driver);
            var api = new HrFixtureApi(recovery.driver, session);
            Set<String> allowed = new HashSet<>();
            for (var screen : HrMasterScreen.values())
                allowed.add(screen.endpoint.toLowerCase(Locale.ROOT));
            allowed.add("employees");
            var reversed = new ArrayList<>(entries);
            Collections.reverse(reversed);
            reversed.sort(
                    Comparator.comparingInt(
                            e ->
                                    "employees"
                                                    .equalsIgnoreCase(
                                                            Objects.toString(e.get("endpoint")))
                                            ? 0
                                            : 1));
            for (var entry : reversed) {
                session.verify();
                if (!HrWorkspace.sameOrigin(session.origin, Objects.toString(entry.get("origin")))
                        || !Objects.toString(session.branchId)
                                .equals(Objects.toString(entry.get("branchId")))
                        || !marker.equals(entry.get("marker")))
                    throw new IllegalStateException("بيئة أو فرع أو علامة سجل الاسترجاع مختلفة");
                String endpoint = Objects.toString(entry.get("endpoint")),
                        name = Objects.toString(entry.get("name"));
                if (!allowed.contains(endpoint.toLowerCase(Locale.ROOT))
                        || !name.startsWith(marker + "-"))
                    throw new IllegalStateException("سجل خارج ملكية التجربة");
                Object raw = api.call("get", endpoint, Map.of()).get("entity");
                if (!(raw instanceof List<?> rows))
                    throw new IllegalStateException("قائمة الاسترجاع غير معروفة");
                var matches =
                        rows.stream()
                                .map(r -> (Map<String, Object>) r)
                                .filter(
                                        r ->
                                                List.of("arabicName", "englishName").stream()
                                                        .anyMatch(
                                                                k ->
                                                                        name.equals(r.get(k))
                                                                                || (entry.get(
                                                                                                        "updatedName")
                                                                                                instanceof
                                                                                                String
                                                                                                        updated
                                                                                        && updated
                                                                                                .startsWith(
                                                                                                        marker
                                                                                                                + "-")
                                                                                        && updated
                                                                                                .equals(
                                                                                                        r
                                                                                                                .get(
                                                                                                                        k)))))
                                .toList();
                if (matches.size() > 1) throw new IllegalStateException("تكرر اسم سجل الاسترجاع");
                if (!matches.isEmpty()) {
                    var saved = matches.getFirst();
                    Object id = saved.get("id");
                    if (entry.get("id") != null
                            && !Objects.toString(entry.get("id")).equals(Objects.toString(id)))
                        throw new IllegalStateException("معرف سجل الاسترجاع تغير");
                    if (endpoint.equalsIgnoreCase("employees")) {
                        for (var kind : HrMovementRecords.Kind.values())
                            if (!new HrMovementRecords(recovery.driver, kind).records(id).isEmpty())
                                throw new IllegalStateException("للموظف حركات؛ لن نحذفه");
                        Object payroll =
                                api.call("get", "CalculateSaleries", Map.of()).get("entity");
                        if (!(payroll instanceof List<?> salaries)
                                || salaries.stream()
                                        .map(r -> (Map<?, ?>) r)
                                        .anyMatch(
                                                r ->
                                                        Objects.toString(id)
                                                                .equals(
                                                                        Objects.toString(
                                                                                r.get(
                                                                                        "employeeId")))))
                            throw new IllegalStateException(
                                    "للموظف راتب أو قائمة الرواتب غير معروفة");
                    }
                    var owned =
                            new HrTestData.Record(
                                    endpoint, Objects.toString(saved.get("arabicName")), saved);
                    var reader =
                            new FixtureRecordReader(
                                    (url, values) -> api.call("get", url, values), Set.of());
                    FixtureRecordDeletion.delete(
                            owned,
                            reader::read,
                            (identity, current) ->
                                    Objects.toString(identity.id())
                                                    .equals(Objects.toString(current.get("id")))
                                            && FixtureOwnership.owns(
                                                    marker, Set.of(), identity, current, List.of()),
                            identity ->
                                    api.call(
                                            "delete",
                                            identity.endpoint(),
                                            Map.of("id", identity.id())));
                }
                entry.put("status", "DELETED");
                FixtureJournals.write(file, entries);
            }
            Files.delete(file);
            System.out.println("تم التأكد من تنظيف بيانات سجل HR المحدد");
        } finally {
            recovery.stopHr();
        }
    }
}

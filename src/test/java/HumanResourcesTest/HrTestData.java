/* شرح الملف: يجهز بيانات مستقلة لكل حالة HR عبر الخدمة، ويسجل ملكيتها قبل الإنشاء وينظفها بعكس ترتيب الربط مع إعادة استخدام تعريفات الموظف الثابتة داخل الكلاس. لا يختبر تعديل الموظف أو حذفه بدل الحالة، ولا يمس بيانات خارج سجل التجربة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import Plugin_ERP.Util.*;
import java.nio.file.*;
import java.util.*;
import org.openqa.selenium.WebDriver;

final class HrTestData implements AutoCloseable {
    record Record(String endpoint, String name, Map<String, Object> values)
            implements TestSupport.OwnedFixtureRecord {
        public Object id() {
            return values.get("id");
        }

        String code() {
            return Objects.toString(values.get("code"));
        }
    }

    static final Map<String, HrMasterScreen> EMPLOYEE_REFERENCES;

    static {
        var refs = new LinkedHashMap<String, HrMasterScreen>();
        refs.put("department", HrMasterScreen.DEPARTMENTS);
        refs.put("division", HrMasterScreen.DIVISIONS);
        refs.put("qualification", HrMasterScreen.QUALIFICATIONS);
        refs.put("job", HrMasterScreen.JOBS);
        refs.put("religion", HrMasterScreen.RELIGIONS);
        refs.put("maritalStatus", HrMasterScreen.MARITAL_STATUS);
        refs.put("nationality", HrMasterScreen.NATIONALITIES);
        EMPLOYEE_REFERENCES = Collections.unmodifiableMap(refs);
    }

    private static final Set<String> ENDPOINTS = new HashSet<>();

    static {
        for (var screen : HrMasterScreen.values()) ENDPOINTS.add(screen.endpoint);
        ENDPOINTS.add("employees");
    }

    private final WebDriver driver;
    private final TestSupport.FixtureSession session;
    private final HrFixtureApi api;
    private final HrUiCapture capture;
    private final String marker = "QA-HR-" + UUID.randomUUID().toString().substring(0, 12);
    private final List<Map<String, Object>> entries = new ArrayList<>();
    private final Path journal;
    private HrMovementTestData movements;
    private HrPayrollTestData payrolls;
    private final Map<String, Object> employeeReferences = new LinkedHashMap<>();
    private int scenario;
    private String scenarioScope = "";

    HrTestData(WebDriver driver, String selectedHrBranch) throws Exception {
        this.driver = driver;
        session = new TestSupport.FixtureSession(driver);
        String ownedBranch = System.getProperty("erp.active.owned.branch", "");
        if (!ownedBranch.isBlank()) session.requireBranch(selectedHrBranch);
        api = new HrFixtureApi(driver, session);
        capture = new HrUiCapture(driver, marker, ENDPOINTS);
        journal = Path.of("target", "hr-case-fixtures", marker + ".json");
        Files.createDirectories(journal.getParent());
        persist();
    }

    void beginScenario() throws Exception {
        origin();
        if (scenario > 0) closeScenario();
        scenarioScope = "case-" + (++scenario) + "-";
    }

    String name(String purpose) {
        return marker + "-" + scenarioScope + purpose;
    }

    HrMovementTestData movements() {
        if (movements == null) movements = new HrMovementTestData(driver, api, session, marker);
        return movements;
    }

    HrPayrollTestData payrolls() {
        if (payrolls == null) payrolls = new HrPayrollTestData(driver, api, session, marker);
        return payrolls;
    }

    Record employee(Map<String, Object> additions) throws Exception {
        var payload = employeeFields();
        payload.putAll(additions);
        String name = name("EMP-" + entries.size());
        payload.put("arabicName", name);
        payload.put("englishName", name + "-en");
        return create("employees", name, payload);
    }

    private void origin() {
        session.verify();
        HrWorkspace.requireOrigin(driver);
    }

    private void persist() throws Exception {
        var rows = new ArrayList<Map<String, Object>>();
        for (var entry : entries) {
            var row = new LinkedHashMap<String, Object>(entry);
            row.put("origin", session.origin);
            row.put("branchId", session.branchId);
            row.put("erpRunBranchId", System.getProperty("erp.active.owned.branch", ""));
            row.put("marker", marker);
            rows.add(row);
        }
        TestSupport.FixtureJournals.write(journal, rows);
    }

    private Map<String, Object> intent(String endpoint, String name) throws Exception {
        if (!ENDPOINTS.contains(endpoint) || !name.startsWith(marker))
            throw new IllegalArgumentException("تعريف أو اسم خارج بيانات الحالة");
        var entry = new LinkedHashMap<String, Object>();
        entry.put("endpoint", endpoint);
        entry.put("name", name);
        entry.put("status", "CREATE_INTENT");
        capture.reserve(name);
        entries.add(entry);
        persist();
        return entry;
    }

    String expectMaster(HrMasterScreen screen) throws Exception {
        String name = name("definition");
        intent(screen.endpoint, name);
        return name;
    }

    String expectEmployee() throws Exception {
        String name = name("EMP");
        intent("employees", name);
        return name;
    }

    private Object request(String action, String endpoint, Object id, Map<String, Object> payload) {
        origin();
        if (!ENDPOINTS.contains(endpoint))
            throw new IllegalArgumentException("خدمة تجهيز غير مسموحة");
        var values = new LinkedHashMap<String, Object>();
        if (payload != null) values.putAll(payload);
        if (id != null) values.put("id", id);
        var result = api.call(action, endpoint, values);
        return action.equals("create") ? result.get("id") : result.get("entity");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> list(String endpoint) {
        Object raw = request("get", endpoint, null, null);
        if (!(raw instanceof List<?> values))
            throw new IllegalStateException("قائمة تعريفات HR غير معروفة");
        return values.stream().map(r -> (Map<String, Object>) r).toList();
    }

    Map<String, Object> find(String endpoint, String name) {
        var rows =
                list(endpoint).stream()
                        .filter(
                                r ->
                                        name.equals(r.get("arabicName"))
                                                || name.equals(r.get("englishName")))
                        .toList();
        if (rows.size() > 1)
            throw new IllegalStateException("تكرر اسم بيانات الحالة؛ لن نختار سجلًا عشوائيًا");
        return rows.isEmpty() ? null : rows.getFirst();
    }

    String referenceName(String endpoint, Object id) {
        return list(endpoint).stream()
                .filter(r -> id.toString().equals(Objects.toString(r.get("id"))))
                .map(r -> Objects.toString(r.get("arabicName")))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("تعريف تجهيز الموظف غير موجود"));
    }

    private Record create(String endpoint, String name, Map<String, Object> payload)
            throws Exception {
        var entry = intent(endpoint, name);
        if (!name.equals(payload.get("arabicName")))
            throw new IllegalArgumentException("اسم التجهيز لا يطابق سجله");
        Object response = request("create", endpoint, null, payload);
        if (response instanceof Number id) entry.put("id", id);
        persist();
        var saved =
                new org.openqa.selenium.support.ui.WebDriverWait(
                                driver, java.time.Duration.ofSeconds(10))
                        .until(d -> find(endpoint, name));
        if (saved == null) throw new IllegalStateException("الخدمة لم تؤكد إنشاء بيانات الحالة");
        if (entry.get("id") != null
                && !entry.get("id").toString().equals(saved.get("id").toString()))
            throw new IllegalStateException("اختلف معرف السجل المنشأ");
        entry.put("id", saved.get("id"));
        entry.put("status", "CREATED");
        persist();
        if (endpoint.equals("employees")) capture.employee(saved.get("id"));
        return new Record(endpoint, name, saved);
    }

    Record master(HrMasterScreen screen) throws Exception {
        return master(screen, Map.of());
    }

    Record master(HrMasterScreen screen, Map<String, Object> fields) throws Exception {
        String name = name("definition-" + entries.size());
        var payload = new LinkedHashMap<String, Object>(fields);
        payload.put("arabicName", name);
        payload.put("englishName", name + "-en");
        return create(screen.endpoint, name, payload);
    }

    Map<String, String> employeeReferenceNames(Map<String, Object> fields) {
        var names = new LinkedHashMap<String, String>();
        for (var entry : EMPLOYEE_REFERENCES.entrySet())
            names.put(
                    entry.getKey(),
                    referenceName(entry.getValue().endpoint, fields.get(entry.getKey() + "Id")));
        return names;
    }

    Map<String, Object> employeeFields() throws Exception {
        var payload = HrEmployeeDefaults.fields(session.branchId);
        for (var entry : EMPLOYEE_REFERENCES.entrySet()) {
            String key = entry.getKey() + "Id";
            if (!employeeReferences.containsKey(key)) {
                String reference =
                        marker
                                + "-reference-"
                                + entry.getValue().name().toLowerCase(java.util.Locale.ROOT);
                var saved =
                        create(
                                entry.getValue().endpoint,
                                reference,
                                Map.of("arabicName", reference, "englishName", reference + "-en"));
                entries.getLast().put("stable", true);
                persist();
                employeeReferences.put(key, saved.id());
            }
            payload.put(key, employeeReferences.get(key));
        }
        return payload;
    }

    Record employee() throws Exception {
        var payload = employeeFields();
        String name = name("EMP-" + entries.size());
        payload.put("arabicName", name);
        payload.put("englishName", name + "-en");
        return create("employees", name, payload);
    }

    Record createdEmployee(String name) {
        if (entries.stream()
                .noneMatch(
                        e -> e.get("endpoint").equals("employees") && name.equals(e.get("name"))))
            throw new IllegalStateException("موظف الواجهة غير محجوز لبيانات الحالة");
        var saved = find("employees", name);
        if (saved == null) throw new IllegalStateException("الموظف المطلوب لم يحفظ");
        capture.employee(saved.get("id"));
        return new Record("employees", name, new HrEmployeePage(driver).readId(saved.get("id")));
    }

    void renamed(Record record, String newName) throws Exception {
        if (!newName.startsWith(marker))
            throw new IllegalArgumentException("الاسم المعدل ليس من بيانات الحالة");
        for (var entry : entries)
            if (record.name().equals(entry.get("name"))) entry.put("updatedName", newName);
        capture.reserve(newName);
        persist();
    }

    void closeScenario() throws Exception {
        close(false);
    }

    void attachCaseEvidence() {
        io.qameta.allure.Allure.addAttachment(
                "بيانات التجربة ونتائج الحفظ",
                "application/json",
                org.json.simple.JSONValue.toJSONString(capture.evidence()),
                ".json");
    }

    @Override
    public void close() throws Exception {
        close(true);
    }

    private void close(boolean includeStable) throws Exception {
        origin();
        capture.awaitSettled();
        for (var save : capture.completed()) {
            if (!(save.get("values") instanceof Map<?, ?> values) || save.get("id") == null)
                continue;
            for (var entry : entries)
                if (entry.get("endpoint").equals(save.get("endpoint"))
                        && java.util.stream.Stream.of(entry.get("name"), entry.get("updatedName"))
                                .filter(Objects::nonNull)
                                .anyMatch(
                                        name ->
                                                name.equals(values.get("arabicName"))
                                                        || name.equals(
                                                                values.get("englishName")))) {
                    if (entry.get("id") != null
                            && !entry.get("id").toString().equals(save.get("id").toString()))
                        throw new IllegalStateException("تغير معرف سجل HR المحجوز للحالة");
                    entry.put("id", save.get("id"));
                }
        }
        persist();
        if (TestSupport.RunCleanupPolicy.retainOwnedFixtures()) {
            // Keep the same owners so later scenarios append to the same class journals.
            if (payrolls != null) payrolls.close();
            if (movements != null) movements.close();
            return;
        }
        if (payrolls != null) {
            payrolls.close();
            payrolls = null;
        }
        if (movements != null) {
            movements.close();
            movements = null;
        }
        var reversed = new ArrayList<>(entries);
        Collections.reverse(reversed);
        reversed.sort(
                Comparator.comparingInt(
                        e ->
                                "employees".equalsIgnoreCase(Objects.toString(e.get("endpoint")))
                                        ? 0
                                        : 1));
        for (var entry : reversed) {
            if ("DELETED".equals(entry.get("status"))
                    || (!includeStable && Boolean.TRUE.equals(entry.get("stable")))) continue;
            String endpoint = entry.get("endpoint").toString(), name = entry.get("name").toString();
            var record = find(endpoint, name);
            if (record == null && entry.get("updatedName") instanceof String updated)
                record = find(endpoint, updated);
            if (record != null) {
                Object id = record.get("id");
                if (entry.get("id") != null && !entry.get("id").toString().equals(id.toString()))
                    throw new IllegalStateException("تغير معرف سجل HR؛ نحتفظ بسجل الاسترجاع");
                if (endpoint.equals("employees") && HrRecoveryGuard.hasPendingMovement(id))
                    throw new IllegalStateException(
                            "للموظف حركة لم يتأكد تنظيفها؛ لن نحذف الموظف أو تعريفاته");
                String actualName = name;
                if (!name.equals(record.get("arabicName"))
                        && !name.equals(record.get("englishName"))) {
                    if (!(entry.get("updatedName") instanceof String updated)
                            || (!updated.equals(record.get("arabicName"))
                                    && !updated.equals(record.get("englishName"))))
                        throw new IllegalStateException("تغيرت علامة ملكية سجل HR؛ لن ننظفه");
                    actualName = entry.get("updatedName").toString();
                }
                var owned = new Record(endpoint, actualName, record);
                var reader =
                        new TestSupport.FixtureRecordReader(
                                (url, values) -> api.call("get", url, values), Set.of());
                TestSupport.FixtureRecordDeletion.delete(
                        owned,
                        reader::read,
                        (identity, stored) ->
                                identity.id().toString().equals(Objects.toString(stored.get("id")))
                                        && TestSupport.FixtureOwnership.owns(
                                                marker, Set.of(), identity, stored, List.of()),
                        identity ->
                                api.call(
                                        "delete",
                                        identity.endpoint(),
                                        Map.of("id", identity.id())));
            }
            entry.put("status", "DELETED");
            persist();
        }
        entries.removeIf(e -> "DELETED".equals(e.get("status")));
        var names =
                entries.stream()
                        .flatMap(
                                e ->
                                        java.util.stream.Stream.of(
                                                e.get("name"), e.get("updatedName")))
                        .filter(Objects::nonNull)
                        .map(Object::toString)
                        .distinct()
                        .toList();
        var employees =
                entries.stream()
                        .filter(e -> e.get("endpoint").equals("employees") && e.get("id") != null)
                        .map(e -> e.get("id"))
                        .toList();
        capture.retain(names, employees);
        if (entries.isEmpty()) Files.deleteIfExists(journal);
        else persist();
    }
}

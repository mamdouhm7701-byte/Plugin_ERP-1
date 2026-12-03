/* شرح الملف: إدارة بيانات تجربة المخازن: تتبع المخزن والأصناف وحركاتها المملوكة، واسترجاع المحاولات غير المحسومة قبل تنظيفها بالترتيب الآمن.
 */
package StoreTest;

import static StoreTest.StoreFixtureEndpoints.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

final class StoreTestData implements AutoCloseable {
    record Record(String endpoint, Object id, String name, Map<String, Object> values)
            implements TestSupport.OwnedFixtureRecord {}

    private final WebDriver driver;
    private final StoreFixtureApi api;
    final TestSupport.FixtureAccountPool accounts = new TestSupport.FixtureAccountPool();
    private final StoreFixtureDefinitions definitions = new StoreFixtureDefinitions(this);
    private final String origin;
    private final Object sessionBranchId;
    private final String suffix;
    final String prefix;
    private final List<Record> created = new ArrayList<>();
    private final Map<String, Record> fixtures = new LinkedHashMap<>();
    private static final String BRANCH_STORE_LINK = "StoreBranchStoreMembership";
    private final List<Map<String, Object>> uncertainDocuments = new ArrayList<>();
    private final TestSupport.OwnedFixtureState<Record> state;
    final CostOwnedReferences costReferences;
    StoreTestData(WebDriver driver) {
        this(driver, UUID.randomUUID().toString().substring(0, 12), "QA-ST-");
    }
    StoreTestData(WebDriver driver, String suffix, String prefix) {
        if (!java.util.Set.of("QA-ST-", "COST_V2_TEST-").contains(prefix))
            throw new IllegalArgumentException("Unsupported warehouse fixture prefix");
        this.prefix = prefix;
        this.suffix = suffix;
        this.driver = driver;
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                Plugin_ERP.Util.VueComponentAccess.execute(
                                        d,
                                        "return"
                                                + " Boolean(erpVue.root()?.$store?.getters['app/currentBranch']?.id)"));
        Object currentOrigin =
                Plugin_ERP.Util.VueComponentAccess.execute(driver, "return location.origin");
        origin = currentOrigin instanceof String value ? value : "offline";
        sessionBranchId =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver, "return erpVue.root().$store.getters['app/currentBranch'].id");
        api = new StoreFixtureApi(driver, origin, sessionBranchId);
        costReferences = new CostOwnedReferences(java.nio.file.Path.of("target"), suffix, origin, sessionBranchId);
        state =
                new TestSupport.OwnedFixtureState<>(
                        new TestSupport.FixtureRecoveryJournal.Location(
                                java.nio.file.Path.of("target"),
                                "store",
                                suffix,
                                origin,
                                sessionBranchId,
                                prefix),
                        created,
                        uncertainDocuments,
                        Record::new,
                        MOVEMENTS,
                        MASTERS,
                        TestSupport.FixtureAttemptCapture.Policy.WAREHOUSE_MOVEMENTS);
    }
    /** Resume only an explicitly chosen journal, in its original tenant and branch. */
    @SuppressWarnings("unchecked")
    static StoreTestData resume(WebDriver driver, String suffix) throws java.io.IOException {
        return resume(driver, suffix, "QA-ST-");
    }
    static StoreTestData resume(WebDriver driver, String suffix, String prefix) throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid warehouse journal ID");
        StoreTestData data = new StoreTestData(driver, suffix, prefix);
        data.state.resume();
        return data;
    }
    private int scenarioSequence;
    private String scenarioScope = "";

    /** Stable references belong to this page; mutable/searchable records belong to the case. */
    void beginScenario() {
        recoverUncertainDocuments();
        scenarioScope = "case-" + (++scenarioSequence) + "-";
    }

    String fixtureKey(String key) {
        return key.startsWith("unit-")
                        || key.equals("category-main")
                        || TestSupport.FixtureReferenceReuse.sharedCategory(key)
                        || key.startsWith("store-")
                        || key.startsWith("account-main-pool-")
                        || key.startsWith("account-main-store-")
                        || key.startsWith("account-sub-store-")
                ? key
                : scenarioScope + key;
    }

    static Map<String, Object> fields(Object... pairs) {
        return TestSupport.FixtureFields.of(pairs);
    }

    Record account(String key) {
        return definitions.account(key);
    }

    Record unit(int index) {
        return definitions.unit(index);
    }

    Record mainCategory() {
        return definitions.mainCategory();
    }

    Record category() {
        return definitions.category();
    }

    private StoreBranchStores branchStores() {
        return new StoreBranchStores(this, driver, created, fixtures, this::journal);
    }

    Record store(int index) {
        var borrowed = TestSupport.WorkerStoreRuntime.borrow(driver, index);
        if (borrowed != null)
            return new Record("Stores", borrowed.id(), borrowed.name(), borrowed.values());
        return branchStores().store(index);
    }

    private Map<String, Object> branchFor(Record link) {
        return branchStores().branchFor(link);
    }

    private boolean containsStore(Map<String, Object> branch, Object storeId) {
        return branchStores().containsStore(branch, storeId);
    }

    private void changeBranchStore(Record link, boolean add) {
        branchStores().changeBranchStore(link, add);
    }

    Map<String, Object> itemValues() {
        return definitions.itemValues();
    }

    Record item(int index) {
        return definitions.item(index);
    }

    Record inventoryItem(int index) {
        return definitions.inventoryItem(index);
    }

    Record manufactured() {
        return definitions.manufactured();
    }

    Record manufactured(int index) {
        return definitions.manufactured(index);
    }

    Record agent() {
        return definitions.agent();
    }

    Record agent(boolean purchase) {
        return definitions.agent(purchase);
    }

    Record destination() {
        return definitions.destination();
    }

    Record supplier() {
        return definitions.supplier();
    }

    Record customer() {
        return definitions.customer();
    }

    Object balance(Record item, int index) {
        return TestSupport.FixtureStockBalance.read(read(item), () -> store(index).id());
    }

    /** A stocktaking close may reload the application; wait only for the original session. */
    void awaitOriginalSession() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d -> {
                            Object location =
                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                            d, "return location.origin");
                            String actualOrigin =
                                    location instanceof String value ? value : "offline";
                            Object branch =
                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                            d,
                                            "return"
                                                    + " erpVue.root()?.$store?.getters['app/currentBranch']?.id");
                            if (!origin.equals(actualOrigin)
                                    || (branch != null && !sessionBranchId.equals(branch)))
                                throw new AssertionError(
                                        "Warehouse fixture origin or branch changed; refusing"
                                                + " access");
                            return sessionBranchId.equals(branch);
                        });
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> lookup(String endpoint) {
        return (Map<String, Object>) call("get", endpoint, fields()).get("entity");
    }

    void recoverAttemptedItems(List<Map<String, Object>> attempts) {
        TestSupport.PartialItemRecovery.recover(
                attempts,
                new TestSupport.PartialItemRecovery.Access<Record>(
                        prefix,
                        created,
                        (url, query) -> call("get", url, query),
                        Record::new,
                        this::read,
                        record -> {
                            created.add(record);
                            journal();
                        }));
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> read(Record record) {
        if (record.endpoint().equals(BRANCH_STORE_LINK)) {
            return branchStores().readMembership(record);
        }
        return new TestSupport.FixtureRecordReader(
                        (url, query) -> call("get", url, query), java.util.Set.of("Customers"))
                .read(record);
    }

    Record fixture(String key, String endpoint, Map<String, Object> values) {
        return new StoreFixtureCreation(this, created, fixtures, uncertainDocuments, suffix)
                .create(fixtureKey(key), endpoint, values);
    }

    Map<String, Object> call(String action, String endpoint, Map<String, Object> values) {
        awaitOriginalSession();
        return api.call(action, endpoint, values);
    }

    void track(String endpoint, Object id, String note, Map<String, Object> values) {
        state.track("Refusing unrelated warehouse record", endpoint, id, note, values);
    }

    void journal() {
        state.persistRecords();
    }

    /** Closed stocktaking and its generated adjustments retain their owned references for audit. */
    void preserveInventoryAuditHistory() {
        var current = new TestSupport.FixtureSession(driver);
        if (!origin.equals(current.origin)
                || !java.util.Objects.equals(sessionBranchId, current.branchId))
            throw new AssertionError("Inventory audit belongs to another tenant or branch");
        recoverUncertainDocuments();
        var rows =
                created.stream()
                        .map(
                                r ->
                                        fields(
                                                "origin",
                                                origin,
                                                "branchId",
                                                sessionBranchId,
                                                "endpoint",
                                                r.endpoint(),
                                                "id",
                                                r.id(),
                                                "name",
                                                r.name(),
                                                "values",
                                                r.values()))
                        .toList();
        TestSupport.FixtureJournals.write(
                java.nio.file.Path.of("target", "inventory-audit-masters", suffix + ".json"), rows);
        created.clear();
        fixtures.clear();
        journal();
    }

    boolean owns(Record record, Map<String, Object> stored) {
        var references = new ArrayList<Record>(created);
        if (prefix.equals("COST_V2_TEST-") && record.endpoint().equals("ManufacturingOrders"))
            references.addAll(costReferences.verified(this::read));
        return TestSupport.FixtureOwnership.owns(prefix, MOVEMENTS, record, stored, references);
    }
    @SuppressWarnings("unchecked")
    void rememberAttempts(
            List<Map<String, Object>> attempts, List<Map<String, Object>> saves, String marker) {
        state.capture().remember(attempts, saves, marker);
    }

    void journalAttempts() {
        state.persistAttempts();
    }

    Map<String, Object> rememberFixtureAttempt(
            String endpoint, String name, Map<String, Object> values) {
        return state.capture().rememberMaster(endpoint, name, values);
    }

    @SuppressWarnings("unchecked")
    private void recoverFixtureAttempt(Map<String, Object> attempt) {
        String endpoint = (String) attempt.get("endpoint"), name = (String) attempt.get("name");
        Map<String, Object> values = (Map<String, Object>) attempt.get("values");
        var recovered =
                TestSupport.FixtureMasterRecovery.find(
                        attempt,
                        new TestSupport.FixtureMasterRecovery.Access<Record>(
                                prefix,
                                MASTERS,
                                sessionBranchId,
                                (url, query) -> call("get", url, query),
                                Record::new,
                                this::read,
                                this::owns,
                                false));
        if (recovered.isPresent()) {
            Record found = recovered.orElseThrow();
            track(endpoint, found.id(), name, values);
            if (endpoint.equals("Stores")) {
                Record link =
                        new Record(
                                BRANCH_STORE_LINK,
                                found.id(),
                                name,
                                fields("branchId", sessionBranchId, "storeId", found.id()));
                if (containsStore(branchFor(link), found.id()))
                    track(BRANCH_STORE_LINK, found.id(), name, link.values());
            }
        }
        uncertainDocuments.remove(attempt);
        journalAttempts();
    }

    private void recoverUncertainDocuments() {
        var movements =
                new StoreMovementRecovery(this, created, (url, values) -> call("get", url, values));
        for (var attempt : new ArrayList<>(uncertainDocuments)) {
            if (Boolean.TRUE.equals(attempt.get("factory"))) {
                recoverFixtureAttempt(attempt);
                continue;
            }
            movements.recover(attempt);
            uncertainDocuments.remove(attempt);
            journalAttempts();
        }
    }

    private void deleteRecord(Record record) {
        if (record.endpoint().equals(BRANCH_STORE_LINK)
                && read(
                                new Record(
                                        "Stores",
                                        record.values().get("storeId"),
                                        record.name(),
                                        fields()))
                        == null) {
            // The owned store may already be gone; remove only its journaled membership ID.
            changeBranchStore(record, false);
            return;
        }
        TestSupport.FixtureRecordDeletion.delete(
                record,
                this::read,
                this::owns,
                owned -> {
                    if (owned.endpoint().equals(BRANCH_STORE_LINK)) changeBranchStore(owned, false);
                    else call("delete", owned.endpoint(), fields("id", owned.id()));
                });
    }

    @Override
    public void close() {
        recoverUncertainDocuments();
        TestSupport.FixtureCleanup.run(
                created,
                fixtures,
                new ArrayList<>(created.reversed()),
                this::deleteRecord,
                this::journal);
    }
}

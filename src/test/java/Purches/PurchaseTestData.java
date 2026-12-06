/* شرح الملف: إدارة بيانات تجربة الشراء: ربط المورد والفاتورة بسجلات التجربة، وتتبع المحاولات غير المحسومة، ثم حذف البيانات المملوكة بعد الحركات التابعة.
 */
package Purches;

import static Purches.PurchaseFixtureEndpoints.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

final class PurchaseTestData implements AutoCloseable {
    record Record(String endpoint, Object id, String name, Map<String, Object> values)
            implements TestSupport.OwnedFixtureRecord {}

    private final WebDriver driver;
    private final PurchaseFixtureApi api;
    final TestSupport.FixtureAccountPool accounts = new TestSupport.FixtureAccountPool();
    private final PurchaseFixtureDefinitions definitions = new PurchaseFixtureDefinitions(this);
    private final String origin;
    private final Object sessionBranchId;
    private final String suffix;
    final String prefix;
    private final List<Record> created = new ArrayList<>();
    private final Map<String, Record> fixtures = new LinkedHashMap<>();
    private static final String BRANCH_STORE_LINK = "PurchaseBranchStoreMembership";
    private final List<Map<String, Object>> uncertainDocuments = new ArrayList<>();
    private final TestSupport.OwnedFixtureState<Record> state;
    private int scenarioSequence;
    private String scenarioScope = "";

    /** Share page prerequisites, while every case keeps independent business entities. */
    void beginScenario() {
        awaitContext();
        recoverUncertainDocuments();
        scenarioScope = "case-" + (++scenarioSequence) + "-";
    }

    private void awaitContext() {
        new TestSupport.FixtureContextGuard(driver, origin, sessionBranchId).verify();
    }

    private final PurchaseDatasetScope dataset = new PurchaseDatasetScope(this, created);

    void withFilterFixtures(String group, Runnable action) {
        dataset.withFilterFixtures(group, action);
    }

    static boolean usesClassBrowsePair() {
        return PurchaseDatasetScope.usesClassBrowsePair();
    }

    void withBrowsePairFixtures(Runnable action) {
        dataset.withBrowsePairFixtures(action);
    }

    void verifyBrowsePair(Record a, Record b) {
        dataset.verifyBrowsePair(a, b);
    }

    String fixtureKey(String key) {
        boolean shared =
                key.startsWith("store-")
                        || key.startsWith("unit-")
                        || key.equals("category-main")
                        || TestSupport.FixtureReferenceReuse.sharedCategory(key)
                        || key.startsWith("agent-")
                        || key.startsWith("account-main-pool-")
                        || key.startsWith("account-main-store-")
                        || key.startsWith("account-sub-store-");
        return shared ? key : fixtureScope() + key;
    }

    private String fixtureScope() {
        return dataset.filterDatasetScope != null
                ? dataset.filterDatasetScope
                : dataset.browsePairScope ? "class-browse-pair-" : scenarioScope;
    }

    PurchaseTestData(WebDriver driver) {
        this(driver, UUID.randomUUID().toString().substring(0, 12));
    }

    private PurchaseTestData(WebDriver driver, String suffix) {
        this(driver, suffix, "QA-PU-");
    }

    PurchaseTestData(WebDriver driver, String suffix, String prefix) {
        if (!java.util.Set.of("QA-PU-", "COST_V2_TEST-").contains(prefix))
            throw new IllegalArgumentException("Unsupported owned fixture prefix");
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
        api = new PurchaseFixtureApi(driver, origin, sessionBranchId, this::awaitContext);
        state =
                new TestSupport.OwnedFixtureState<>(
                        new TestSupport.FixtureRecoveryJournal.Location(
                                java.nio.file.Path.of("target"),
                                "purchase",
                                suffix,
                                origin,
                                sessionBranchId,
                                prefix),
                        created,
                        uncertainDocuments,
                        Record::new,
                        MOVEMENTS,
                        MASTERS,
                        TestSupport.FixtureAttemptCapture.Policy.SCENARIO_MOVEMENTS);
    }

    /** Resume only an explicitly chosen journal, in its original tenant and branch. */
    @SuppressWarnings("unchecked")
    static PurchaseTestData resume(WebDriver driver, String suffix) throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid sales journal ID");
        return resume(driver, suffix, "QA-PU-");
    }

    static PurchaseTestData resume(WebDriver driver, String suffix, String prefix)
            throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid purchase journal ID");
        PurchaseTestData data = new PurchaseTestData(driver, suffix, prefix);
        data.state.resume();
        return data;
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

    PurchaseBranchStores branchStores() {
        return new PurchaseBranchStores(this, driver, created, fixtures, this::journal);
    }

    Record store(int index) {
        var borrowed = TestSupport.WorkerStoreRuntime.borrow(driver, index);
        if (borrowed != null)
            return new Record("Stores", borrowed.id(), borrowed.name(), borrowed.values());
        return branchStores().store(index);
    }

    void reuseRecoveredStore(int index, Record store) {
        awaitContext();
        if (index < 1
                || !store.endpoint().equals("Stores")
                || created.stream()
                        .noneMatch(r -> r.endpoint().equals("Stores") && r.id().equals(store.id()))
                || !owns(store, read(store)))
            throw new IllegalArgumentException("Recovered store ownership could not be verified");
        fixtures.put("store-" + index, store);
    }

    Map<String, Object> itemValues() {
        return definitions.itemValues();
    }

    Record item(int index) {
        return definitions.item(index);
    }

    Record seededItem() {
        return dataset.filterDatasetScope == null ? item(1) : definitions.stockedItem(1, false);
    }

    Record agent() {
        return definitions.agent();
    }

    Record otherSalesAgent() {
        return definitions.otherSalesAgent();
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

    Record customer(int allowedDiscount) {
        return definitions.customer(allowedDiscount);
    }

    Object balance(Record item, int index) {
        return TestSupport.FixtureStockBalance.read(read(item), () -> store(index).id());
    }

    Map<String, Object> rememberSeedAttempt(
            String endpoint, String name, Map<String, Object> values) {
        return state.capture().rememberSeed(endpoint, name, values);
    }

    Record bank() {
        return definitions.bank();
    }

    Record payment() {
        return definitions.payment();
    }

    Record safe() {
        return definitions.safe();
    }

    Record discountType() {
        return definitions.discountType();
    }

    Record priceList() {
        return definitions.priceList();
    }

    Record seedPurchase(int index, String type, String date, String quantity, String paid) {
        return seedPurchase(index, type, date, quantity, paid, agent());
    }

    Record seedPurchase(
            int index, String type, String date, String quantity, String paid, Record salesAgent) {
        return new PurchaseSeedInvoices(this)
                .create(
                        index,
                        type,
                        date,
                        quantity,
                        paid,
                        salesAgent,
                        "REF-" + fixtureScope() + index + "-" + suffix);
    }

    void deleteOwned(Record record) {
        deleteRecord(record);
    }

    /**
     * Clear this owner's movements before a shared owned item/master is removed by its creator.
     * Keep the original journal entries until normal close verifies their absence and clears them.
     */
    void deleteOwnedMovements() {
        recoverUncertainDocuments();
        for (var record : new ArrayList<>(created.reversed()))
            if (MOVEMENTS.contains(record.endpoint())) deleteRecord(record);
    }

    List<Map<String, Object>> ownedSupplierPayments(Object supplierId) {
        return new PurchaseSupplierPayments(this, created, (url, query) -> call("get", url, query))
                .find(supplierId);
    }

    java.util.Set<String> documentIdentities() {
        return created.stream()
                .filter(r -> MOVEMENTS.contains(r.endpoint()))
                .map(r -> r.endpoint() + "/" + r.id())
                .collect(java.util.stream.Collectors.toSet());
    }

    void verifyNoNewDocuments(java.util.Set<String> before) {
        recoverUncertainDocuments();
        var added = new java.util.HashSet<>(documentIdentities());
        added.removeAll(before);
        if (!added.isEmpty())
            throw new AssertionError("Invalid sales document committed: " + added);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> lookup(String endpoint) {
        return (Map<String, Object>) call("get", endpoint, fields()).get("entity");
    }

    void recoverAttemptedItems(List<Map<String, Object>> attempts) {
        recovery().recoverAttemptedItems(attempts);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> read(Record record) {
        if (record.endpoint().equals(BRANCH_STORE_LINK))
            return branchStores().readMembership(record);
        return new TestSupport.FixtureRecordReader(
                        (url, query) -> call("get", url, query),
                        java.util.Set.of("Customers", "Suppliers"))
                .read(record);
    }

    Record fixture(String key, String endpoint, Map<String, Object> values) {
        return new PurchaseFixtureCreation(this, created, fixtures, uncertainDocuments, suffix)
                .create(fixtureKey(key), endpoint, values);
    }

    Map<String, Object> call(String action, String endpoint, Map<String, Object> values) {
        return api.call(action, endpoint, values);
    }

    void track(String endpoint, Object id, String note, Map<String, Object> values) {
        state.track("Refusing unrelated sales record", endpoint, id, note, values);
    }

    void journal() {
        state.persistRecords();
    }

    boolean owns(Record record, Map<String, Object> stored) {
        return TestSupport.FixtureOwnership.owns(prefix, MOVEMENTS, record, stored, created);
    }

    @SuppressWarnings("unchecked")
    void rememberAttempts(
            List<Map<String, Object>> attempts, List<Map<String, Object>> saves, String marker) {
        state.capture().remember(attempts, saves, marker);
    }

    void trackCreatedInvoice(String endpoint, Object id, String name, Map<String, Object> values) {
        recovery().trackCreatedInvoice(endpoint, id, name, values);
    }

    List<TestSupport.InvoiceCreationGuard.Candidate> findInvoiceByReference(
            Map<String, Object> attempt) {
        return recovery().findInvoiceByReference(attempt);
    }

    Map<String, Object> resolveInvoiceAttempt(Map<String, Object> attempt) {
        return recovery().resolveInvoiceAttempt(attempt);
    }

    void journalAttempts() {
        state.persistAttempts();
    }

    Map<String, Object> rememberFixtureAttempt(
            String endpoint, String name, Map<String, Object> values) {
        return state.capture().rememberMaster(endpoint, name, values);
    }

    void recoverUncertainDocuments() {
        recovery().recoverUncertainDocuments();
    }

    private void deleteRecord(Record record) {
        recovery().deleteRecord(record);
    }

    private PurchasePendingRecovery recovery() {
        return new PurchasePendingRecovery(
                this, driver, created, uncertainDocuments, sessionBranchId);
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

/* شرح الملف: إدارة بيانات تجربة البيع: إنشاء سجلات مستقلة لكل حالة، تتبع ما حُفظ، ثم استرجاع الطلبات غير المحسومة وتنظيف السجلات المملوكة فقط.
 */
package Invoice;

import static Invoice.SalesFixtureEndpoints.*;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class SalesTestData implements AutoCloseable {
    record Record(String endpoint, Object id, String name, Map<String, Object> values)
            implements TestSupport.OwnedFixtureRecord {}

    private final WebDriver driver;
    private final SalesFixtureApi api;
    final TestSupport.FixtureAccountPool accounts = new TestSupport.FixtureAccountPool();
    private final SalesFixtureDefinitions definitions = new SalesFixtureDefinitions(this);
    private final String origin;
    private final Object sessionBranchId;
    private final String suffix;
    final String prefix;
    private final List<Record> created = new ArrayList<>();
    private final Map<String, Record> fixtures = new LinkedHashMap<>();
    private static final String BRANCH_STORE_LINK = "SalesBranchStoreMembership";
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

    private String classDatasetScope;
    private String browseTestClass = "", browseTestMethod = "";

    void browsePairContext(String testClass, String method) {
        browseTestClass = testClass;
        browseTestMethod = method;
    }

    boolean sharesBrowsePair() {
        return Plugin_ERP.Util.FixtureSharingSettings.sharedSalesBrowse(
                browseTestClass, browseTestMethod);
    }

    private final TestSupport.ReadOnlyInvoiceSnapshot browseSnapshot =
            new TestSupport.ReadOnlyInvoiceSnapshot();

    static boolean usesClassPaginationDataset() {
        return "class"
                .equals(
                        System.getProperty(
                                "fixture.pagination.scope",
                                System.getProperty("fixture.dataset.scope", "case")));
    }

    <T> T paginationFixtures(java.util.function.Supplier<T> fixtures) {
        return withDatasetScope(
                usesClassPaginationDataset() ? "class-pagination-" : null, fixtures);
    }

    <T> T classDatasetFixtures(String dataset, java.util.function.Supplier<T> fixtures) {
        return withDatasetScope(
                (dataset.equals("browse-pair")
                                ? sharesBrowsePair()
                                : "class"
                                        .equals(
                                                System.getProperty(
                                                        "fixture.dataset.scope", "case")))
                        ? "class-" + dataset + "-"
                        : null,
                fixtures);
    }

    private <T> T withDatasetScope(String scope, java.util.function.Supplier<T> fixtures) {
        String previous = classDatasetScope;
        classDatasetScope = scope;
        try {
            return fixtures.get();
        } finally {
            classDatasetScope = previous;
        }
    }

    void verifyDatasetInvoices(Record customer, Set<Object> expected) {
        String dealerId =
                java.net.URLEncoder.encode(
                        customer.id().toString(), java.nio.charset.StandardCharsets.UTF_8);
        Object entity =
                call(
                                "get",
                                "SalesTransactions?pageNumber=1&pageSize=50&dealerId=" + dealerId,
                                fields())
                        .get("entity");
        if (!(entity instanceof Map<?, ?> result)
                || !(result.get("totalRecords") instanceof Number total)
                || !(result.get("pageData") instanceof List<?> rows)
                || total.intValue() != expected.size()
                || rows.size() != expected.size())
            throw new AssertionError("Unexpected dataset invoice count");
        var actual = new HashSet<Object>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row) || !actual.add(row.get("id")))
                throw new AssertionError("Duplicate or invalid dataset invoice");
        }
        if (!actual.equals(expected)) throw new AssertionError("Unexpected dataset invoice IDs");
        if ("class-browse-pair-".equals(classDatasetScope)) {
            for (Object id : expected) {
                var record =
                        created.stream()
                                .filter(
                                        value ->
                                                value.id().equals(id)
                                                        && value.endpoint()
                                                                .equals("ItemTransactions-Sales"))
                                .findFirst()
                                .orElseThrow(
                                        () ->
                                                new AssertionError(
                                                        "dataset تلوّث: فاتورة غير مملوكة"));
                browseSnapshot.verify(id, read(record), customer.id());
            }
        }
    }

    String fixtureKey(String key) {
        boolean shared =
                key.startsWith("store-")
                        || key.startsWith("unit-")
                        || key.equals("category-main")
                        || TestSupport.FixtureReferenceReuse.sharedCategory(key)
                        || key.startsWith("account-main-pool-")
                        || key.startsWith("account-main-store-")
                        || key.startsWith("account-sub-store-");
        return shared ? key : (classDatasetScope == null ? scenarioScope : classDatasetScope) + key;
    }

    SalesTestData(WebDriver driver) {
        this(driver, UUID.randomUUID().toString().substring(0, 12));
    }

    private SalesTestData(WebDriver driver, String suffix) {
        this(driver, suffix, "sales");
    }

    SalesTestData(WebDriver driver, String suffix, String folder) {
        this(driver, suffix, folder, "QA-SL-");
    }

    SalesTestData(WebDriver driver, String suffix, String folder, String prefix) {
        if (!java.util.Set.of("QA-SL-", "COST_V2_TEST-").contains(prefix))
            throw new IllegalArgumentException("Unsupported owned sales prefix");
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
        api = new SalesFixtureApi(driver, origin, sessionBranchId, this::awaitContext);
        state =
                new TestSupport.OwnedFixtureState<>(
                        new TestSupport.FixtureRecoveryJournal.Location(
                                java.nio.file.Path.of("target"),
                                folder,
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
    static SalesTestData resume(WebDriver driver, String suffix) throws java.io.IOException {
        return resume(driver, suffix, "sales");
    }

    static SalesTestData resume(WebDriver driver, String suffix, String folder)
            throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid sales journal ID");
        return resume(driver,suffix,folder,"QA-SL-");
    }

    static SalesTestData resume(WebDriver driver, String suffix, String folder, String prefix)
            throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid sales journal ID");
        SalesTestData data = new SalesTestData(driver, suffix, folder, prefix);
        data.state.resume();
        return data;
    }

    static Map<String, Object> fields(Object... pairs) {
        return TestSupport.FixtureFields.of(pairs);
    }

    Record account(String key) {
        return definitions.account(key);
    }

    Record account(String key, String nature, String statementType) {
        return definitions.account(key, nature, statementType);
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

    private SalesBranchStores branchStores() {
        return new SalesBranchStores(this, driver, created, fixtures, this::journal);
    }

    Record store(int index) {
        var borrowed = TestSupport.WorkerStoreRuntime.borrow(driver, index);
        if (borrowed != null)
            return new Record("Stores", borrowed.id(), borrowed.name(), borrowed.values());
        return branchStores().store(index);
    }

    Record provisionStore(int index) {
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

    Record itemInPrimaryStore() {
        return definitions.stockedItem(1, false);
    }

    Record item(int index) {
        return definitions.item(index);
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

    Record seedInvoice(int index, String type, String date, String quantity, String paid) {
        return new SalesSeedInvoices(this).create(index, type, date, quantity, paid, agent());
    }

    Record seedInvoice(
            int index, String type, String date, String quantity, String paid, Record salesAgent) {
        return new SalesSeedInvoices(this).create(index, type, date, quantity, paid, salesAgent);
    }

    void deleteOwned(Record record) {
        deleteRecord(record);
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
        return new SalesFixtureCreation(this, created, fixtures, uncertainDocuments, suffix)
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
        boolean alreadyRecorded =
                created.stream()
                        .anyMatch(
                                record ->
                                        endpoint.equals(record.endpoint())
                                                && id.equals(record.id()));
        if (!alreadyRecorded) track(endpoint, id, name, values);
    }

    List<TestSupport.InvoiceCreationGuard.Candidate> findInvoiceByReference(
            Map<String, Object> attempt) {
        String endpoint = (String) attempt.get("endpoint");
        String name = (String) attempt.get("name");
        var expected = (Map<String, Object>) attempt.get("values");
        try {
            Object timing =
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver,
                            "return window.__invoiceCreateTimings?.[arguments[0]] ||"
                                    + " {available:false};",
                            expected.get("referenceNumber"));
            if (timing != null) attempt.put("browserTiming", timing);
        } catch (RuntimeException timingUnavailable) {
            attempt.put("browserTiming", Map.of("available", false));
        }
        return TestSupport.InvoiceReferenceLookup.find(
                attempt,
                (url, query) -> call("get", url, query),
                id -> read(new Record(endpoint, id, name, expected)),
                stored -> owns(new Record(endpoint, stored.get("id"), name, expected), stored),
                stored -> trackCreatedInvoice(endpoint, stored.get("id"), name, stored));
    }

    Map<String, Object> resolveInvoiceAttempt(Map<String, Object> attempt) {
        return new TestSupport.InvoiceCreationGuard()
                .resolve(
                        attempt,
                        () -> findInvoiceByReference(attempt),
                        stored ->
                                trackCreatedInvoice(
                                        (String) attempt.get("endpoint"),
                                        stored.get("id"),
                                        (String) attempt.get("name"),
                                        stored),
                        this::journalAttempts,
                        false);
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
                                true));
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
                new SalesMovementRecovery(this, created, (url, values) -> call("get", url, values));
        for (var attempt : new ArrayList<>(uncertainDocuments)) {
            if (Boolean.TRUE.equals(attempt.get("factory"))) {
                recoverFixtureAttempt(attempt);
                continue;
            }
            if (TestSupport.InvoiceCreationGuard.manages(attempt)) resolveInvoiceAttempt(attempt);
            else movements.recover(attempt);
            uncertainDocuments.remove(attempt);
            journalAttempts();
        }
    }

    private void deleteRecord(Record record) {
        new SalesRecordDeletion(this, branchStores()).remove(record);
    }

    @Override
    public void close() {
        recoverUncertainDocuments();
        TestSupport.FixtureCleanup.run(
                created,
                fixtures,
                SalesCleanupOrder.records(created),
                this::deleteRecord,
                this::journal);
    }
}

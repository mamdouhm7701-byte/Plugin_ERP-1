/* شرح الملف: يحدد المجموعات المسموح لها بمشاركة مخازن التجهيز ويعزل كل تشغيل وفرع ومسار عن الآخر.
 * فائدته: يبقي التشغيل المعتاد كما هو، ويتيح تحسين المخازن اختياريًا دون مشاركة المتصفحات أو بيانات الحالات.
 */
package TestSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public final class WorkerStoreRuntime {
    private static final Set<String> ELIGIBLE =
            Set.of(
                    "ProductsTest.AddProductsTest",
                    "Invoice.UnderReviewCoverageTest",
                    "Invoice.SalesInvoiceCoverageTest",
                    "Invoice.SelectedBranchSalesPolicyTest",
                    "Purches.PurchaseInvoiceCoverageTest",
                    "StoreTest.TransBetweenStoreTest",
                    "StoreTest.StocktakingCoverageTest");
    private static final Set<String> SETTLEMENT_CLASSES =
            Set.of("Invoice.SalesSettlementEndToEndTest", "Purches.PurchaseSettlementEndToEndTest");
    private static final String ADDITION_PILOT_CLASS = "StoreTest.AdditionOrderTest";
    private static final Set<String> ADDITION_PILOT_METHODS =
            Set.of(
                    ADDITION_PILOT_CLASS + "#AssertAgentRequired",
                    "StoreTest.TransBetweenStoreTest#AssertToStoreRequired");
    private static final ThreadLocal<Lease> ACTIVE = new ThreadLocal<>();
    private static Run current;

    private static final class Run {
        final String id;
        final BranchProfile profile;
        final Path project, output;
        final int cleanupWorkers;
        boolean additionPilot;
        final Map<Long, WorkerStorePool> pools = new ConcurrentHashMap<>();
        final List<WorkerStorePool> scopes = Collections.synchronizedList(new ArrayList<>());

        Run(String id, BranchProfile profile, Path project, Path output, int cleanupWorkers) {
            this.id = id;
            this.profile = profile;
            this.project = project.toAbsolutePath().normalize();
            this.output = output;
            this.cleanupWorkers = cleanupWorkers;
        }
    }

    private WorkerStoreRuntime() {}

    public static synchronized boolean active() {
        return current != null;
    }

    public static boolean workerMode() {
        String mode = Plugin_ERP.Util.PropertyReader.getProperty("fixture.stores.scope");
        mode = mode == null || mode.isBlank() ? "class" : mode.trim();
        if (!Set.of("class", "worker").contains(mode))
            throw new IllegalArgumentException("fixture.stores.scope must be class or worker");
        return mode.equals("worker");
    }

    public static boolean eligible(String type) {
        return ELIGIBLE.contains(type);
    }

    static boolean settlementEligible(String type, int workers) {
        return workers == 1
                && Boolean.getBoolean("fixture.stores.settlementSharing")
                && SETTLEMENT_CLASSES.contains(type);
    }

    public static synchronized void enableAdditionValidationPilot(
            Set<String> methods, int workers) {
        if (current == null
                || current.cleanupWorkers != 1
                || !additionPilotSelection(methods, workers))
            throw new IllegalStateException(
                    "Worker store pilot requires the exact two validation methods and one worker");
        current.additionPilot = true;
    }

    static boolean additionPilotSelection(Set<String> methods, int workers) {
        return workers == 1 && ADDITION_PILOT_METHODS.equals(methods);
    }

    public static synchronized void startRun(
            String id, BranchProfile profile, Path project, Path output) throws Exception {
        startRun(id, profile, project, output, 1);
    }

    public static synchronized void startRun(
            String id, BranchProfile profile, Path project, Path output, int workers)
            throws Exception {
        if (workers < 1 || workers > 6) throw new IllegalArgumentException("Choose 1–6 workers");
        if (!workerMode()) return;
        if (!profile.name().matches("business-[a-f0-9]{16}")) return;
        if (current != null) throw new IllegalStateException("Another worker store run is active");
        verifyOwnedBranch(project, profile);
        current = new Run(id, profile, project, output, workers);
    }

    private static void verifyOwnedBranch(Path project, BranchProfile profile) throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}"))
            throw new IllegalStateException("Worker stores require a run-owned business branch");
        Path registry =
                project.resolve(
                        "config/business-branch-state/" + profile.name().substring(9) + ".json");
        if (!registry.toRealPath().startsWith(project.toRealPath()))
            throw new IllegalStateException("Business registry is outside the workspace");
        var state = new JSONObject(Files.readString(registry));
        if (!profile.name().equals(state.getString("profile"))
                || !profile.expected().origin().equals(state.getString("origin"))
                || !profile.expected().branchId().equals(state.getString("branchId"))
                || !("QA-BUS-" + profile.name().substring(9)).equals(state.getString("owner"))
                || "DELETED".equals(state.optString("status")))
            throw new IllegalStateException("Worker store branch ownership mismatch");
    }

    public static Lease open(WebDriver driver, String type) {
        return open(driver, type, Invoice.WorkerStoreProvider::new);
    }

    static Lease open(
            WebDriver driver,
            String type,
            java.util.function.Function<WebDriver, WorkerStorePool.Access> accessFactory) {
        Run run;
        synchronized (WorkerStoreRuntime.class) {
            run = current;
        }
        if (!workerMode()
                || run == null
                || !(eligible(type)
                        || settlementEligible(type, run.cleanupWorkers)
                        || (run.additionPilot && ADDITION_PILOT_CLASS.equals(type)))) return null;
        if (ACTIVE.get() != null)
            throw new IllegalStateException(
                    "A worker store class is already active on this thread");
        long worker = Thread.currentThread().threadId();
        var scope =
                new WorkerStoreJournal.Scope(
                        run.id,
                        run.profile.expected().origin(),
                        run.profile.expected().branchId(),
                        run.profile.fingerprint(),
                        worker);
        verifyContext(driver, scope);
        var pool = poolFor(run, worker, scope);
        String token = pool.begin(type);
        var lease = new Lease(driver, pool, token, accessFactory.apply(driver));
        try {
            pool.validateForClass(token, lease.access);
            ACTIVE.set(lease);
            return lease;
        } catch (RuntimeException | AssertionError failure) {
            ACTIVE.remove();
            throw failure;
        }
    }

    private static WorkerStorePool poolFor(Run run, long worker, WorkerStoreJournal.Scope scope) {
        synchronized (run) {
            var pool = run.pools.get(worker);
            if (pool == null || pool.retainForNextClass()) {
                pool = new WorkerStorePool(run.project, scope);
                run.pools.put(worker, pool);
                run.scopes.add(pool);
            }
            return pool;
        }
    }

    private static void verifyContext(WebDriver driver, WorkerStoreJournal.Scope scope) {
        var profile =
                BranchProfileScope.currentOrSelected()
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Worker store scope requires its branch profile"));
        var snapshot = FixtureContextSnapshot.read(driver);
        if (!scope.fingerprint().equals(profile.fingerprint())
                || !scope.origin().equals(snapshot.origin())
                || !scope.branchId().equals(snapshot.branchId()))
            throw new IllegalStateException("Worker store session/profile mismatch");
    }

    public static final class Lease implements AutoCloseable {
        private final WebDriver driver;
        private final WorkerStorePool pool;
        private final String token;
        private final WorkerStorePool.Access access;
        private boolean closed;

        private Lease(
                WebDriver driver,
                WorkerStorePool pool,
                String token,
                WorkerStorePool.Access access) {
            this.driver = driver;
            this.pool = pool;
            this.token = token;
            this.access = access;
        }

        @Override
        public void close() {
            if (closed) return;
            if (ACTIVE.get() != this)
                throw new IllegalStateException("Store borrower must close on its owner thread");
            try {
                verifyContext(driver, pool.scope());
                pool.release(token, access);
            } finally {
                ACTIVE.remove();
                closed = true;
            }
        }
    }

    public static WorkerStoreJournal.Store borrow(WebDriver driver, int index) {
        var lease = ACTIVE.get();
        if (lease == null) return null;
        if (lease.driver != driver)
            throw new IllegalStateException("Worker store access uses another class browser");
        Run run;
        synchronized (WorkerStoreRuntime.class) {
            run = current;
        }
        int candidates =
                run == null
                        ? 0
                        : (int)
                                run.pools.values().stream()
                                        .filter(pool -> pool != lease.pool)
                                        .map(WorkerStorePool::availability)
                                        .filter(
                                                state ->
                                                        state.releasedHealthy()
                                                                && state.slots().contains(index))
                                        .count();
        return lease.pool.borrow(lease.token, index, lease.access, candidates);
    }

    public static void register(Path root, String module, String suffix) {
        var lease = ACTIVE.get();
        if (lease == null || WorkerStoreJournal.OWNER.equals(module)) return;
        if (!root.toAbsolutePath().normalize().equals(lease.pool.journal.project.resolve("target")))
            throw new IllegalStateException("Borrower fixture journal root mismatch");
        lease.pool.register(lease.token, module, suffix);
    }

    /** Called before the branch is removed or its profile is switched. */
    public static void finishRun() throws Exception {
        finishRun(pools -> WorkerStoreRecovery.clean(pools, 1));
    }

    public static void preserveRunForRecovery() throws Exception {
        finishRun(pools -> {});
    }

    @FunctionalInterface
    interface Cleanup {
        void clean(List<WorkerStorePool> pools) throws Exception;
    }

    static void finishRun(Cleanup cleanup) throws Exception {
        Run run;
        synchronized (WorkerStoreRuntime.class) {
            run = current;
        }
        if (run == null) return;
        var pools =
                run.scopes.stream()
                        .sorted(Comparator.comparingLong(p -> p.scope().worker()))
                        .toList();
        Throwable original = null;
        try {
            for (var pool : pools) pool.requireReleased();
            var pending = pools.stream().filter(pool -> !pool.journal.slots.isEmpty()).toList();
            if (!pending.isEmpty()) cleanup.clean(pending);
            for (var pool : pools) if (pool.journal.slots.isEmpty()) pool.clean(new EmptyAccess());
        } catch (Exception | AssertionError failure) {
            original = failure;
            throw failure;
        } finally {
            try {
                Files.createDirectories(run.output);
                Files.writeString(
                        run.output.resolve("worker-stores.json"),
                        new JSONObject(
                                        Map.of(
                                                "run",
                                                run.id,
                                                "mode",
                                                "worker",
                                                "poolCount",
                                                pools.size(),
                                                "scopes",
                                                pools.stream()
                                                        .map(WorkerStorePool::metrics)
                                                        .toList()))
                                .toString(2));
            } catch (Exception | AssertionError evidenceFailure) {
                Plugin_ERP.Util.RunPerformance.incomplete(run.output);
                String evidence = System.getProperty("erp.run.evidence.output", "");
                if (!evidence.isBlank())
                    Plugin_ERP.Util.RunPerformance.incomplete(Path.of(evidence));
                if (original != null) original.addSuppressed(evidenceFailure);
                else
                    Plugin_ERP.Bots.LogUtils.warn(
                            "Worker store diagnostics incomplete; cleanup result unchanged");
            } finally {
                synchronized (WorkerStoreRuntime.class) {
                    if (current == run) current = null;
                }
            }
        }
    }

    private static final class EmptyAccess implements WorkerStorePool.Access {
        public WorkerStoreJournal.Store create(String owner) {
            throw new IllegalStateException("No live store access");
        }

        public void verify(WorkerStoreJournal.Store store) {
            throw new IllegalStateException("No live store access");
        }

        public void remove(String owner) {
            throw new IllegalStateException("No live store access");
        }
    }
}

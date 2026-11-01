/* شرح الملف: يحدد المجموعات المسموح لها بمشاركة مخازن التجهيز ويعزل كل تشغيل وفرع ومسار عن الآخر.
 * فائدته: يبقي التشغيل المعتاد كما هو، ويتيح تحسين المخازن اختياريًا دون مشاركة المتصفحات أو بيانات الحالات.
 */
package TestSupport;

import Plugin_ERP.BranchProfiles.*;

import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class WorkerStoreRuntime {
    private static final Set<String> ELIGIBLE =
            Set.of(
                    "ProductsTest.AddProductsTest", "Invoice.UnderReviewCoverageTest",
                    "Invoice.SalesInvoiceCoverageTest", "Purches.PurchaseInvoiceCoverageTest",
                    "StoreTest.TransBetweenStoreTest", "StoreTest.StocktakingCoverageTest");
    private static final ThreadLocal<Lease> ACTIVE = new ThreadLocal<>();
    private static Run current;

    private static final class Run {
        final String id;
        final BranchProfile profile;
        final Path project, output;
        final Map<Long, WorkerStorePool> pools = new ConcurrentHashMap<>();

        Run(String id, BranchProfile profile, Path project, Path output) {
            this.id = id;
            this.profile = profile;
            this.project = project.toAbsolutePath().normalize();
            this.output = output;
        }
    }

    private WorkerStoreRuntime() {}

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

    public static synchronized void startRun(
            String id, BranchProfile profile, Path project, Path output) throws Exception {
        if (!workerMode()) return;
        if (!profile.name().matches("business-[a-f0-9]{16}")) return;
        if (current != null) throw new IllegalStateException("Another worker store run is active");
        verifyOwnedBranch(project, profile);
        current = new Run(id, profile, project, output);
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
        if (!workerMode() || !eligible(type) || run == null) return null;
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
        var pool =
                run.pools.computeIfAbsent(
                        worker, ignored -> new WorkerStorePool(run.project, scope));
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
        return lease.pool.borrow(lease.token, index, lease.access);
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
        finishRun(WorkerStoreRecovery::clean);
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
                run.pools.values().stream()
                        .sorted(Comparator.comparingLong(p -> p.scope().worker()))
                        .toList();
        Throwable original = null;
        try {
            for (var pool : pools) pool.requireReleased();
            if (pools.stream().anyMatch(p -> !p.journal.slots.isEmpty())) cleanup.clean(pools);
            else for (var pool : pools) pool.clean(new EmptyAccess());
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
                                                "scopes",
                                                pools.stream()
                                                        .map(WorkerStorePool::metrics)
                                                        .toList()))
                                .toString(2));
            } catch (Exception | AssertionError evidenceFailure) {
                if (original != null) original.addSuppressed(evidenceFailure);
                else throw evidenceFailure;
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

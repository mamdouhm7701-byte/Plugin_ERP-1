/* شرح الملف: يتيح مخازن التجهيز للمجموعات المؤهلة في مسار واحد بعد التأكد من انتهاء بيانات المجموعة السابقة.
 * فائدته: يقلل تكرار الإنشاء والحذف ويحتفظ بالسجلات التابعة عند تعذر التنظيف.
 */
package TestSupport;

import java.nio.file.Path;
import java.util.*;

public final class WorkerStorePool {
    public interface Access {
        WorkerStoreJournal.Store create(String owner);

        void verify(WorkerStoreJournal.Store store);

        default void verifyForCleanup(WorkerStoreJournal.Store store) {
            verify(store);
        }

        void remove(String owner);

        default void confirmRemoved(WorkerStoreJournal.Store store) {}
    }

    final WorkerStoreJournal journal;
    private boolean cleaned;
    private final WorkerStoreDiagnostics diagnostics = new WorkerStoreDiagnostics();
    private volatile WorkerStoreDiagnostics.Availability availability =
            new WorkerStoreDiagnostics.Availability(false, Set.of());

    public WorkerStorePool(Path project, WorkerStoreJournal.Scope scope) {
        journal = new WorkerStoreJournal(project, WorkerStoreJournal.nextSuffix(), scope);
    }

    public WorkerStorePool(WorkerStoreJournal journal) {
        this.journal = journal;
    }

    public synchronized String begin(String type) {
        requireHealthy();
        if (journal.borrowers.values().stream().anyMatch(b -> !b.released))
            throw refuse("A previous class has not released this worker store scope");
        String token = WorkerStoreJournal.nextSuffix();
        journal.borrowers.put(token, new WorkerStoreJournal.Borrower(type));
        journal.persist();
        diagnostics.begin(token, type);
        publishAvailability();
        return token;
    }

    public synchronized void register(String token, String module, String suffix) {
        var borrower = borrower(token);
        if (borrower.released) throw refuse("Cannot add fixtures after borrower release");
        if (borrower.dependencies.add(new WorkerStoreJournal.Dependency(module, suffix)))
            journal.persist();
    }

    public synchronized WorkerStoreJournal.Store borrow(String token, int index, Access access) {
        return borrow(token, index, access, 0);
    }

    synchronized WorkerStoreJournal.Store borrow(
            String token, int index, Access access, int candidates) {
        requireHealthy();
        if (borrower(token).released) throw refuse("Worker store borrower is already released");
        if (index < 1 || index > 2) throw new IllegalArgumentException("Choose store slot 1 or 2");
        var slot = journal.slots.get(index);
        diagnostics.demand(token, index, slot != null && slot.store != null, candidates);
        try {
            if (slot == null) {
                slot = new WorkerStoreJournal.Slot(WorkerStoreJournal.nextSuffix());
                journal.slots.put(index, slot);
                journal.persist(); // The resource owner is durable before its first external write.
                slot.store = access.create(slot.owner);
                if (!slot.store.name().endsWith("-" + slot.owner))
                    throw new IllegalStateException(
                            "Worker store belongs to another resource owner");
                journal.creates++;
                access.verify(slot.store);
                journal.persist();
            }
            if (slot.store == null)
                throw refuse("Worker store creation is unresolved; exact recovery required");
            return slot.store;
        } catch (RuntimeException | AssertionError failure) {
            diagnostics.refused("borrow");
            block(failure);
            throw failure;
        }
    }

    public synchronized void validateForClass(String token, Access access) {
        requireHealthy();
        borrower(token);
        try {
            for (var slot : journal.slots.values()) {
                if (slot.store == null)
                    throw new IllegalStateException("Unresolved worker store creation");
                access.verify(slot.store);
                journal.hits++;
            }
            journal.persist();
        } catch (RuntimeException | AssertionError failure) {
            diagnostics.refused("validateForClass");
            block(failure);
            throw failure;
        }
    }

    public synchronized void release(String token, Access access) {
        var borrower = borrower(token);
        if (borrower.released) return;
        try {
            journal.confirmDependencies(borrower);
            for (var slot : journal.slots.values()) {
                if (slot.store == null)
                    throw new IllegalStateException("Unresolved worker store creation");
                access.verify(slot.store);
            }
            borrower.released = true;
            journal.persist();
            diagnostics.release(token);
            publishAvailability();
        } catch (RuntimeException | AssertionError failure) {
            diagnostics.refused("release");
            block(failure);
            throw failure;
        }
    }

    public synchronized void requireReleased() {
        for (var borrower : journal.borrowers.values()) {
            journal.confirmDependencies(borrower);
            if (!borrower.released)
                throw new IllegalStateException(
                        "Worker store borrower did not finish; exact recovery required");
        }
    }

    /** Recovery can settle a crashed borrower only after every exact dependency is empty. */
    public synchronized void recover(Access access) {
        for (var borrower : journal.borrowers.values()) journal.confirmDependencies(borrower);
        clean(access, true);
    }

    public synchronized void clean(Access access) {
        requireReleased();
        clean(access, false);
    }

    private void clean(Access access, boolean recovery) {
        if (cleaned) return;
        // Even recovery must not delete a confirmed store whose ledger/configuration has drifted.
        try {
            for (var entry : new ArrayList<>(journal.slots.entrySet())) {
                var slot = entry.getValue();
                if (slot.store != null) access.verifyForCleanup(slot.store);
                else if (!recovery)
                    throw new IllegalStateException("Unresolved worker store needs recovery");
                access.remove(slot.owner);
                if (slot.store != null) access.confirmRemoved(slot.store);
                journal.slots.remove(entry.getKey());
                journal.removals++;
                journal.persist();
            }
            FixtureJournals.write(journal.path(), List.of());
            cleaned = true;
            publishAvailability();
        } catch (RuntimeException | AssertionError failure) {
            block(failure);
            throw failure;
        }
    }

    private WorkerStoreJournal.Borrower borrower(String token) {
        var borrower = journal.borrowers.get(token);
        if (borrower == null) throw new IllegalStateException("Unknown worker store borrower");
        return borrower;
    }

    private void requireHealthy() {
        if (cleaned) throw new IllegalStateException("Worker store scope is already cleaned");
        if (!journal.blocked.isEmpty())
            throw refuse("Worker store scope retained for recovery: " + journal.blocked);
    }

    private IllegalStateException refuse(String reason) {
        diagnostics.refused("scope-refused");
        journal.refusals++;
        journal.persist();
        return new IllegalStateException(reason);
    }

    private void block(Throwable failure) {
        if (journal.blocked.isEmpty())
            journal.blocked =
                    failure.getClass().getSimpleName()
                            + ": "
                            + String.valueOf(failure.getMessage()).split("\\R", 2)[0];
        journal.refusals++;
        publishAvailability();
        try {
            journal.persist();
        } catch (RuntimeException | AssertionError persistence) {
            failure.addSuppressed(persistence);
        }
    }

    synchronized boolean retainForNextClass() {
        return RunCleanupPolicy.retainOwnedFixtures()
                && journal.borrowers.values().stream().anyMatch(borrower -> borrower.released);
    }

    public String suffix() {
        return journal.suffix;
    }

    public WorkerStoreJournal.Scope scope() {
        return journal.scope;
    }

    public synchronized Map<String, Object> metrics() {
        var result =
                new LinkedHashMap<String, Object>(
                        Map.of(
                                "scope",
                                journal.suffix,
                                "worker",
                                journal.scope.worker(),
                                "storesCreated",
                                journal.creates,
                                "storesRemoved",
                                journal.removals,
                                "reuseChecks",
                                journal.hits,
                                "refusals",
                                journal.refusals,
                                "cleaned",
                                cleaned));
        result.put("diagnostics", diagnostics.snapshot());
        return result;
    }

    WorkerStoreDiagnostics.Availability availability() {
        return availability;
    }

    private void publishAvailability() {
        boolean reusable =
                !cleaned
                        && journal.blocked.isEmpty()
                        && !journal.borrowers.isEmpty()
                        && journal.borrowers.values().stream().allMatch(b -> b.released);
        availability =
                new WorkerStoreDiagnostics.Availability(
                        reusable, reusable ? Set.copyOf(journal.slots.keySet()) : Set.of());
    }
}

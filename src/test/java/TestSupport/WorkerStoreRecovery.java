/* شرح الملف: ينظف مخازن التجهيز المشتركة بعد انتهاء بيانات الحالات أو يستكمل نطاق الاسترجاع المحدد من شاشة التنظيف.
 * فائدته: يزيل المخازن والحسابات بترتيب آمن قبل حذف الفرع، ويحتفظ بالأدلة عند وجود بيانات تابعة.
 */
package TestSupport;

import org.json.*;

import java.nio.file.*;
import java.util.*;

public final class WorkerStoreRecovery extends Plugin_ERP.Tests.LoginTest.BaseTest {
    public static void clean(List<WorkerStorePool> pools) throws Exception {
        clean(pools, 1);
    }

    public static void clean(List<WorkerStorePool> pools, int workers) throws Exception {
        long started = System.nanoTime();
        boolean success = false;
        try {
            WorkerStoreCleanup.run(pools, workers, WorkerStoreRecovery::cleanGroup);
            success = true;
        } finally {
            Plugin_ERP.Util.RunPerformance.stage(
                    "cleanup", "worker-store-finalization", System.nanoTime() - started, !success);
            Plugin_ERP.Util.RunPerformance.write();
        }
    }

    private static void cleanGroup(List<WorkerStorePool> pools) throws Exception {
        var runner = new WorkerStoreRecovery();
        Throwable original = null;
        String folder = System.getProperty("erp.run.evidence.output", "");
        try (var measurements =
                folder.isBlank()
                        ? null
                        : Plugin_ERP.Util.RunPerformance.requests(Path.of(folder), "cleanup")) {
            runner.setup();
            var access = new Invoice.WorkerStoreProvider(runner.driver);
            for (var pool : pools) pool.clean(access);
        } catch (Exception | Error failure) {
            original = failure;
            throw failure;
        } finally {
            try {
                runner.tearDown();
            } catch (RuntimeException | Error closeFailure) {
                if (original != null) original.addSuppressed(closeFailure);
                else throw closeFailure;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2
                || !Set.of(WorkerStoreJournal.OWNER, WorkerStoreJournal.LEASE).contains(args[0]))
            throw new IllegalArgumentException(
                    "Pass one exact worker store recovery module and journal suffix");
        WorkerStoreJournal.requireSuffix(args[1]);
        Path project = Path.of("").toAbsolutePath().normalize();
        var journals = selected(project, args[0], args[1]);
        if (journals.isEmpty()) return;
        for (var journal : journals)
            for (var borrower : journal.borrowers.values()) journal.confirmDependencies(borrower);
        var runner = new WorkerStoreRecovery();
        try {
            runner.setup();
            var access = new Invoice.WorkerStoreProvider(runner.driver);
            for (var journal : journals) new WorkerStorePool(journal).recover(access);
        } finally {
            runner.tearDown();
        }
    }

    private static List<WorkerStoreJournal> selected(Path project, String module, String suffix)
            throws Exception {
        if (module.equals(WorkerStoreJournal.LEASE)) {
            Path path = WorkerStoreJournal.path(project, module + "-fixtures", suffix);
            if (Files.isRegularFile(path) && new JSONArray(FixtureJournals.read(path)).isEmpty())
                return List.of();
            return List.of(WorkerStoreJournal.load(project, suffix, null));
        }
        boolean empty = true;
        for (String kind : List.of("fixtures", "attempts")) {
            Path path = WorkerStoreJournal.path(project, module + "-" + kind, suffix);
            if (Files.exists(path) && !new JSONArray(FixtureJournals.read(path)).isEmpty())
                empty = false;
        }
        if (empty) return List.of();
        var profile =
                Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
        var matches = new ArrayList<WorkerStoreJournal>();
        for (String candidate : WorkerStoreJournal.pending(project)) {
            var raw =
                    new JSONArray(
                            Files.readString(
                                    WorkerStoreJournal.path(
                                            project,
                                            WorkerStoreJournal.LEASE + "-fixtures",
                                            candidate)));
            if (raw.length() != 1
                    || !profile.expected().origin().equals(raw.getJSONObject(0).optString("origin"))
                    || !profile.expected()
                            .branchId()
                            .equals(raw.getJSONObject(0).optString("branchId"))) continue;
            var journal = WorkerStoreJournal.load(project, candidate, null);
            if (journal.owners().contains(suffix)) matches.add(journal);
        }
        if (matches.size() != 1)
            throw new IllegalStateException(
                    "Cannot verify the exact borrower scope for this store owner; preserve"
                            + " evidence");
        return List.copyOf(matches);
    }
}

/* شرح الملف: يوفر مخازن وحسابات محاكاة لفحص ملكية المشاركة والاسترجاع دون فتح البرنامج أو إنشاء بيانات حقيقية. */
package TestSupport;

import org.testng.Assert;

import java.nio.file.*;
import java.util.*;

final class WorkerStoreTestData {
    final Path project;
    final WorkerStorePool pool;
    final Access access = new Access();

    WorkerStoreTestData() throws Exception {
        project = Files.createTempDirectory("worker-store-local-");
        pool = new WorkerStorePool(project, scope("run-a", 1));
    }

    static WorkerStoreJournal.Scope scope(String run, long worker) {
        return new WorkerStoreJournal.Scope(
                run, "https://worker.example", "owned-branch", "fingerprint", worker);
    }

    Path pending(String module, String suffix) throws Exception {
        Path file = WorkerStoreJournal.path(project, module + "-fixtures", suffix);
        FixtureJournals.write(file, List.of(Map.of("endpoint", "Items", "id", "owned-item")));
        return file;
    }

    static final class Access implements WorkerStorePool.Access {
        final Map<String, WorkerStoreJournal.Store> stores = new LinkedHashMap<>();
        final List<String> deletes = new ArrayList<>();
        int creates;
        boolean loseCreate, loseDelete, drift;

        public WorkerStoreJournal.Store create(String owner) {
            creates++;
            var store =
                    new WorkerStoreJournal.Store(
                            "store-" + owner,
                            "QA-SL-store-1-" + owner,
                            Map.of("accountId", "account-" + owner),
                            Map.of("balance", "0"));
            stores.put(owner, store);
            if (loseCreate) throw new IllegalStateException("Lost create response after commit");
            return store;
        }

        public void verify(WorkerStoreJournal.Store store) {
            if (drift) throw new IllegalStateException("Account balance changed");
            Assert.assertTrue(stores.containsValue(store), "Borrowed store must still exist");
        }

        public void verifyForCleanup(WorkerStoreJournal.Store store) {
            if (stores.containsValue(store)) verify(store);
        }

        public void remove(String owner) {
            if (stores.remove(owner) != null) {
                deletes.add(owner);
                if (loseDelete) {
                    loseDelete = false;
                    throw new IllegalStateException("Lost delete response after commit");
                }
            }
        }
    }
}

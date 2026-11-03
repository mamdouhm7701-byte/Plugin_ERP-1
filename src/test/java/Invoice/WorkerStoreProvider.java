/* شرح الملف: ينشئ مخزن التجهيز المشترك بنفس طريقة بيانات المبيعات ويعيد قراءته وتنظيفه من سجل ملكيته.
 * فائدته: يعيد استخدام حمايات الحسابات وربط المخزن والاسترجاع الموجودة، دون تغيير شاشات الاختبارات.
 */
package Invoice;

import TestSupport.*;
import java.util.*;
import org.openqa.selenium.WebDriver;

public final class WorkerStoreProvider implements WorkerStorePool.Access {
    private final WebDriver driver;
    private final FixtureSession session;
    private final SalesFixtureApi api;
    private final OwnedBranchStoreMembership membership;

    public WorkerStoreProvider(WebDriver driver) {
        this.driver = driver;
        session = new FixtureSession(driver);
        api = new SalesFixtureApi(driver, session.origin, session.branchId, session::verify);
        membership =
                new OwnedBranchStoreMembership(
                        id -> entity(api.call("get", "Branches", Map.of("id", id))),
                        update -> api.call("update", "Branches", update),
                        branch ->
                                Plugin_ERP.Util.VueComponentAccess.execute(
                                        driver,
                                        "const"
                                                + " root=erpVue.root();if(root.$store.getters['app/currentBranch']?.id===arguments[0].id)root.$store.commit('app/setCurrentBranch',arguments[0])",
                                        branch));
    }

    @Override
    public WorkerStoreJournal.Store create(String suffix) {
        WorkerStoreJournal.requireSuffix(suffix);
        var data = new SalesTestData(driver, suffix, WorkerStoreJournal.OWNER);
        // Invoke the normal provisioning recipe directly; this owner never borrows itself.
        var record = data.provisionStore(1);
        var store = data.read(record);
        var account = account(record.values().get("accountId"));
        return new WorkerStoreJournal.Store(
                record.id(),
                record.name(),
                record.values(),
                WorkerStoreHealth.capture(store, account));
    }

    @Override
    public void verify(WorkerStoreJournal.Store expected) {
        session.verify();
        var store = readStore(expected);
        WorkerStoreHealth.verify(expected, store, account(expected.values().get("accountId")));
        if (!membership.contains(membership.read(session.branchId), expected.id()))
            throw new IllegalStateException("Owned worker store membership is missing");
    }

    @Override
    public void verifyForCleanup(WorkerStoreJournal.Store expected) {
        var store = readStore(expected);
        // A committed delete with a lost response is resolved by the original owner readback.
        if (store != null)
            WorkerStoreHealth.verify(expected, store, account(expected.values().get("accountId")));
    }

    @Override
    public void remove(String suffix) {
        WorkerStoreJournal.requireSuffix(suffix);
        try {
            SalesTestData.resume(driver, suffix, WorkerStoreJournal.OWNER).close();
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot resume owned worker store", failure);
        }
    }

    @Override
    public void confirmRemoved(WorkerStoreJournal.Store expected) {
        if (readStore(expected) != null)
            throw new IllegalStateException(
                    "Worker store still exists after owner cleanup; preserve scope evidence");
    }

    private Map<String, Object> readStore(WorkerStoreJournal.Store expected) {
        return new FixtureRecordReader((url, values) -> api.call("get", url, values), Set.of())
                .read(
                        new BasicDataFixtures.Record(
                                "Stores", expected.id(), expected.name(), expected.values()));
    }

    private Map<String, Object> account(Object id) {
        if (id == null) throw new IllegalStateException("Worker store account ID is missing");
        return entity(api.call("get", "Accounts", Map.of("id", id)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entity(Map<String, Object> response) {
        if (!(response.get("entity") instanceof Map<?, ?> map))
            throw new IllegalStateException("Worker store readback is unavailable");
        return (Map<String, Object>) map;
    }
}

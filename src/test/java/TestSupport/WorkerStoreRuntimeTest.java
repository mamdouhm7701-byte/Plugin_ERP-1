/* شرح الملف: يراجع ربط مشاركة المخازن ببداية الكلاس ونهايته، ويتأكد من بقاء المتصفحات والبيانات التابعة مستقلة دون الاتصال بالبرنامج. */
package TestSupport;

import Plugin_ERP.BranchProfiles.*;

import org.json.JSONObject;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;

public final class WorkerStoreRuntimeTest {
    private static final String TYPE = "Invoice.SalesInvoiceCoverageTest";

    private BranchProfile profile() {
        return new BranchProfile(
                "business-0123456789abcdef",
                BranchSnapshot.from(
                        Map.of(
                                "origin",
                                "https://worker.example",
                                "branchId",
                                "owned-branch",
                                "activityType",
                                "Public",
                                "discountLevel",
                                "Items",
                                "taxPolicy",
                                "NetBased",
                                "stocktakingMethod",
                                "Periodic")));
    }

    private Path project(BranchProfile profile) throws Exception {
        Path project = Files.createTempDirectory("worker-runtime-");
        Path state = project.resolve("config/business-branch-state/0123456789abcdef.json");
        Files.createDirectories(state.getParent());
        Files.writeString(
                state,
                new JSONObject(
                                Map.of(
                                        "profile",
                                        profile.name(),
                                        "origin",
                                        profile.expected().origin(),
                                        "branchId",
                                        profile.expected().branchId(),
                                        "owner",
                                        "QA-BUS-0123456789abcdef",
                                        "status",
                                        "VERIFIED"))
                        .toString());
        return project;
    }

    private WebDriver driver() {
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                        (p, m, a) -> {
                            if (m.getName().equals("executeScript"))
                                return Map.of(
                                        "origin",
                                        "https://worker.example",
                                        "branchId",
                                        "owned-branch");
                            return null;
                        });
    }

    @Test(description = "PERF-STORE-001-M01/M09/M11: الوضع الحالي والأهلية والقيمة غير الصحيحة")
    public void defaultAndExclusionsDoNotEnablePooling() {
        String previous = System.getProperty("fixture.stores.scope");
        try {
            System.setProperty("fixture.stores.scope", "class");
            Assert.assertFalse(WorkerStoreRuntime.workerMode());
            Assert.assertNull(WorkerStoreRuntime.open(null, TYPE));
            Assert.assertFalse(WorkerStoreRuntime.eligible("HumanResourcesTest.HrEmployeeTest"));
            Assert.assertFalse(WorkerStoreRuntime.eligible("Invoice.StocktakingAccountingTest"));
            Assert.assertFalse(WorkerStoreRuntime.eligible(TYPE + "Subclass"));
            System.setProperty("fixture.stores.scope", "invalid");
            Assert.expectThrows(IllegalArgumentException.class, WorkerStoreRuntime::workerMode);
        } finally {
            restore(previous);
        }
    }

    @Test(
            description =
                    "PERF-STORE-001-M02/M18: متصفح جديد في الكلاس التالي يستخدم المخزن نفسه وينظف"
                            + " عند نهاية التشغيل")
    public void separateClassBrowsersReuseOnlyDurableStoreIdentity() throws Exception {
        String previous = System.getProperty("fixture.stores.scope");
        var profile = profile();
        var project = project(profile);
        var access = new WorkerStoreTestData.Access();
        System.setProperty("fixture.stores.scope", "worker");
        try (var ignored = BranchProfileScope.bind(profile)) {
            WorkerStoreRuntime.startRun("run-a", profile, project, project.resolve("output"));
            Object id;
            var first = driver();
            try (var lease = WorkerStoreRuntime.open(first, TYPE, d -> access)) {
                WorkerStoreRuntime.register(project.resolve("target"), "sales", "12345678-abc");
                id = WorkerStoreRuntime.borrow(first, 1).id();
                Assert.expectThrows(
                        IllegalStateException.class, () -> WorkerStoreRuntime.borrow(driver(), 1));
            }
            var second = driver();
            try (var lease =
                    WorkerStoreRuntime.open(
                            second, "Purches.PurchaseInvoiceCoverageTest", d -> access)) {
                Assert.assertEquals(WorkerStoreRuntime.borrow(second, 1).id(), id);
            }
            WorkerStoreRuntime.finishRun(
                    pools -> {
                        for (var pool : pools) pool.clean(access);
                    });
            Assert.assertEquals(access.creates, 1);
            Assert.assertEquals(access.deletes.size(), 1);
            Assert.assertTrue(
                    Files.readString(project.resolve("output/worker-stores.json"))
                            .contains("storesRemoved"));
        } finally {
            WorkerStoreRuntime.finishRun(
                    pools -> {
                        throw new IllegalStateException("Unexpected unfinished local scope");
                    });
            restore(previous);
        }
    }

    private void restore(String previous) {
        if (previous == null) System.clearProperty("fixture.stores.scope");
        else System.setProperty("fixture.stores.scope", previous);
    }
}

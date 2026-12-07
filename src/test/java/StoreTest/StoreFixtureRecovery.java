/* شرح الملف: استكمال تنظيف بيانات تجربة سابقة من سجلها المحدد، ضمن المخازن.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

public final class StoreFixtureRecovery extends BaseTest {
    public static void main(String[] journalIds) throws Exception {
        if (journalIds.length == 0)
            throw new IllegalArgumentException("Pass the warehouse journal IDs to recover");
        boolean costV2 = "--cost-v2".equals(journalIds[0]);
        if (costV2) journalIds = java.util.Arrays.copyOfRange(journalIds, 1, journalIds.length);
        if (journalIds.length == 0)
            throw new IllegalArgumentException("Pass explicit Cost journal IDs");
        StoreFixtureRecovery recovery = new StoreFixtureRecovery();
        try {
            recovery.setup();
            new StoreModulePage(recovery.driver).smAwaitSession();
            java.util.List<String> failures = new java.util.ArrayList<>();
            for (String id : journalIds)
                try {
                    StoreTestData.resume(recovery.driver, id, costV2 ? "COST_V2_TEST-" : "QA-ST-")
                            .close();
                } catch (AssertionError | RuntimeException e) {
                    failures.add(id + ": " + e.getMessage());
                }
            if (!failures.isEmpty()) throw new AssertionError(String.join("; ", failures));
        } finally {
            recovery.tearDown();
        }
    }
}

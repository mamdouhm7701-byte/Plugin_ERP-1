/* شرح الملف: استكمال تنظيف بيانات تجربة سابقة من سجلها المحدد، ضمن المبيعات.
 */
package Invoice;

import Plugin_ERP.Tests.LoginTest.BaseTest;
import TestSupport.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.Assert;

public final class SalesFixtureRecovery extends BaseTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].matches("[a-f0-9-]+"))
            throw new IllegalArgumentException("Pass exactly the owned journal suffix");
        var runner = new SalesFixtureRecovery();
        try {
            runner.setup();
            new Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage(runner.driver)
                    .slAwaitSession();
            SalesTestData.resume(runner.driver, args[0]).close();
        } finally {
            runner.tearDown();
        }
    }

    public void recoverReturnPosting(
            UUID run, String returnOwner, String salesOwner, UUID bindingId, String salesId)
            throws Exception {
        var root = Path.of("target/ui/archive", run.toString());
        var profile = Plugin_ERP.BranchProfiles.BranchProfiles.selected().orElseThrow();
        var settings =
                new JSONObject(Files.readString(root.resolve("run/effective-settings.json")));
        if (!profile.name().matches("business-[a-f0-9]{16}")
                || !profile.name().equals(settings.getString("profile"))
                || !"Demo".equals(settings.getString("tenant"))
                || !"Cloud".equals(settings.getString("environment"))
                || !salesId.matches("[a-f0-9]{16}"))
            throw new IllegalStateException("Wrong recovery profile");

        try {
            setup();
            requirePreparedSession();
            var session = new FixtureSession(driver);
            Assert.assertEquals(session.branchId, profile.expected().branchId());
            var details =
                    new JSONObject(Files.readString(root.resolve("documents/results.json")))
                            .getJSONObject("ReturnSales");
            var data = SalesTestData.resume(driver, returnOwner);
            var sales = SalesTestData.resume(driver, salesOwner);
            var bindings = Path.of("target/posting-recovery/bindings-" + bindingId + ".json");
            var report = Path.of("target/posting-recovery/report-" + salesId + ".json");
            var sources =
                    data.createdRecords().stream()
                            .filter(
                                    r ->
                                            r.endpoint().equals("ItemTransactions-ReturnSales")
                                                    && r.id().equals(details.getString("id")))
                            .toList();
            if (!sources.isEmpty()) {
                Assert.assertEquals(sources.size(), 1);
                var source = sources.getFirst();
                var stored = data.read(source);
                Assert.assertEquals(stored.get("id"), source.id());
                Assert.assertEquals(stored.get("code").toString(), details.getString("code"));
                Assert.assertEquals(stored.get("notes"), source.name());
                String voucher = details.getString("voucher");
                var rows =
                        (List<?>) data.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData");
                Assert.assertTrue(rows.size() < 500);
                System.out.println("SERVER_POSTED=" + stored.get("isPosted"));
                if (rows.stream().anyMatch(v -> voucher.equals(((Map<?, ?>) v).get("id")))) {
                    var v = data.lookup("Vouchers/" + voucher);
                    Assert.assertEquals(v.get("sourceTransactionId"), source.id());
                    Assert.assertEquals(v.get("id"), voucher);
                    if (Boolean.TRUE.equals(stored.get("isPosted"))) {
                        Assert.assertEquals(v.get("isCanceled"), false);
                        var screen =
                                OwnedReportPosting.guardedOpen(
                                        driver,
                                        "includeReturnSales",
                                        "مرتجع المبيعات",
                                        details.getString("code"));
                        session.verify();
                        Assert.assertEquals(data.read(source).get("isPosted"), true);
                        screen.click("الغاء الترحيل");
                        screen.confirm(true);
                        OwnedReportPosting.await(driver, "Posting/unPost");
                        SuiteSupport.UiScanner.checkpoint(
                                driver, "posting/ReturnSales", "recovery-unpost-success");
                        screen.dismissSuccess();
                        System.out.println("REVERSED");
                    }
                    Assert.assertEquals(data.read(source).get("isPosted"), false);
                    var canceled = data.lookup("Vouchers/" + voucher);
                    Assert.assertEquals(canceled.get("sourceTransactionId"), source.id());
                    Assert.assertEquals(canceled.get("isCanceled"), true);
                    new SalesFixtureApi(driver, session.origin, session.branchId, session::verify)
                            .call("delete", "Vouchers", Map.of("id", voucher));
                    var after =
                            (List<?>)
                                    data.lookup("vouchers?pageNumber=1&pageSize=500")
                                            .get("pageData");
                    Assert.assertTrue(
                            after.stream()
                                    .noneMatch(x -> voucher.equals(((Map<?, ?>) x).get("id"))));
                }
                Assert.assertEquals(data.read(source).get("isPosted"), false);
                System.out.println("RETURN_UNPOSTED_VOUCHER_ABSENT");
            }
            if (new JSONArray(FixtureJournals.read(bindings)).length() > 0)
                new OwnedBranchAccountingBindings(driver, bindings).close();
            System.out.println("BINDINGS_RESTORED");
            if (new JSONArray(FixtureJournals.read(report)).length() > 0) {
                var row = new JSONArray(FixtureJournals.read(report)).getJSONObject(0);
                session.verify(row.toMap());
                var record =
                        sales.createdRecords().stream()
                                .filter(
                                        r ->
                                                r.endpoint().equals("ItemTransactions-Sales")
                                                        && r.id().equals(row.getString("sourceId")))
                                .findFirst()
                                .orElseThrow();
                Assert.assertEquals(sales.read(record).get("isPosted"), false);
                var remaining =
                        (List<?>)
                                sales.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData");
                Assert.assertTrue(remaining.isEmpty());
                FixtureJournals.write(report, List.of());
            }
            data.close();
            System.out.println("RETURN_OWNER_CLEAN");
            sales.close();
            System.out.println("SALES_OWNER_CLEAN");
        } finally {
            tearDown();
        }
    }

    public void recoverTransferPosting(UUID run, String salesOwner, String salesId)
            throws Exception {
        var root = Path.of("target/ui/archive", run.toString());
        var profile = Plugin_ERP.BranchProfiles.BranchProfiles.selected().orElseThrow();
        var settings =
                new JSONObject(Files.readString(root.resolve("run/effective-settings.json")));
        if (!profile.name().matches("business-[a-f0-9]{16}")
                || !profile.name().equals(settings.getString("profile"))
                || !settings.getString("tenant")
                        .equals(Plugin_ERP.Util.PropertyReader.getProperty("Tenant"))
                || !settings.getString("environment")
                        .equals(Plugin_ERP.Util.PropertyReader.getProperty("Environment"))
                || !Set.of("Cloud/Demo", "Test/TestURL")
                        .contains(
                                settings.getString("environment")
                                        + "/"
                                        + settings.getString("tenant"))
                || !salesId.matches("[a-f0-9]{16}"))
            throw new IllegalStateException("Wrong recovery profile");

        try {
            setup();
            requirePreparedSession();
            var session = new FixtureSession(driver);
            Assert.assertEquals(session.branchId, profile.expected().branchId());

            var details =
                    new JSONObject(Files.readString(root.resolve("documents/results.json")))
                            .getJSONObject("TransfersAndSettlements");
            var sales = SalesTestData.resume(driver, salesOwner);
            var report = Path.of("target/posting-recovery/report-" + salesId + ".json");
            var row = new JSONArray(FixtureJournals.read(report)).getJSONObject(0);
            session.verify(row.toMap());
            var record =
                    sales.createdRecords().stream()
                            .filter(
                                    r ->
                                            r.endpoint().equals("ItemTransactions-Sales")
                                                    && r.id().equals(row.getString("sourceId")))
                            .findFirst()
                            .orElseThrow();
            Assert.assertEquals(sales.read(record).get("isPosted"), false);
            var remaining =
                    (List<?>) sales.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData");
            System.out.println("VOUCHER_COUNT=" + remaining.size());
            Assert.assertTrue(remaining.size() < 500);
            for (var summary : remaining) {
                var id = ((Map<?, ?>) summary).get("id");
                var voucher = sales.lookup("Vouchers/" + id);
                System.out.println(
                        "CANCELED="
                                + voucher.get("isCanceled")
                                + " SOURCE_MATCH="
                                + details.getString("id").equals(voucher.get("sourceTransactionId"))
                                + " ID_MATCH="
                                + details.getString("voucher").equals(id)
                                + " TYPE="
                                + voucher.get("sourceTransactionType"));
                Assert.assertEquals(id, details.getString("voucher"));
                Assert.assertEquals(voucher.get("sourceTransactionId"), details.getString("id"));
                Assert.assertEquals(voucher.get("isCanceled"), true);
                new SalesFixtureApi(driver, session.origin, session.branchId, session::verify)
                        .call("delete", "Vouchers", Map.of("id", id));
            }
            Assert.assertTrue(
                    ((List<?>) sales.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData"))
                            .isEmpty());
            FixtureJournals.write(report, List.of());
            sales.close();
            System.out.println("SALES_OWNER_CLEAN");
        } finally {
            tearDown();
        }
    }
}

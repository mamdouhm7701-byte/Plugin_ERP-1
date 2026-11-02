/* شرح الملف: فحوص محلية لملكية السجل قبل التنظيف. تسمح بوصف القيد اليومي المحجوز، وترفض الاعتماد على وصف شاشة أخرى أو علامة تجربة مختلفة، وتراجع تنظيف قيد انقطع التقاطه قبل الحسابات المرتبطة به. */
package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class FixtureNameIdentityTest {
    @Test
    public void voucherDescriptionIsAnExactReservedIdentity() {
        var values = Map.of("description", "owned-voucher");
        Assert.assertTrue(FixtureNameIdentity.matches("Vouchers", values, "owned-voucher"));
        Assert.assertEquals(
                FixtureNameIdentity.reservedName("Vouchers", values, Set.of("owned-voucher")),
                "owned-voucher");
        Assert.assertNull(
                FixtureNameIdentity.reservedName("Vouchers", values, Set.of("different")));
    }

    @Test
    public void otherEndpointsCannotClaimOwnershipThroughDescription() {
        for (String endpoint : List.of("Accounts", "Banks", "users", "Vouchers/foreign")) {
            Assert.assertFalse(
                    FixtureNameIdentity.matches(endpoint, Map.of("description", "owned"), "owned"));
            Assert.assertNull(
                    FixtureNameIdentity.reservedName(
                            endpoint, Map.of("description", "owned"), Set.of("owned")));
        }
    }

    @Test
    public void changedOrPrefixOnlyIdentityIsRefusedWhileExistingFieldsRemainValid() {
        for (String field : List.of("arabicName", "englishName", "notes", "fullName"))
            Assert.assertTrue(
                    FixtureNameIdentity.matches("Banks", Map.of(field, "owned"), "owned"));
        Assert.assertFalse(
                FixtureNameIdentity.matches(
                        "Vouchers", Map.of("description", "owned-other"), "owned"));
        Assert.assertFalse(
                FixtureNameIdentity.matches("Vouchers", Map.of("description", "owned"), null));
    }

    @Test
    public void lostVoucherCaptureRecoversBeforeDeletingItsOwnAccounts() {
        var stub = new BasicDataFixturesApiStub();
        var data = new BasicDataFixtures(stub.driver());
        var account = data.account("voucher");
        String marker = data.reserveName("Vouchers", "lost-capture");
        stub.records.put(
                "Vouchers-owned",
                BasicDataFixtures.fields(
                        "id",
                        "Vouchers-owned",
                        "description",
                        marker,
                        "lines",
                        List.of(Map.of("accountId", account.id())),
                        "voucherType",
                        "JournalVoucher",
                        "isClosed",
                        false));
        stub.records.put(
                "Vouchers-foreign",
                BasicDataFixtures.fields(
                        "id", "Vouchers-foreign", "description", "Existing business record"));
        data.close();
        Assert.assertEquals(stub.records.keySet(), Set.of("Vouchers-foreign"));
        Assert.assertEquals(stub.deletes.getFirst(), "Vouchers-owned");
        Assert.assertTrue(
                stub.deletes.indexOf(account.id().toString())
                        > stub.deletes.indexOf("Vouchers-owned"));
    }

    @Test
    public void changedVoucherDescriptionBlocksItsAccountCleanup() {
        var stub = new BasicDataFixturesApiStub();
        var data = new BasicDataFixtures(stub.driver());
        var account = data.account("changed-voucher");
        String marker = data.reserveName("Vouchers", "changed");
        var values =
                BasicDataFixtures.fields(
                        "description", marker, "lines", List.of(Map.of("accountId", account.id())));
        data.track("Vouchers", "Vouchers-owned", marker, values);
        stub.records.put(
                "Vouchers-owned",
                BasicDataFixtures.fields(
                        "id", "Vouchers-owned", "description", "Foreign changed description"));
        Assert.expectThrows(AssertionError.class, data::close);
        Assert.assertTrue(
                stub.deletes.isEmpty(), "Neither changed voucher nor its accounts may be deleted");
        Assert.assertTrue(stub.records.containsKey(account.id()));
        stub.records.put(
                "Vouchers-owned",
                BasicDataFixtures.fields(
                        "id",
                        "Vouchers-owned",
                        "description",
                        marker,
                        "voucherType",
                        "JournalVoucher",
                        "isClosed",
                        false));
        data.close();
        Assert.assertTrue(stub.records.isEmpty());
        Assert.assertEquals(stub.deletes.getFirst(), "Vouchers-owned");
    }

    @Test
    public void ambiguousVoucherDescriptionPreservesEveryRecordForRecovery() {
        var stub = new BasicDataFixturesApiStub();
        var data = new BasicDataFixtures(stub.driver());
        var account = data.account("ambiguous-voucher");
        String marker = data.reserveName("Vouchers", "ambiguous");
        for (String id : List.of("Vouchers-one", "Vouchers-two"))
            stub.records.put(
                    id,
                    BasicDataFixtures.fields(
                            "id",
                            id,
                            "description",
                            marker,
                            "voucherType",
                            "JournalVoucher",
                            "isClosed",
                            false));
        Assert.expectThrows(AssertionError.class, data::close);
        Assert.assertTrue(stub.deletes.isEmpty());
        Assert.assertTrue(stub.records.containsKey(account.id()));
        stub.records.get("Vouchers-two").put("description", "Existing other voucher");
        data.close();
        Assert.assertEquals(stub.records.keySet(), Set.of("Vouchers-two"));
    }

    @Test
    public void closedOrGeneratedVoucherIsRetainedEvenWithExactDescription() {
        for (boolean closed : List.of(false, true)) {
            var stub = new BasicDataFixturesApiStub();
            var data = new BasicDataFixtures(stub.driver());
            String marker = data.reserveName("Vouchers", "audit-guard");
            var owned =
                    BasicDataFixtures.fields(
                            "id",
                            "Vouchers-owned",
                            "description",
                            marker,
                            "voucherType",
                            closed ? "JournalVoucher" : "Sales",
                            "isClosed",
                            closed,
                            "sourceTransactionId",
                            closed ? null : "owned-source");
            stub.records.put("Vouchers-owned", owned);
            data.track("Vouchers", "Vouchers-owned", marker, owned);
            Assert.expectThrows(AssertionError.class, data::close);
            Assert.assertTrue(stub.deletes.isEmpty());
            owned.put("voucherType", "JournalVoucher");
            owned.put("isClosed", false);
            owned.put("sourceTransactionId", null);
            data.close();
            Assert.assertTrue(stub.records.isEmpty());
        }
    }
}

/* شرح الملف: يتأكد دون فتح البرنامج أن الحسابات المعتادة تظل مدينة ومرتبطة بالميزانية، وأن تجهيز حساب الإيراد لقائمة الدخل لا يغير هذا الافتراض لباقي الحالات. */
package Invoice;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class StatementAccountFixtureTest {
    @Test
    public void statementAccountsKeepTheirOwnNatureAndDefaultsRemainUnchanged() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            data.beginScenario();
            var customer = data.account("customer");
            var revenue = data.account("statement-revenue", "Credit", "IncomeList");
            Assert.assertEquals(customer.values().get("nature"), "Debit");
            Assert.assertEquals(customer.values().get("finalAccountType"), "Budget");
            Assert.assertEquals(revenue.values().get("nature"), "Credit");
            Assert.assertEquals(revenue.values().get("finalAccountType"), "IncomeList");
            var parent = api.records.get(revenue.values().get("parentId"));
            Assert.assertEquals(parent.get("nature"), "Credit");
            Assert.assertEquals(parent.get("finalAccountType"), "IncomeList");
            Assert.assertNotEquals(
                    customer.values().get("parentId"), revenue.values().get("parentId"));
        }
    }

    @Test
    public void invalidStatementChoicesAreRejectedBeforeAnyCreate() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> data.account("bad", "Unknown", "Budget"));
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> data.account("bad", "Debit", "Unknown"));
            Assert.assertTrue(api.records.isEmpty());
        }
    }

    @Test
    public void sameRoleCannotSilentlyReuseAnIncompatibleAccount() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            data.beginScenario();
            data.account("same-role");
            int existing = api.records.size();
            Assert.expectThrows(
                    IllegalStateException.class,
                    () -> data.account("same-role", "Credit", "IncomeList"));
            Assert.assertEquals(api.records.size(), existing);
        }
    }

    @Test
    public void storedNatureMismatchIsRejectedEvenWhenRequestedPayloadWasCorrect() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            data.beginScenario();
            var account = data.account("verified", "Credit", "IncomeList");
            api.records.get(account.id()).put("nature", "Debit");
            Assert.expectThrows(
                    AssertionError.class, () -> SalesAccountFixtures.verify(data, account));
        }
    }
}

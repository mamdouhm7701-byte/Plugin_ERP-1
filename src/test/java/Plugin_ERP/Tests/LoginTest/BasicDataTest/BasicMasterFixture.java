/* شرح الملف: يجهز سجل بيانات أساسية خاصًا بالتجربة مع الحساب أو البنك المطلوب، ويحتفظ بالكود والربط المتوقعين لمقارنة الاستعراض. مشاركة الحساب هنا لقراءة القوائم فقط؛ التنظيف يظل تابعًا لسجلات التجربة. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest.Master;

import TestSupport.BasicDataFixtures;

import org.testng.Assert;

import java.util.*;

record BasicMasterFixture(
        BasicDataFixtures.Record record,
        BasicDataFixtures.Record account,
        BasicDataFixtures.Record bank,
        Map<String, Object> stored) {
    static BasicMasterFixture create(BasicDataFixtures data, Master kind, String label) {
        return create(data, kind, label, label);
    }

    static BasicMasterFixture create(
            BasicDataFixtures data, Master kind, String label, String accountKey) {
        BasicDataFixtures.Record account = null, bank = null;
        var values = new LinkedHashMap<String, Object>();
        if (kind == Master.PAYMENT) {
            bank = data.bank(1);
            values.put("bankId", bank.id());
        } else if (EnumSet.of(Master.BANK, Master.EXPENSE, Master.INCOME, Master.SAFE, Master.STORE)
                .contains(kind)) {
            account = data.account(accountKey);
            values.put("accountId", account.id());
        }
        var record = data.fixture(label, kind.endpoint, values);
        var stored = data.read(record);
        Assert.assertEquals(stored.get("arabicName"), record.name(), "اسم سجل التجربة محفوظ");
        if (account != null)
            Assert.assertEquals(stored.get("accountId"), account.id(), "ربط الحساب محفوظ");
        if (bank != null) Assert.assertEquals(stored.get("bankId"), bank.id(), "ربط البنك محفوظ");
        Assert.assertNotNull(stored.get("code"), "كود سجل التجربة محفوظ");
        return new BasicMasterFixture(record, account, bank, stored);
    }

    String code() {
        return stored.get("code").toString();
    }
}

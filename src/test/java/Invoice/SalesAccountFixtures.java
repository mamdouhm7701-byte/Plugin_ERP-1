/* شرح الملف: ينشئ الحساب الرئيسي والفرعي الخاصين بتجربة البيع ويحافظ على مشاركة الرئيسي المسموح بها. عند طلب حسابات للقوائم المالية يتأكد من الطبيعة والتأثير المحفوظين فعليًا قبل استخدامها في الربط والترحيل. */
package Invoice;

import static Invoice.SalesTestData.fields;

import Invoice.SalesTestData.Record;

import org.testng.Assert;

import java.util.*;

final class SalesAccountFixtures {
    private final SalesTestData data;

    SalesAccountFixtures(SalesTestData data) {
        this.data = data;
    }

    Record create(String key, String nature, String finalAccountType, boolean verifyStored) {
        if (!java.util.Set.of("Debit", "Credit").contains(nature)
                || !java.util.Set.of("Budget", "IncomeList").contains(finalAccountType))
            throw new IllegalArgumentException("Unsupported account nature or statement type");
        var slot = data.accounts.account(key, data.fixtureKey("account-sub-" + key));
        Record parent =
                data.fixture(
                        slot.parentKey(),
                        "Accounts",
                        fields(
                                "type",
                                "Main",
                                "code",
                                Integer.toString(
                                        java.util.concurrent.ThreadLocalRandom.current()
                                                .nextInt(10000000, 99999999)),
                                "nature",
                                nature,
                                "finalAccountType",
                                finalAccountType,
                                "level",
                                1,
                                "isDistributable",
                                false,
                                "isSharedBetweenBranches",
                                false,
                                "prevDebit",
                                0,
                                "prevCredit",
                                0,
                                "previousBalances",
                                List.of()));
        if (!nature.equals(parent.values().get("nature"))
                || !finalAccountType.equals(parent.values().get("finalAccountType")))
            throw new IllegalStateException(
                    "Account role reused with incompatible nature or statement type: " + key);
        if (verifyStored) verify(data, parent);
        Record child =
                data.fixture(
                        "account-sub-" + key,
                        "Accounts",
                        fields(
                                "type",
                                "Sub",
                                "nature",
                                nature,
                                "code",
                                parent.values().get("code") + slot.childSuffix(),
                                "finalAccountType",
                                finalAccountType,
                                "parentId",
                                parent.id(),
                                "level",
                                2,
                                "isDistributable",
                                false,
                                "isSharedBetweenBranches",
                                false,
                                "prevDebit",
                                0,
                                "prevCredit",
                                0,
                                "previousBalances",
                                List.of()));
        if (verifyStored) verify(data, child);
        return child;
    }

    static void verify(SalesTestData data, Record account) {
        var stored = data.read(account);
        Assert.assertEquals(stored.get("arabicName"), account.name(), "اسم حساب التجربة محفوظ");
        for (String key : List.of("type", "nature", "finalAccountType", "code")) {
            if (!Objects.equals(
                    Objects.toString(stored.get(key), null),
                    Objects.toString(account.values().get(key), null)))
                io.qameta.allure.Allure.addAttachment(
                        "اختلاف بيانات حساب التجربة المحفوظة",
                        "الحساب: "
                                + account.name()
                                + "; الحقل: "
                                + key
                                + "; المتوقع: "
                                + account.values().get(key)
                                + "; الفعلي: "
                                + stored.get(key));
            Assert.assertEquals(
                    Objects.toString(stored.get(key), null),
                    Objects.toString(account.values().get(key), null),
                    "قيمة حساب التجربة المحفوظة: " + key);
        }
        if (account.values().containsKey("parentId"))
            Assert.assertEquals(
                    stored.get("parentId"),
                    account.values().get("parentId"),
                    "الحساب الفرعي تحت رئيسيه الصحيح");
    }
}

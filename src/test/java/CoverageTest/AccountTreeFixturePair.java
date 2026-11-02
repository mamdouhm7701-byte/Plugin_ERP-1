/* شرح الملف: يجهز سجلين رئيسيين خاصين بالتجربة، بكودين مختلفين وأرصدة صفرية، لمراجعة الشجرة والجدول دون استخدام سجلات المستخدم أو تغيير أرصدته. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage.Kind;

import TestSupport.BasicDataFixtures;

import org.testng.Assert;

import java.util.*;

record AccountTreeFixturePair(
        BasicDataFixtures.Record target,
        BasicDataFixtures.Record control,
        String targetCode,
        String controlCode) {
    static AccountTreeFixturePair create(BasicDataFixtures data, Kind kind) {
        int code = java.util.concurrent.ThreadLocalRandom.current().nextInt(70000000, 99000000);
        var first =
                data.fixture(
                        "tree-first-" + kind.name(), kind.endpoint, values(Integer.toString(code)));
        var second =
                data.fixture(
                        "tree-other-" + kind.name(),
                        kind.endpoint,
                        values(Integer.toString(code + 1)));
        Assert.assertEquals(data.read(first).get("code").toString(), Integer.toString(code));
        Assert.assertEquals(data.read(second).get("code").toString(), Integer.toString(code + 1));
        return new AccountTreeFixturePair(
                first, second, Integer.toString(code), Integer.toString(code + 1));
    }

    private static Map<String, Object> values(String code) {
        return BasicDataFixtures.fields(
                "code",
                code,
                "type",
                "Main",
                "nature",
                "Debit",
                "finalAccountType",
                "Budget",
                "level",
                1,
                "previousBalances",
                List.of(),
                "prevDebit",
                0,
                "prevCredit",
                0,
                "isDistributable",
                false,
                "isSharedBetweenBranches",
                false);
    }
}

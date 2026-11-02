/* شرح الملف: أربع حالات مستقلة لبحث مجموعات الحسابات: بالاسم وبالكود، وبحث غير موجود، ومسح البحث. يطابق اسم وكود الصف ويستبعد مجموعة المقارنة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountGroupsPage;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class AccountGroupFilterValuesTest extends BasicDataScenarioTest {
    private BasicDataFixtures.Record target, control;
    private String targetCode, controlCode;

    private AccountGroupsPage prepare() {
        if (target == null) {
            int code = java.util.concurrent.ThreadLocalRandom.current().nextInt(7000000, 9900000);
            var first =
                    basicData()
                            .fixture(
                                    "filter-group-one",
                                    "AccountGroups",
                                    Map.of("code", Integer.toString(code)));
            var second =
                    basicData()
                            .fixture(
                                    "filter-group-two",
                                    "AccountGroups",
                                    Map.of("code", Integer.toString(code + 1)));
            String firstCode = basicData().read(first).get("code").toString();
            String secondCode = basicData().read(second).get("code").toString();
            Assert.assertNotEquals(firstCode, secondCode);
            Assert.assertEquals(
                    firstCode, Integer.toString(code), "كود بحث مستقل عن اسم السجل محفوظ");
            Assert.assertEquals(secondCode, Integer.toString(code + 1));
            Assert.assertFalse(
                    first.name().contains(firstCode) || second.name().contains(firstCode),
                    "نص البحث بالكود يجب ألا يكون موجودًا داخل أسماء مجموعات التجربة");
            target = first;
            control = second;
            targetCode = firstCode;
            controlCode = secondCode;
        }
        var page = new AccountGroupsPage(driver);
        page.open();
        page.search("");
        page.awaitContainsCodes(List.of(targetCode, controlCode));
        return page;
    }

    private void matchTarget(AccountGroupsPage page) {
        page.awaitExactCodes(List.of(targetCode));
        var row = page.row(target.name());
        Assert.assertEquals(row.get("الكود"), targetCode, "الكود في صف المجموعة المطلوبة");
        Assert.assertEquals(row.get("اسم المجموعة"), target.name(), "اسم نفس المجموعة المطلوبة");
    }

    @Test
    public void exactNameFilterReturnsOnlyMatchingGroup() {
        var page = prepare();
        Allure.step("البحث باسم " + target.name() + "؛ المطلوب كود " + targetCode + " وحده");
        page.search(target.name());
        matchTarget(page);
    }

    @Test
    public void codeFilterReturnsOnlyMatchingGroup() {
        var page = prepare();
        Allure.step("البحث بكود المجموعة " + targetCode + " ومطابقة اسمها " + target.name());
        page.search(targetCode);
        matchTarget(page);
    }

    @Test
    public void unmatchedFilterShowsNoGroupRows() {
        var page = prepare();
        String absent = "QA-NO-GROUP-" + UUID.randomUUID();
        Allure.step("البحث باسم غير موجود " + absent + "؛ المطلوب قائمة خالية");
        page.search(absent);
        page.awaitExactCodes(List.of());
    }

    @Test
    public void clearingFilterRestoresBothOwnedGroups() {
        var page = prepare();
        page.search(target.name());
        matchTarget(page);
        page.search("");
        page.awaitContainsCodes(List.of(targetCode, controlCode));
        Assert.assertEquals(page.row(target.name()).get("الكود"), targetCode);
        Assert.assertEquals(page.row(control.name()).get("الكود"), controlCode);
    }
}

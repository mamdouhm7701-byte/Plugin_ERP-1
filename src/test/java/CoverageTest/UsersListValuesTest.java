/* شرح الملف: خمس حالات مستقلة لمراجعة صف المستخدم المحدود والبحث بالاسم واسم الدخول، والنتيجة غير الموجودة ومسح البحث. يجهز مستخدمين للتجربة فقط ويطابق الكود والاسم والدخول والوظيفة والحالة، ثم يحذف المستخدمين بعد المجموعة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.UsersListPage;

import TestSupport.*;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class UsersListValuesTest extends BasicDataScenarioTest {
    private BasicDataFixtures.Record first, second;

    @BeforeClass(alwaysRun = true)
    public void prepareReadOnlyUserPair() {
        requirePreparedSession();
        basicData().beginScenario();
        first = basicData().user("list-first");
        second = basicData().user("list-second");
        for (var user : List.of(first, second)) {
            var saved = basicData().read(user);
            Assert.assertEquals(saved.get("isAdmin"), Boolean.FALSE);
            Assert.assertEquals(saved.get("isActive"), Boolean.TRUE);
        }
    }

    private UsersListPage list() {
        var page = new UsersListPage(driver);
        page.openList();
        return page;
    }

    private String code(BasicDataFixtures.Record user) {
        return user.values().get("code").toString();
    }

    private void verify(Map<String, String> row, BasicDataFixtures.Record user) {
        DisplayedRowAssertions.text(row, code(user), "الكود");
        DisplayedRowAssertions.text(row, user.name(), "الاسم بالكامل");
        DisplayedRowAssertions.text(row, user.values().get("userName").toString(), "اسم المستخدم");
        DisplayedRowAssertions.text(row, "مستخدم", "الوظيفة");
        DisplayedRowAssertions.text(row, "مفعل", "الحالة");
        Allure.addAttachment(
                "صف مستخدم التجربة الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    @Test
    public void codeSearchShowsOnlyTheRequestedUserAndCorrectColumns() {
        var page = list();
        page.search(code(first));
        verify(page.onlyUser(code(first)), first);
    }

    @Test
    public void fullNameSearchShowsExactOwnedUserIdentityRoleAndStatus() {
        var page = list();
        page.search(first.name());
        verify(page.onlyUser(code(first), "fullName"), first);
    }

    @Test
    public void loginNameSearchExcludesTheOtherOwnedUser() {
        var page = list();
        page.search(second.values().get("userName").toString());
        verify(page.onlyUser(code(second), "userName"), second);
    }

    @Test
    public void missingSearchRemovesThePreviouslyDisplayedOwnedUser() {
        var page = list();
        page.search(code(first));
        verify(page.onlyUser(code(first)), first);
        page.search("QA-MISSING-" + UUID.randomUUID());
        page.waitEmpty();
    }

    @Test
    public void clearingSearchRestoresBothOwnedUsersWithCorrectColumns() {
        var page = list();
        page.search("QA-MISSING-" + UUID.randomUUID());
        page.waitEmpty();
        page.search("");
        page.waitOwnUsers(Set.of(code(first), code(second)));
        verify(page.user(code(first)), first);
        verify(page.user(code(second)), second);
    }
}

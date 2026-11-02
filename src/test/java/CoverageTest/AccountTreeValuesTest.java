/* شرح الملف: يراجع دليل الحسابات ومراكز التكلفة بسجلات مستقلة: يطابق الكود والاسم العربي والإنجليزي والأرصدة الظاهرة، ثم يفحص البحث بالاسم وبالكود والبحث غير الموجود ومسح البحث. كل مراجعة حالة مستقلة مع تنظيف السجلات في نهاية المجموعة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage;
import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage.Kind;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class AccountTreeValuesTest extends BasicDataScenarioTest {
    private final Map<Kind, AccountTreeFixturePair> fixtures = new EnumMap<>(Kind.class);

    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(Kind.values())
                .map(kind -> new Object[] {kind})
                .toArray(Object[][]::new);
    }

    private AccountTreeFixturePair fixture(Kind kind) {
        return fixtures.computeIfAbsent(
                kind, key -> AccountTreeFixturePair.create(basicData(), key));
    }

    private AccountTreePage prepare(Kind kind) {
        var pair = fixture(kind);
        var page = new AccountTreePage(driver, kind);
        page.open();
        page.search("");
        page.awaitOwnedHighlights(List.of(), List.of(pair.target().id(), pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
        Allure.parameter("الشاشة", kind.title);
        return page;
    }

    private void assertDetails(AccountTreePage page, BasicDataFixtures.Record record, String code) {
        page.select(record.id(), record.name());
        Assert.assertEquals(page.field("code"), code, "كود السجل المختار");
        Assert.assertEquals(page.field("arabicName"), record.name(), "الاسم العربي للسجل المختار");
        Assert.assertEquals(
                page.field("englishName"), record.name(), "الاسم الإنجليزي للسجل المختار");
        for (String field : List.of("prevDebit", "prevCredit", "currentDebit", "currentCredit"))
            Assert.assertEquals(
                    new java.math.BigDecimal(page.field(field))
                            .compareTo(java.math.BigDecimal.ZERO),
                    0,
                    "رصيد سجل جديد دون حركات: " + field);
    }

    @Test(dataProvider = "screens")
    public void selectingEachRecordShowsItsOwnCodeNamesAndZeroBalances(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        assertDetails(page, pair.target(), pair.targetCode());
        assertDetails(page, pair.control(), pair.controlCode());
    }

    @Test(dataProvider = "screens")
    public void nameSearchHighlightsOnlyMatchingRoot(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        page.search(pair.target().name());
        page.awaitOwnedHighlights(List.of(pair.target().id()), List.of(pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
        assertDetails(page, pair.target(), pair.targetCode());
    }

    @Test(dataProvider = "screens")
    public void codeSearchHighlightsOnlyMatchingRoot(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        page.search(pair.targetCode());
        page.awaitOwnedHighlights(List.of(pair.target().id()), List.of(pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
        assertDetails(page, pair.target(), pair.targetCode());
    }

    @Test(dataProvider = "screens")
    public void unmatchedSearchDoesNotHighlightEitherRoot(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        page.search(pair.target().name());
        page.awaitOwnedHighlights(List.of(pair.target().id()), List.of(pair.control().id()));
        page.search("no-owned-match-" + UUID.randomUUID());
        page.awaitOwnedHighlights(List.of(), List.of(pair.target().id(), pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
    }

    @Test(dataProvider = "screens")
    public void clearingSearchRemovesHighlightAndKeepsBothRoots(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        page.search(pair.target().name());
        page.awaitOwnedHighlights(List.of(pair.target().id()), List.of(pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
        page.search("");
        page.awaitOwnedHighlights(List.of(), List.of(pair.target().id(), pair.control().id()));
        page.awaitOwnedVisibility(List.of(pair.target().id(), pair.control().id()), List.of());
        assertDetails(page, pair.control(), pair.controlCode());
    }
}

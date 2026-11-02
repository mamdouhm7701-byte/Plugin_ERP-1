/* شرح الملف: يراجع عرض الجدول لدليل الحسابات ومراكز التكلفة: الكود والاسم ونوع الحساب والمستوى والرصيد، وطبيعة الحساب وتأثيره حيث يظهران. يفصل بحث الاسم والكود والبحث غير الموجود ومسح البحث إلى حالات مستقلة، مع تجهيز السجلات وتنظيفها من خلال بيانات التجربة المعتادة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage;
import Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage.Kind;
import Plugin_ERP.Util.DisplayedTableRow;

import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.util.*;

public final class AccountTableValuesTest extends BasicDataScenarioTest {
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
        fixture(kind);
        var page = new AccountTreePage(driver, kind);
        page.open();
        page.showTable();
        page.searchTable("");
        page.awaitTable(rows -> !rows.isEmpty());
        Allure.parameter("الشاشة", kind.title + " — عرض الجدول");
        return page;
    }

    private Map<String, String> findOnly(AccountTreePage page, String query, String code) {
        Allure.step("البحث في الجدول عن " + query + "؛ المطلوب صف واحد كوده " + code);
        page.searchTable(query);
        return page.awaitTable(rows -> DisplayedTableRow.codesMatch(rows, List.of(code)))
                .getFirst();
    }

    private void assertRow(Kind kind, Map<String, String> row, String name, String code) {
        Allure.addAttachment("بيانات صف السجل المطلوب", row.toString());
        Assert.assertEquals(row.get("الكود"), code, "كود نفس السجل في الصف");
        Assert.assertEquals(row.get("اسم الحساب"), name, "اسم السجل في الصف");
        Assert.assertEquals(row.get("نوع الحساب"), "رئيسي", "السجل المجهز رئيسي");
        Assert.assertEquals(row.get("المستوى"), "1", "المستوى الأول");
        Assert.assertEquals(
                new BigDecimal(row.get("الرصيد الحالي").replace(",", ""))
                        .compareTo(BigDecimal.ZERO),
                0,
                "رصيد السجل الجديد دون حركات صفر");
        if (kind == Kind.ACCOUNT) {
            Assert.assertEquals(
                    row.get("طبيعة الحساب"),
                    "Debit",
                    "طبيعة الحساب مدين وتظهر في الجدول باسم Debit");
            Assert.assertEquals(row.get("تأثير الحساب"), "ميزانيه");
        }
    }

    @Test(dataProvider = "screens")
    public void tableShowsEachOwnedRootWithItsTypeLevelAndZeroBalance(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        assertRow(
                kind,
                findOnly(page, pair.targetCode(), pair.targetCode()),
                pair.target().name(),
                pair.targetCode());
        assertRow(
                kind,
                findOnly(page, pair.controlCode(), pair.controlCode()),
                pair.control().name(),
                pair.controlCode());
    }

    @Test(dataProvider = "screens")
    public void nameFilterReturnsOnlyMatchingRootAndItsValues(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        assertRow(
                kind,
                findOnly(page, pair.target().name(), pair.targetCode()),
                pair.target().name(),
                pair.targetCode());
    }

    @Test(dataProvider = "screens")
    public void codeFilterReturnsOnlyMatchingRootAndItsValues(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        assertRow(
                kind,
                findOnly(page, pair.targetCode(), pair.targetCode()),
                pair.target().name(),
                pair.targetCode());
    }

    @Test(dataProvider = "screens")
    public void unmatchedFilterClearsPreviousMatchingRow(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        findOnly(page, pair.target().name(), pair.targetCode());
        page.searchTable("no-table-match-" + UUID.randomUUID());
        page.awaitTable(List::isEmpty);
    }

    @Test(dataProvider = "screens")
    public void clearingFilterRestoresOriginalVisibleTablePage(Kind kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        var original = List.copyOf(page.awaitTable(rows -> !rows.isEmpty()));
        findOnly(page, pair.target().name(), pair.targetCode());
        page.searchTable("");
        page.awaitTable(original::equals);
        Allure.step(
                "عاد نفس صفوف الصفحة التي كانت ظاهرة قبل البحث بنفس أعمدتها وقيمها؛ لا نفترض أن كل"
                        + " السجلات موجودة في صفحة واحدة");
    }
}

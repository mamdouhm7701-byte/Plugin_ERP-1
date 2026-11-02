/* شرح الملف: يراجع البحث بالاسم والبحث غير الموجود ومسح البحث في ست قوائم للبيانات الأساسية، ويطابق صفين في المخازن وجهات الصرف اللتين لا تعرضان بحثًا في النسخة الحالية. كل حالة تطابق كود واسم سجل التجربة ورقم حسابه أو نوع مستنده حيث يظهر، وتمنع بقاء نتيجة قديمة بعد تغيير البحث. فلاتر البنوك لها مجموعة مستقلة ولا تتكرر هنا. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.System_Modules.Login.BasicData.BasicMasterListPage;
import Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest.Master;
import Plugin_ERP.Util.DisplayedTableRow;

import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class BasicMasterFilterValuesTest extends BasicDataScenarioTest {
    private record Pair(BasicMasterFixture target, BasicMasterFixture control) {}

    private final Map<Master, Pair> fixtures = new EnumMap<>(Master.class);

    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(Master.values())
                .filter(
                        kind ->
                                !EnumSet.of(Master.BANK, Master.STORE, Master.DESTINATION)
                                        .contains(kind))
                .map(kind -> new Object[] {kind})
                .toArray(Object[][]::new);
    }

    private Pair fixture(Master kind) {
        return fixtures.computeIfAbsent(
                kind,
                key -> {
                    String label = "filter-" + kind.name().toLowerCase(Locale.ROOT);
                    var first =
                            BasicMasterFixture.create(basicData(), kind, label + "-first", label);
                    var second =
                            BasicMasterFixture.create(basicData(), kind, label + "-other", label);
                    Assert.assertNotEquals(
                            first.code(), second.code(), "كودان مختلفان لسجلَي التجربة");
                    return new Pair(first, second);
                });
    }

    private BasicMasterListPage prepare(Master kind) {
        fixture(kind);
        var page = new BasicMasterListPage(driver, kind.route, kind.nameColumn);
        page.open();
        page.search("");
        page.awaitRows(rows -> !rows.isEmpty());
        Allure.parameter("الشاشة", kind.title);
        return page;
    }

    private Map<String, String> targetOnly(BasicMasterListPage page, Pair pair) {
        Allure.step(
                "البحث بالاسم الكامل "
                        + pair.target.record().name()
                        + "؛ المطلوب كوده "
                        + pair.target.code()
                        + " دون سجل المقارنة "
                        + pair.control.record().name());
        page.search(pair.target.record().name());
        return page.awaitRows(
                        rows -> DisplayedTableRow.codesMatch(rows, List.of(pair.target.code())))
                .getFirst();
    }

    private void assertRecord(Master kind, Map<String, String> row, BasicMasterFixture expected) {
        Assert.assertEquals(row.get("الكود"), expected.code(), "كود نفس السجل");
        Assert.assertEquals(
                row.get(kind.nameColumn), expected.record().name(), "اسم السجل تحت عموده الصحيح");
        if (expected.account() != null)
            Assert.assertEquals(
                    row.get("رقم الحساب"),
                    expected.account().values().get("code").toString(),
                    "رقم الحساب المرتبط بسجل البحث");
        if (kind == Master.STATUS)
            Assert.assertEquals(row.get("نوع المستند"), "", "حالة التجربة أنشئت دون نوع مستند");
    }

    @Test(dataProvider = "screens")
    public void exactNameFilterReturnsOnlyOwnedRecordWithItsValues(Master kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        assertRecord(kind, targetOnly(page, pair), pair.target);
    }

    @Test(dataProvider = "screens")
    public void unmatchedSearchRemovesPreviousOwnedResult(Master kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        targetOnly(page, pair);
        page.search("no-basic-result-" + UUID.randomUUID());
        page.awaitRows(List::isEmpty);
    }

    @Test(dataProvider = "screens")
    public void clearingSearchRestoresOriginalVisibleRows(Master kind) {
        var page = prepare(kind);
        var pair = fixture(kind);
        var original = List.copyOf(page.awaitRows(rows -> !rows.isEmpty()));
        targetOnly(page, pair);
        page.search("");
        page.awaitRows(original::equals);
        Allure.step(
                "عاد نفس صفوف الصفحة الأصلية بقيم الأعمدة قبل البحث، دون افتراض ظهور كل السجلات في"
                        + " صفحة واحدة");
    }

    @DataProvider
    public Object[][] displayOnlyScreens() {
        return new Object[][] {{Master.STORE}, {Master.DESTINATION}};
    }

    @Test(dataProvider = "displayOnlyScreens")
    public void bothOwnedRowsShowCorrectValuesInListsWithoutSearch(Master kind) {
        var pair = fixture(kind);
        var page = new BasicMasterListPage(driver, kind.route, kind.nameColumn);
        page.open();
        Allure.parameter("الشاشة", kind.title + " — استعراض دون خانة بحث");
        var rows =
                page.awaitRows(
                        current ->
                                List.of(pair.target, pair.control).stream()
                                        .allMatch(
                                                record ->
                                                        current.stream()
                                                                        .filter(
                                                                                row ->
                                                                                        record.code()
                                                                                                .equals(
                                                                                                        row
                                                                                                                .get(
                                                                                                                        "الكود")))
                                                                        .count()
                                                                == 1));
        for (var record : List.of(pair.target, pair.control)) {
            Allure.step(
                    "مطابقة كود "
                            + record.code()
                            + " والاسم "
                            + record.record().name()
                            + " وقيم نفس الصف دون استخدام بحث غير موجود في الشاشة");
            var row =
                    rows.stream()
                            .filter(value -> record.code().equals(value.get("الكود")))
                            .findFirst()
                            .orElseThrow();
            assertRecord(kind, row, record);
        }
    }
}

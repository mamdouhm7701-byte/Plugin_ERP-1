/* شرح الملف: يراجع كود واسم مجموعة الحسابات في صف الاستعراض الصحيح، ويثبت ظهور مجموعتين مختلفتين ببياناتهما بدل الاكتفاء بفتح القائمة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;

import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class AccountGroupListValuesTest extends BasicDataScenarioTest {
    @Test
    public void eachOwnedGroupShowsItsOwnCodeAndName() {
        var first = basicData().fixture("list-group-one", "AccountGroups", Map.of());
        var second = basicData().fixture("list-group-two", "AccountGroups", Map.of());
        var firstCode = basicData().read(first).get("code");
        var secondCode = basicData().read(second).get("code");
        Assert.assertNotNull(firstCode);
        Assert.assertNotNull(secondCode);
        Assert.assertNotEquals(firstCode, secondCode, "كودان مختلفان لمجموعتي التجربة");
        var page = new ScreenPage(driver);
        page.open("accountGroups", "مجموعات الحسابات");
        for (var entry : List.of(Map.entry(first, firstCode), Map.entry(second, secondCode))) {
            Allure.step(
                    "مطابقة مجموعة الحسابات "
                            + entry.getKey().name()
                            + " وكودها "
                            + entry.getValue()
                            + " في نفس الصف");
            var row = DisplayedTableRow.findByText(driver, "اسم المجموعة", entry.getKey().name());
            Assert.assertEquals(
                    row.get("اسم المجموعة"), entry.getKey().name(), "اسم المجموعة في الاستعراض");
            Assert.assertEquals(
                    row.get("الكود"), entry.getValue().toString(), "كود نفس المجموعة في الاستعراض");
        }
    }
}

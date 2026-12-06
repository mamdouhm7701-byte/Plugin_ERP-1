/* شرح الملف: يراجع أن ملفات القيود والمستخدمين تختار حالات البيانات المحددة لكل شاشة مرة واحدة فقط، وتبقيها خارج التشغيل السريع والتوازي غير المؤهل. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class SavedContentSuiteSelectionTest {
    private static final Map<String, Set<String>> METHODS =
            Map.of(
                    "GenralAccountantTest.VoucherContentTest",
                            Set.of(
                                    "printedVoucherMatchesBothAccountsLineNotesAndIndependentTotals",
                                    "savedBalancedVoucherShowsItsExactDateValueAndNotes",
                                    "reopeningRetainsBothAccountsAmountsAndLineNotes",
                                    "editingUpdatesTheSameVoucherAndItsVisibleAmount",
                                    "deletingOneVoucherKeepsTheSeparateOwnedComparison"),
                    "CoverageTest.UsersListValuesTest",
                            Set.of(
                                    "codeSearchShowsOnlyTheRequestedUserAndCorrectColumns",
                                    "fullNameSearchShowsExactOwnedUserIdentityRoleAndStatus",
                                    "loginNameSearchExcludesTheOtherOwnedUser",
                                    "missingSearchRemovesThePreviouslyDisplayedOwnedUser",
                                    "clearingSearchRestoresBothOwnedUsersWithCorrectColumns"));

    @Test
    public void selectsEachContentMethodExactlyOnceInItsReviewAndModule() throws Exception {
        var files =
                Map.of(
                        "GenralAccountantTest.VoucherContentTest",
                        List.of(
                                "additional/internal/reviews/modules/accounting/journal-voucher-content-review-testng.xml",
                                "additional/internal/reviews/modules/accounting/general-accounting-testng.xml"),
                        "CoverageTest.UsersListValuesTest",
                        List.of(
                                "additional/internal/reviews/modules/settings/users-list-review-testng.xml",
                                "additional/internal/reviews/modules/settings/coverage-expansion-testng.xml"));
        for (var entry : files.entrySet())
            for (String file : entry.getValue()) {
                var found =
                        entries(file).stream()
                                .filter(c -> c.getName().equals(entry.getKey()))
                                .toList();
                Assert.assertEquals(found.size(), 1);
                var methods =
                        found.getFirst().getIncludedMethods().stream()
                                .map(org.testng.xml.XmlInclude::getName)
                                .toList();
                Assert.assertEquals(methods.size(), METHODS.get(entry.getKey()).size());
                Assert.assertEquals(Set.copyOf(methods), METHODS.get(entry.getKey()));
            }
    }

    @Test
    public void keepsOwnedContentClassesExclusiveAndOutOfQuickSuites() throws Exception {
        for (String type : METHODS.keySet()) {
            Assert.assertFalse(BranchIsolationListener.independent(type));
            for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
                Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(type)));
        }
    }

    private List<XmlClass> entries(String file) throws Exception {
        var out = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}

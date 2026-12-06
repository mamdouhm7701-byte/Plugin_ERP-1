/* شرح الملف: يثبت وجود مراجعات استعراض الوحدات الأربع في ملفها المستقل ومجموعة الأصناف، مع عدم إضافتها للحزم السريعة أو التشغيل المتوازي. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class UnitListFilterSuiteSelectionTest {
    private static final String TYPE = "ProductsTest.UnitListFilterValuesTest";

    @Test
    public void selectsFourIndependentUnitListCasesOnceInFocusedAndProductSuites()
            throws Exception {
        var methods =
                Arrays.stream(Class.forName(TYPE).getDeclaredMethods())
                        .filter(m -> m.isAnnotationPresent(org.testng.annotations.Test.class))
                        .map(java.lang.reflect.Method::getName)
                        .collect(java.util.stream.Collectors.toSet());
        Assert.assertEquals(
                methods,
                Set.of(
                        "listMatchesCodesAndNamesOfBothOwnedUnits",
                        "exactNameSearchKeepsOnlySelectedOwnedUnit",
                        "missingNameSearchRemovesBothPreviouslyVisibleUnits",
                        "clearingSearchRestoresBothUnitsWithCorrectCodes"));
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/products/unit-list-filter-review-testng.xml",
                        "additional/internal/reviews/modules/products/products-testng.xml"))
            Assert.assertEquals(
                    classes(file).stream().filter(c -> c.getName().equals(TYPE)).count(), 1L, file);
    }

    @Test
    public void remainsExclusiveAndDoesNotChangeQuickSuites() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(
                    classes(file).stream().anyMatch(c -> c.getName().equals(TYPE)), file);
    }

    private List<org.testng.xml.XmlClass> classes(String file) throws Exception {
        return new Parser("src/test/resources/" + file)
                .parseToList().stream()
                        .flatMap(s -> s.getTests().stream())
                        .flatMap(t -> t.getXmlClasses().stream())
                        .toList();
    }
}

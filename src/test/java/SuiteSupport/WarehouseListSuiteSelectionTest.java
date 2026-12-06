/* شرح الملف: يتأكد أن ملف مراجعة استعراض المخازن يشغل حالة الصف لكل واحدة من الحركات الخمس مرة واحدة، وأن مجموعة المخازن الأصلية ما زالت تختار هذه الكلاسات. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class WarehouseListSuiteSelectionTest {
    @Test
    public void selectsOneExistingListCasePerWarehouseKind() throws Exception {
        var expected =
                Set.of(
                        "StoreTest.AdditionOrderTest",
                        "StoreTest.ExchangeOrderTest",
                        "StoreTest.ManufacturingTest",
                        "StoreTest.TransBetweenStoreTest",
                        "StoreTest.DamageAdjustmentTest");
        var classes =
                entries(
                        "additional/internal/reviews/modules/inventory/warehouse-list-values-review-testng.xml");
        Assert.assertEquals(classes.size(), 5);
        Assert.assertEquals(
                classes.stream()
                        .map(XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                expected);
        for (var entry : classes)
            Assert.assertEquals(
                    entry.getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("SM_ListStructure"));
        var original = entries("additional/internal/reviews/modules/inventory/store-testng.xml");
        for (String name : expected)
            Assert.assertEquals(
                    original.stream().filter(c -> c.getName().equals(name)).count(), 1L);
    }

    private List<XmlClass> entries(String file) throws Exception {
        var entries = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) entries.addAll(test.getXmlClasses());
        return entries;
    }
}

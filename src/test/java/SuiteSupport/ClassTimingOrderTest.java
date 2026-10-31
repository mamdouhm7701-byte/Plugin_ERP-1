/* شرح الملف: يراجع ترتيب الأطول أولًا، وثبات الترتيب دون تاريخ، واستبعاد مدد التشغيل الفاشلة. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;

public final class ClassTimingOrderTest {
    @Test
    public void longerClassesStartFirstWithoutDroppingClasses() {
        String a = NavigationSample.class.getName(),
                b = SlowSample.class.getName(),
                c = UnknownSample.class.getName();
        var classes = new ArrayList<>(List.of(new XmlClass(a), new XmlClass(b), new XmlClass(c)));
        ClassTimingOrder.sort(classes, Map.of(a, 10.0, b, 100.0));
        Assert.assertEquals(classes.stream().map(XmlClass::getName).toList(), List.of(b, a, c));
    }

    @Test
    public void missingHistoryPreservesOrder() {
        var classes =
                new ArrayList<>(
                        List.of(
                                new XmlClass(NavigationSample.class),
                                new XmlClass(SlowSample.class)));
        var before = List.copyOf(classes);
        ClassTimingOrder.sort(classes, Map.of());
        Assert.assertEquals(classes, before);
    }

    @Test
    public void failedClassDurationIsNotUsed() throws Exception {
        Path file = Files.createTempFile("timings-", ".json");
        try {
            Files.writeString(
                    file,
                    """
   {"measurements":[{"operation":"invocation","target":"good.Class.test","totalMilliseconds":120,"failedCalls":0},
   {"operation":"invocation","target":"bad.Class.test","totalMilliseconds":1000,"failedCalls":1},
   {"operation":"DELETE","target":"bad.Class","totalMilliseconds":9000,"failedCalls":0}]}
   """);
            Assert.assertEquals(ClassTimingOrder.read(file), Map.of("good.Class", 120.0));
        } finally {
            Files.delete(file);
        }
    }

    public static class NavigationSample {}

    public static class SlowSample {}

    public static class UnknownSample {}
}

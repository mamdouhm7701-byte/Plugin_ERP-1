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

    @Test
    public void latestPilotDoesNotReplaceMatchingHistoryForAnotherClass() throws Exception {
        Path root = Files.createTempDirectory("class-timing-history-");
        String wide = WideSample.class.getName(), small = SmallSample.class.getName();
        try {
            history(root, "earlier", 1000, row(wide, "first", 60, 0), row(wide, "second", 40, 0));
            history(root, "pilot", 2000, row(wide, "first", 1, 0), row(small, "only", 25, 0));
            history(root, "failed", 3000, row(wide, "first", 300, 0), row(wide, "second", 500, 1));
            var invalid =
                    Files.createDirectories(root.resolve("invalid"))
                            .resolve("performance-completed.json");
            Files.writeString(invalid, "{");
            Files.setLastModifiedTime(invalid, java.nio.file.attribute.FileTime.fromMillis(4000));

            var classes =
                    new ArrayList<>(
                            List.of(
                                    new XmlClass(SmallSample.class),
                                    new XmlClass(WideSample.class)));
            var times = ClassTimingOrder.recentTimings(root, classes);
            Assert.assertEquals(times, Map.of(wide, 100.0, small, 25.0));
            ClassTimingOrder.sort(classes, times);
            Assert.assertEquals(
                    classes.stream().map(XmlClass::getName).toList(), List.of(wide, small));

            var selected = new XmlClass(WideSample.class);
            selected.setIncludedMethods(List.of(new org.testng.xml.XmlInclude("first")));
            Assert.assertEquals(
                    ClassTimingOrder.recentTimings(
                            root, List.of(selected, new XmlClass(SmallSample.class))),
                    Map.of(wide, 1.0, small, 25.0));
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
                    Files.delete(path);
            }
        }
    }

    @SafeVarargs
    private static void history(Path root, String name, long time, Map<String, Object>... rows)
            throws Exception {
        Path file =
                Files.createDirectories(root.resolve(name)).resolve("performance-completed.json");
        Files.writeString(
                file, new org.json.JSONObject(Map.of("measurements", List.of(rows))).toString());
        Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(time));
    }

    private static Map<String, Object> row(String type, String method, int millis, int failed) {
        return Map.of(
                "operation",
                "invocation",
                "phase",
                "execution",
                "target",
                type + "." + method,
                "calls",
                1,
                "failedCalls",
                failed,
                "totalMilliseconds",
                millis);
    }

    public static class WideSample {
        @Test
        public void first() {}

        @Test
        public void second() {}
    }

    public static class SmallSample {
        @Test
        public void only() {}
    }

    public static class NavigationSample {}

    public static class SlowSample {}

    public static class UnknownSample {}
}

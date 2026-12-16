/* شرح الملف: ترتيب الحالات في التقرير حسب القسم والشاشة.
 */
package Plugin_ERP.Util.Allur;

import io.qameta.allure.Description;
import io.qameta.allure.Story;
import io.qameta.allure.model.Label;
import io.qameta.allure.model.TestResult;
import java.lang.reflect.Method;
import org.testng.annotations.Test;

public final class ScenarioReportCatalog {
    private ScenarioReportCatalog() {}

    public record Entry(String module, String screen) {}

    public static Entry screenFor(String className) {
        return switch (className) {
            case null -> null;
            case "SpecialSalesTest.RestaurantProfitReportTest" ->
                    new Entry("المطاعم", "تقرير أرباح المطاعم والضريبة الإضافية");
            case "Purches.PurchaseListFilterValuesTest" ->
                    new Entry("المشتريات", "استعراض المشتريات");
            case "StoreTest.StoreCodeFilterValuesTest" ->
                    new Entry("المخازن", "استعراض حركات المخازن");
            case "StoreTest.InventoryReportContentTest" -> new Entry("المخازن", "تقارير الجرد");
            case "Invoice.SalesReportContentTest" -> new Entry("المبيعات", "تقارير المبيعات");
            default ->
                    ScenarioScreenRegistry.SCREENS.getOrDefault(
                            className,
                            ScenarioScreenRegistryCoverage.SCREENS.getOrDefault(
                                    className, CostScenarioScreenRegistry.SCREENS.get(className)));
        };
    }

    public static void apply(TestResult test, String className, Method method) {
        Entry entry = screenFor(className);
        if (entry == null) return;
        label(test, "parentSuite", entry.module());
        label(test, "suite", entry.screen());
        label(test, "subSuite", "حالات الاختبار");
        label(test, "package", entry.module() + "." + entry.screen());
        label(test, "javaClass", className);
        if (method == null) return;
        Story story = method.getAnnotation(Story.class);
        Test annotation = method.getAnnotation(Test.class);
        String name = story == null ? "" : compact(story.value());
        if (name.isBlank() && annotation != null) name = compact(annotation.description());
        if (name.isBlank()) name = humanize(method.getName());
        String plainTitle = ScenarioCaseDescriptions.title(className, method.getName());
        if (plainTitle != null && !plainTitle.isBlank()) name = plainTitle;
        test.setName(shorten(name, 160));
        label(test, "javaMethod", method.getName());
        label(test, "testMethod", test.getName());
        Description description = method.getAnnotation(Description.class);
        if (description != null && !compact(description.value()).isBlank())
            test.setDescription(shorten(compact(description.value()), 600));
        String explanation = ScenarioCaseDescriptions.html(className, method.getName());
        if (explanation != null) test.setDescriptionHtml(explanation);
    }

    private static void label(TestResult test, String name, String value) {
        test.getLabels().removeIf(label -> name.equals(label.getName()));
        test.getLabels().add(new Label().setName(name).setValue(value));
    }

    private static String compact(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    private static String humanize(String name) {
        return compact(name.replaceAll("([a-z0-9])([A-Z])", "$1 $2").replaceAll("[_-]+", " "));
    }

    private static String shorten(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 1).stripTrailing() + "…";
    }
}

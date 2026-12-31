package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.testng.xml.XmlSuite;
import org.testng.xml.internal.Parser;

/** Studio integration for the existing independent HR lifecycle. */
final class StudioHrRun {
    static final String REGRESSION = "additional/internal/reviews/hr/hr-regression-testng.xml";
    static final String E2E = "additional/internal/reviews/hr/hr-e2e-testng.xml";
    static final String MODULE = "شؤون الموظفين";
    private static final Map<String, String> LEVELS =
            Map.of(
                    REGRESSION,
                    "شؤون الموظفين — ريجريشن",
                    "additional/internal/reviews/hr/hr-review-testng.xml",
                    "شؤون الموظفين — مراجعة",
                    E2E,
                    "شؤون الموظفين — رحلات كاملة");

    private StudioHrRun() {}

    static boolean isHr(String path) {
        return LEVELS.containsKey(path)
                || path.startsWith("suites/hr/screens/")
                || path.startsWith("additional/internal/reviews/hr/");
    }

    static Optional<String> companion(String level) {
        return Optional.ofNullable(
                switch (level) {
                    case "Smoke", "XML:suites/levels/smoke-testng.xml" ->
                            "suites/hr/levels/smoke-testng.xml";
                    case "Sanity", "XML:suites/levels/sanity-testng.xml" ->
                            "suites/hr/levels/sanity-testng.xml";
                    case "E2E", "XML:suites/levels/e2e-testng.xml" -> E2E;
                    case "Regression", "XML:suites/levels/regression-testng.xml" -> REGRESSION;
                    default -> null;
                });
    }

    static List<XmlSuiteCatalog.Entry> entries(Path project) {
        var resources = project.resolve("src/test/resources");
        var entries = new ArrayList<XmlSuiteCatalog.Entry>();
        LEVELS.forEach(
                (path, label) -> {
                    if (Files.isRegularFile(resources.resolve(path)))
                        entries.add(new XmlSuiteCatalog.Entry(path, description(), label, MODULE));
                });
        SuiteOrganization.entries(project)
                .forEach(
                        (path, entry) -> {
                            if (isHr(path) && Files.isRegularFile(resources.resolve(path)))
                                entries.add(
                                        new XmlSuiteCatalog.Entry(
                                                path,
                                                description()
                                                        + " عدد الحالات المفهرسة: "
                                                        + entry.getInt("count"),
                                                entry.getString("label"),
                                                MODULE));
                        });
        return entries.stream().sorted(Comparator.comparing(XmlSuiteCatalog.Entry::label)).toList();
    }

    private static String description() {
        return "اختبارات شؤون الموظفين على حساب التجربة المختار.";
    }

    static List<XmlSuite> plan(Path project, String path) throws Exception {
        boolean companion =
                List.of("suites/hr/levels/smoke-testng.xml", "suites/hr/levels/sanity-testng.xml")
                        .contains(path);
        if (!companion && entries(project).stream().noneMatch(entry -> entry.path().equals(path)))
            throw new IllegalArgumentException("اختار حزمة شؤون موظفين من الدليل");
        var suites =
                new Parser(project.resolve("src/test/resources").resolve(path).toString())
                        .parseToList();
        var methods = BusinessRegressionMatrix.methods(suites);
        if (methods.isEmpty()
                || methods.stream().anyMatch(m -> !m.startsWith("HumanResourcesTest.")))
            throw new IllegalStateException("حزمة شؤون الموظفين لازم تضم حالات HR فقط");
        XmlSuiteCatalog.sequential(suites);
        return suites;
    }

    static List<XmlSuite> planRun(
            Path project, BusinessRunDialog.Selection choice, Path output, boolean includeHr)
            throws Exception {
        String level = choice.level();
        if (level.startsWith("XML:") && isHr(level.substring(4)))
            return plan(project, level.substring(4));
        // GitHub validates the plan before the listener installs the target's runtime properties.
        boolean hesba =
                Plugin_ERP.Util.HesbaProduct.isHesbaUrl(choice.target().description().get("url"));
        var suites =
                BusinessRunSuites.plan(
                        project, choice.business(), level, choice.workers(), output, hesba);
        if (!includeHr) return suites;
        var hr = companion(level);
        if (hr.isEmpty()) return suites;
        var combined = new ArrayList<>(suites);
        combined.addAll(plan(project, hr.orElseThrow()));
        return combined;
    }
}

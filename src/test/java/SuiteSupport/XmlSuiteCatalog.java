/* شرح الملف: يعرض ملفات تشغيل الواجهة مع وصف محتواها ويمنع اختيار ملفات داخلية أو خارج المشروع. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.testng.xml.*;
import org.testng.xml.internal.Parser;

final class XmlSuiteCatalog {
    static final String SALES_POLICY_REVIEW =
            "additional/internal/reviews/modules/sales/sales-invoice-policy-review-testng.xml";
    static final String SALES_POLICY_MATRIX =
            "additional/internal/reviews/modules/sales/sales-invoice-policy-matrix-testng.xml";
    static final String INVOICE_REVIEW =
            "additional/internal/reviews/modules/sales/invoice-tax-review-testng.xml";

    record Entry(String path, String description, String label, String module) {
        Entry(String path, String description) {
            this(path, description, Path.of(path).getFileName().toString(), reviewModule(path));
        }

        public String toString() {
            return label + " — " + path;
        }
    }

    private XmlSuiteCatalog() {}

    private static String reviewModule(String path) {
        String[] parts = path.split("/");
        if (parts.length < 4 || !path.contains("/reviews/")) return "أدوات متقدمة";
        return switch (parts[2]) {
            case "sales" -> "المبيعات";
            case "purchases" -> "المشتريات";
            case "inventory" -> "المخازن";
            case "finance" -> "الحركات المالية";
            case "accounting" -> "الحسابات العامة";
            case "dealers" -> "المتعاملون";
            case "products" -> "الأصناف";
            case "basic-data" -> "البيانات الأساسية";
            case "settings" -> "الإعدادات والصلاحيات";
            case "point-of-sale" -> "نقاط البيع";
            case "restaurant" -> "بيزنس المطاعم";
            case "concrete" -> "بيزنس الخرسانة";
            case "carshowroom" -> "بيزنس معرض السيارات";
            case "construction" -> "بيزنس المقاولات";
            default -> "مراجعات مشتركة";
        };
    }

    static List<Entry> load(Path project) {
        return load(project, false);
    }

    static List<Entry> loadInternal(Path project) {
        return load(project, true);
    }

    private static List<Entry> load(Path project, boolean includeInternal) {
        if (Boolean.getBoolean("costv2.localOnly")) {
            return SuiteOrganization.entries(project).values().stream()
                    .map(
                            e ->
                                    new Entry(
                                            e.getString("path"),
                                            SuiteOrganization.description(e),
                                            e.getString("label"),
                                            e.getString("module")))
                    .toList();
        }
        Path resources = project.toAbsolutePath().normalize().resolve("src/test/resources");
        var organized = SuiteOrganization.entries(project.toAbsolutePath().normalize());
        try (var paths = Files.walk(resources)) {
            return paths.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith("testng.xml"))
                    .map(resources::relativize)
                    .map(p -> p.toString().replace('\\', '/'))
                    .filter(XmlSuiteCatalog::selectable)
                    .filter(p -> includeInternal || organized.containsKey(p))
                    .sorted()
                    .map(
                            p ->
                                    organized.containsKey(p)
                                            ? new Entry(
                                                    p,
                                                    SuiteOrganization.description(organized.get(p)),
                                                    organized.get(p).getString("label"),
                                                    organized.get(p).getString("module"))
                                            : p.equals(SALES_POLICY_REVIEW)
                                                    ? new Entry(
                                                            p,
                                                            XmlLegacySuiteDescriptions.describe(
                                                                    resources.resolve(p), p),
                                                            "مراجعة الفواتير — ٦ تركيبات",
                                                            "المبيعات")
                                                    : new Entry(
                                                            p,
                                                            XmlLegacySuiteDescriptions.describe(
                                                                    resources.resolve(p), p)))
                    .sorted(
                            Comparator.comparingInt((Entry e) -> rank(e.path()))
                                    .thenComparing(Entry::module)
                                    .thenComparing(Entry::label))
                    .toList();
        } catch (Exception failure) {
            throw new IllegalStateException("تعذر قراءة ملفات التشغيل", failure);
        }
    }

    private static int rank(String path) {
        int level =
                List.of(
                                "suites/levels/smoke-testng.xml",
                                "suites/levels/sanity-testng.xml",
                                "suites/levels/e2e-testng.xml",
                                "suites/levels/regression-testng.xml")
                        .indexOf(path);
        return level >= 0
                ? level
                : path.startsWith("suites/modules/")
                        ? 10
                        : path.startsWith("suites/business/") ? 20 : 30;
    }

    private static boolean selectable(String path) {
        return !path.startsWith("hr-")
                && !path.startsWith("suites/hr/")
                // Sprint files hold rounds, not cases; SprintMatrixListener lists and runs them.
                && !path.startsWith(SprintMatrixListener.FOLDER)
                && (!path.contains("/internal/")
                        || path.startsWith("additional/internal/reviews/")
                        || path.equals("additional/internal/sales-list-all-activities-testng.xml"))
                && !path.contains("/legacy/")
                && !path.contains("interactive")
                && !path.equals("ci-testng.xml")
                && !path.equals(SalesListActivityMatrixListener.FILE)
                && !path.equals("rerun-failed-testng.xml")
                && !path.equals(SALES_POLICY_MATRIX)
                && !path.contains("refactor")
                && !path.contains("fixture-lifecycle")
                && !path.contains("browser-isolation");
    }

    static List<XmlSuite> plan(Path project, String selected, int workers, Path output)
            throws Exception {
        if (Boolean.getBoolean("costv2.localOnly") && !RunCodeFingerprint.isCostV2Path(selected))
            throw new IllegalArgumentException(
                    "The isolated Cost V2 workspace cannot plan ERP/HR suites");
        if (RunCodeFingerprint.isCostV2Path(selected) && !Boolean.getBoolean("costv2.localOnly"))
            throw new IllegalArgumentException(
                    "Cost V2 is available only in its isolated workspace");
        String canonical = SuiteOrganization.canonicalPath(project, selected);
        if (!canonical.equals(selected)) return plan(project, canonical, workers, output);
        if (workers < 1 || workers > 6) throw new IllegalArgumentException("Choose 1–6 browsers");
        if (selected.contains("|"))
            return XmlSuiteSelections.combine(project, selected, workers, output);
        if (selected.startsWith("suites/levels/")) {
            String level = selected.substring("suites/levels/".length()).replace("-testng.xml", "");
            String name =
                    switch (level) {
                        case "smoke" -> "Smoke";
                        case "sanity" -> "Sanity";
                        case "e2e" -> "E2E";
                        case "regression" -> "Regression";
                        default -> throw new IllegalArgumentException("Unknown level");
                    };
            return NativeInteractiveSuiteListener.buildSuites(project, name, workers, output);
        }
        var entry =
                load(project, true).stream()
                        .filter(e -> e.path().equals(selected))
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "ملف التشغيل غير موجود في القائمة"));
        Path file =
                project.toAbsolutePath()
                        .normalize()
                        .resolve("src/test/resources")
                        .resolve(entry.path());
        if (RunCodeFingerprint.isCostV2Path(selected))
            file =
                    project.toAbsolutePath()
                            .normalize()
                            .resolve("CostCalculationV2/cost-stock-v2-testng.xml");
        if (selected.startsWith("CostCalculationV2/suites/"))
            file = project.toAbsolutePath().normalize().resolve(selected);
        var suites = new Parser(file.toString()).parseToList();
        // Preserve parameters, method filters, suite listeners and ordering. XML runs are
        // sequential initially.
        sequential(suites);
        boolean parallelReview =
                (selected.equals(INVOICE_REVIEW) || selected.equals(SALES_POLICY_REVIEW))
                        && workers > 1
                        && parallelReviewEnabled()
                        && suites.stream().allMatch(XmlSuiteCatalog::canPartition);
        if (parallelReview)
            suites = BusinessSuiteScheduling.partition(suites, Math.min(2, workers));
        if (selected.startsWith("suites/")
                && !selected.contains("/reviews/")
                && workers > 1
                && suites.stream()
                        .allMatch(
                                s ->
                                        s.getTests().stream()
                                                .allMatch(t -> t.getLocalParameters().isEmpty())))
            suites = BusinessSuiteScheduling.partition(suites, workers);
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("xml-selection.json"),
                new org.json.JSONObject(
                                Map.of(
                                        "xml",
                                        entry.path(),
                                        "description",
                                        entry.description(),
                                        "requestedBrowsers",
                                        workers,
                                        "selectedBrowsers",
                                        RunSettingsEvidence.plannedBrowsers(suites),
                                        "reason",
                                        parallelReview
                                                ? "Independent invoice review classes may run"
                                                        + " together; POS and restaurant remain"
                                                        + " exclusive; tax policies remain sequential"
                                                : "Planned browser ceiling; not measured"
                                                        + " utilization"))
                        .toString(2));
        return suites;
    }

    static boolean parallelReviewEnabled() {
        return Boolean.parseBoolean(System.getProperty("xml.review.parallel", "true"));
    }

    private static boolean canPartition(XmlSuite suite) {
        return suite.getChildSuites().isEmpty()
                && suite.getParameters().isEmpty()
                && suite.getListeners().stream()
                        .allMatch(name -> name.equals(BranchIsolationListener.class.getName()))
                && suite.getTests().stream()
                        .allMatch(
                                test ->
                                        test.getIncludedGroups().isEmpty()
                                                && test.getExcludedGroups().isEmpty()
                                                && test.getLocalParameters().isEmpty());
    }

    static void sequential(List<XmlSuite> suites) {
        for (var suite : suites) {
            suite.setParallel(XmlSuite.ParallelMode.NONE);
            suite.setThreadCount(1);
            suite.setDataProviderThreadCount(1);
            for (var test : suite.getTests()) {
                test.setParallel(XmlSuite.ParallelMode.NONE);
                test.setThreadCount(1);
            }
            sequential(suite.getChildSuites());
        }
    }
}

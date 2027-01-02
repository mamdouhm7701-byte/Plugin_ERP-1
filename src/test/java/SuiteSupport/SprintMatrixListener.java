/* شرح الملف: يشغل كروت الاسبرنت من ملف واحد، وكل جولة بفرع مستقل وإعدادات النشاط المطلوبة لكروتها. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.*;
import java.util.*;
import org.testng.xml.XmlSuite;
import org.testng.xml.internal.Parser;

public class SprintMatrixListener extends BusinessMatrixSuiteListener {
    static final String FOLDER = "suites/sprints/";
    private static final String PATH = "suites/sprints/[a-z0-9-]+-testng[.]xml";

    private final Map<BusinessRegressionMatrix.Round, List<String>> sources =
            new IdentityHashMap<>();
    private String sprint;

    /** IntelliJ reads the sprint from the XML it is running. */
    public SprintMatrixListener() {}

    SprintMatrixListener(String sprint) {
        this.sprint = sprint;
    }

    record Scope(BusinessRunRequest business, List<String> suites) {}

    static boolean isSprint(String path) {
        return path.matches(PATH);
    }

    static List<XmlSuiteCatalog.Entry> entries(Path project) {
        Path folder = project.resolve("src/test/resources").resolve(FOLDER);
        if (Boolean.getBoolean("costv2.localOnly") || !Files.isDirectory(folder)) return List.of();
        try (var files = Files.list(folder)) {
            return files.map(file -> FOLDER + file.getFileName())
                    .filter(SprintMatrixListener::isSprint)
                    .sorted(Comparator.reverseOrder())
                    .map(
                            path ->
                                    new XmlSuiteCatalog.Entry(
                                            path,
                                            "يشغّل كروت الاسبرنت جولة بعد جولة، بفرع مستقل لكل"
                                                    + " جولة، بمتصفح واحد. النشاط والضريبة"
                                                    + " والخصم والجرد محددين داخل ملف الاسبرنت.",
                                            parse(project, path).getName(),
                                            "الاسبرنتات"))
                    .toList();
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("تعذر قراءة ملفات الاسبرنت", failure);
        }
    }

    private static XmlSuite parse(Path project, String path) {
        try {
            return new Parser(project.resolve("src/test/resources").resolve(path).toString())
                    .parseToList()
                    .getFirst();
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("تعذر قراءة ملف الاسبرنت: " + path, failure);
        }
    }

    /** Direct-sale, direct-purchase and cost choices follow the person's selection. */
    static List<Scope> scopes(Path project, String sprint, BusinessRunRequest first) {
        if (!isSprint(sprint)) throw new IllegalArgumentException("ملف اسبرنت غير معروف");
        var result = new ArrayList<Scope>();
        for (var test : parse(project, sprint).getTests()) {
            var business =
                    new BusinessRunRequest(
                            ActivityType.valueOf(test.getParameter("activity")),
                            DiscountLevel.valueOf(test.getParameter("discount")),
                            TaxPolicy.valueOf(test.getParameter("tax")),
                            StocktakingMethod.valueOf(test.getParameter("stocktaking")),
                            false,
                            first.directSales(),
                            first.directPurchases(),
                            first.costPolicy());
            var suites =
                    Arrays.stream(test.getParameter("suites").split(","))
                            .map(String::strip)
                            .toList();
            result.add(new Scope(business, suites));
        }
        if (result.isEmpty()) throw new IllegalArgumentException("ملف الاسبرنت من غير جولات");
        return result;
    }

    private static List<XmlSuite> suites(Path project, Scope scope, Path folder) throws Exception {
        var result = new ArrayList<XmlSuite>();
        int number = 0;
        for (String path : scope.suites())
            // One browser: closed-period and block-system cases change branch settings.
            result.addAll(
                    BusinessRunSuites.plan(
                            project,
                            scope.business(),
                            "XML:" + path,
                            1,
                            folder.resolve("suite-" + ++number)));
        return result;
    }

    static List<BusinessRegressionMatrix.Round> plan(
            Path project,
            String sprint,
            BusinessRunRequest first,
            Path folder,
            Map<BusinessRegressionMatrix.Round, List<String>> sources)
            throws Exception {
        var rounds = new ArrayList<BusinessRegressionMatrix.Round>();
        for (var scope : scopes(project, sprint, first)) {
            var planned = suites(project, scope, folder.resolve("round-" + (rounds.size() + 1)));
            var round =
                    new BusinessRegressionMatrix.Round(
                            scope.business(), BusinessRegressionMatrix.methods(planned));
            sources.put(round, scope.suites());
            rounds.add(round);
        }
        return rounds;
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        if (sprint == null) {
            String file = suites.getFirst().getFileName().replace('\\', '/');
            sprint = file.substring(file.lastIndexOf(FOLDER));
        }
        super.alter(suites);
    }

    @Override
    List<BusinessRegressionMatrix.Round> planRounds(Path folder) throws Exception {
        return plan(Path.of("").toAbsolutePath(), sprint, selectedBusiness(), folder, sources);
    }

    @Override
    List<XmlSuite> planSuites(BusinessRegressionMatrix.Round round, int workers, Path folder)
            throws Exception {
        return suites(
                Path.of("").toAbsolutePath(),
                new Scope(round.business(), sources.get(round)),
                folder);
    }
}

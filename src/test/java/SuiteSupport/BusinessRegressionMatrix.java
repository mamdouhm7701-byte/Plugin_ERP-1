/* شرح الملف: يخطط الريجريشن الشامل ثم يستكمل تركيبات البيزنس، ويمنع تكرار الحالة العامة أو الحالة على نفس الإعداد. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.testng.xml.*;

final class BusinessRegressionMatrix {
    private BusinessRegressionMatrix() {}

    record Round(BusinessRunRequest business, Set<String> methods, boolean retainedAudit) {
        Round(BusinessRunRequest business, Set<String> methods) {
            this(business, methods, false);
        }
    }

    static List<BusinessRunRequest> combinations(BusinessRunRequest first) {
        var choices = new LinkedHashSet<BusinessRunRequest>();
        choices.add(first);
        for (var activity : ActivityType.values())
            for (var discount : DiscountLevel.values())
                for (var tax : TaxPolicy.values())
                    for (var stock : StocktakingMethod.values())
                        for (boolean additional :
                                activity == ActivityType.RESTAURANT
                                        ? new boolean[] {false, true}
                                        : new boolean[] {false})
                            choices.add(
                                    new BusinessRunRequest(
                                            activity,
                                            discount,
                                            tax,
                                            stock,
                                            additional,
                                            first.directSales(),
                                            first.directPurchases(),
                                            first.costPolicy()));
        return List.copyOf(choices);
    }

    static List<Round> plan(Path project, BusinessRunRequest first, Path output) throws Exception {
        var rounds = new ArrayList<Round>();
        var seen = new HashSet<String>();
        int number = 0;
        for (var choice : combinations(first)) {
            var suites =
                    BusinessRunSuites.plan(
                            project, choice, "Regression", 1, output.resolve("scope-" + ++number));
            var methods = methods(suites);
            var affected = new HashSet<String>();
            for (var type : BusinessRunSuites.businessContracts(choice))
                affected.add(type.getName());
            // Operational modules can change calculations or posting under any policy.
            // Keep their configuration-specific coverage; share general screen cases only.
            var selected = new TreeSet<String>();
            for (String method : methods) {
                String type = method.substring(0, method.indexOf('#'));
                boolean sensitive =
                        affected.contains(type)
                                || type.startsWith("Invoice.")
                                || type.startsWith("Purches.")
                                || type.startsWith("StoreTest.")
                                || type.startsWith("FinancialMovementsTest.")
                                || type.startsWith("SpecialSalesTest.")
                                || type.startsWith("GenralAccountantTest.");
                String key = method + (sensitive ? "@" + choice : "");
                if (seen.add(key)) selected.add(method);
            }
            var audit = new TreeSet<String>();
            selected.stream().filter(AuditBranchRetention::requiresRetention).forEach(audit::add);
            selected.removeAll(audit);
            if (!selected.isEmpty()) rounds.add(new Round(choice, Set.copyOf(selected)));
            if (!audit.isEmpty()) rounds.add(new Round(choice, Set.copyOf(audit), true));
        }
        return List.copyOf(rounds);
    }

    static Set<String> methods(List<XmlSuite> suites) {
        var selected = new TreeSet<String>();
        for (var suite : suites) {
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses())
                    for (String method : BusinessLevelContracts.methods(type))
                        selected.add(type.getName() + "#" + method);
            selected.addAll(methods(suite.getChildSuites()));
        }
        return selected;
    }

    static void restrict(List<XmlSuite> suites, Set<String> allowed) {
        for (var suite : suites) {
            for (var test : suite.getTests()) {
                var retained = new ArrayList<XmlClass>();
                for (var type : test.getXmlClasses()) {
                    var names =
                            BusinessLevelContracts.methods(type).stream()
                                    .filter(name -> allowed.contains(type.getName() + "#" + name))
                                    .sorted()
                                    .map(XmlInclude::new)
                                    .toList();
                    if (!names.isEmpty()) {
                        type.setIncludedMethods(names);
                        retained.add(type);
                    }
                }
                test.setXmlClasses(retained);
            }
            suite.getTests().removeIf(test -> test.getXmlClasses().isEmpty());
            restrict(suite.getChildSuites(), allowed);
            // The plan has already applied business applicability. Do not re-add removed methods.
            suite.getParameters().remove("business.level");
        }
        suites.removeIf(suite -> suite.getTests().isEmpty() && suite.getChildSuites().isEmpty());
    }
}

package SuiteSupport;

import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.*;
import org.testng.xml.*;

/** Excludes only recipes whose explicit stock-mode prerequisite contradicts the run selection. */
final class CostRunApplicability {
    private CostRunApplicability() {}

    private static final Map<String, String> INDIRECT =
            Map.of(
                    "Purches.CostV2IndirectChainGapsTest",
                            "receiptSaleAndFollowingMovementPreserveSourceQuantity",
                    "Purches.CostV2ConfirmedRulesTest",
                            "receivingCannotExceedRemainingPurchaseQuantity",
                    "Purches.CostV2LinkedSourceGuardTest",
                            "linkedReceivingPreventsDeletingItsIndirectPurchaseInvoice");

    static List<Map<String, Object>> apply(BusinessRunRequest request, List<XmlSuite> suites) {
        var omitted = new ArrayList<Map<String, Object>>();
        if (!request.directPurchases()) return omitted;
        for (var suite : suites) {
            for (var test : suite.getTests()) {
                var retained = new ArrayList<XmlClass>();
                for (var type : test.getXmlClasses()) {
                    String method = INDIRECT.get(type.getName());
                    if (method == null) {
                        retained.add(type);
                        continue;
                    }
                    var includes = new ArrayList<>(type.getIncludedMethods());
                    boolean all = includes.isEmpty();
                    boolean removed = includes.removeIf(m -> method.equals(m.getName()));
                    if (!all && !removed) {
                        retained.add(type);
                        continue;
                    }
                    omitted.add(
                            Map.of(
                                    "class",
                                    type.getName(),
                                    "method",
                                    method,
                                    "countsAsPassed",
                                    false,
                                    "requiredDirectPurchases",
                                    false,
                                    "reason",
                                    "الحالة تحتاج مشتريات غير مباشرة؛ تُشغّل منفصلة بالإعداد المناسب ولا تُحسب منفذة أو ناجحة"));
                    if (all) {
                        var excludes = new ArrayList<>(type.getExcludedMethods());
                        excludes.add(method);
                        type.setExcludedMethods(excludes);
                        retained.add(type);
                    } else if (!includes.isEmpty()) {
                        type.setIncludedMethods(includes);
                        retained.add(type);
                    }
                }
                test.setXmlClasses(retained);
            }
            suite.setTests(
                    new ArrayList<>(
                            suite.getTests().stream()
                                    .filter(t -> !t.getXmlClasses().isEmpty())
                                    .toList()));
            omitted.addAll(apply(request, suite.getChildSuites()));
        }
        return omitted;
    }
}

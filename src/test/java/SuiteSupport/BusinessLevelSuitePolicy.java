/* شرح الملف: تطبيق اختيار النشاط والإعدادات على الحزمة المطلوبة.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.Util.PropertyReader;
import java.util.*;
import org.testng.IAlterSuiteListener;
import org.testng.xml.*;

public class BusinessLevelSuitePolicy implements IAlterSuiteListener {
    private List<Map<String, Object>> omissions = List.of();

    List<Map<String, Object>> omissions() {
        return List.copyOf(omissions);
    }

    Optional<BusinessRunRequest> selectedBusiness() {
        return BranchProfileScope.currentOrSelected()
                .map(
                        profile -> {
                            var expected = profile.expected();
                            String additional =
                                    PropertyReader.getProperty("business.additionalTax");
                            if (expected.activityType() == ActivityType.RESTAURANT
                                    && !Set.of("true", "false")
                                            .contains(Objects.toString(additional, "")))
                                throw new IllegalStateException(
                                        "Selected restaurant profile requires"
                                                + " business.additionalTax=true or false; use ERP -"
                                                + " Business run to prepare it automatically");
                            return new BusinessRunRequest(
                                    expected.activityType(),
                                    expected.discountLevel(),
                                    expected.taxPolicy(),
                                    expected.stocktakingMethod(),
                                    Boolean.parseBoolean(additional),
                                    StockEffectSelection.sales(),
                                    StockEffectSelection.purchases(),
                                    CostPolicySelection.selected());
                        });
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        alter(suites, Plugin_ERP.Util.HesbaProduct.active());
    }

    void alter(List<XmlSuite> suites, boolean hesba) {
        var selected = selectedBusiness();
        omissions = SuiteOrganization.apply(selected.orElse(null), suites);
        if (selected.isEmpty()) {
            HesbaApplicability.apply(hesba, suites);
            return;
        }
        BusinessActivityApplicability.apply(selected.orElseThrow().activity(), suites, hesba);
        for (var original : new ArrayList<>(suites)) {
            String level = original.getParameter("business.level");
            if (level == null) continue;
            String scope = System.getProperty("sanity.scope", "All");
            if (level.equals("Sanity")) SanityScope.filter(List.of(original), scope);
            var additions = BusinessLevelContracts.missing(selected.orElseThrow(), level, suites);
            if (level.equals("Sanity"))
                additions.removeIf(type -> !SanityScope.accepts(scope, type.getName()));
            if (additions.isEmpty()) continue;
            var business = new XmlSuite();
            business.setName("Selected business / " + level);
            business.setParallel(XmlSuite.ParallelMode.NONE);
            business.setConfigFailurePolicy(XmlSuite.FailurePolicy.CONTINUE);
            var test = new XmlTest(business);
            test.setName("Activity, policies and additional tax");
            test.setXmlClasses(additions);
            suites.add(business);
        }
    }
}

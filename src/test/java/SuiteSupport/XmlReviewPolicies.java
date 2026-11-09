/* شرح الملف: يحدد سياسات مراجعة XML؛ تشغيل IntelliJ المباشر يتم من xml-interactive-testng.xml حتى تظهر الحالات في شجرة TestNG. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.List;

final class XmlReviewPolicies {
    private XmlReviewPolicies() {}

    record Combination(TaxPolicy tax, DiscountLevel discount) {}

    static boolean matrix(String level) {
        return level.equals("XML:" + XmlSuiteCatalog.INVOICE_REVIEW)
                || level.equals("XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW);
    }

    static List<Combination> combinations(
            String level, TaxPolicy selectedTax, DiscountLevel selectedDiscount) {
        boolean both = level.equals("XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW);
        var discounts =
                both
                        ? List.of(DiscountLevel.TRANSACTION, DiscountLevel.ITEMS)
                        : List.of(selectedDiscount);
        return policies(matrix(level), selectedTax).stream()
                .flatMap(tax -> discounts.stream().map(discount -> new Combination(tax, discount)))
                .toList();
    }

    static void tagParameters(org.testng.xml.XmlSuite suite, Combination combination) {
        for (var test : suite.getTests()) {
            var parameters = new java.util.HashMap<>(test.getLocalParameters());
            parameters.put("reviewTaxPolicy", combination.tax().code());
            parameters.put("reviewDiscountLevel", combination.discount().code());
            test.setParameters(parameters);
        }
        for (var child : suite.getChildSuites()) {
            child.setName(
                    combination.tax().code()
                            + " / "
                            + combination.discount().code()
                            + " / "
                            + child.getName());
            tagParameters(child, combination);
        }
    }

    static List<TaxPolicy> policies(boolean matrix, TaxPolicy selected) {
        return matrix
                ? List.of(TaxPolicy.NET_BASED, TaxPolicy.ITEM_BASED, TaxPolicy.PRICE_INCLUDED)
                : List.of(selected);
    }
}

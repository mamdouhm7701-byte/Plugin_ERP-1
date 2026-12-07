package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioSelectedPolicyTest {
    @Test
    public void reconstructedSelectionRetainsEveryStudioPolicyWithoutChangingProperties() {
        var keys =
                List.of(
                        "business.directSales",
                        "business.directPurchases",
                        "business.costPolicy",
                        "business.additionalTax");
        var previous = new HashMap<String, String>();
        keys.forEach(key -> previous.put(key, System.getProperty(key)));
        try {
            for (var tax : TaxPolicy.values())
                for (var discount : DiscountLevel.values())
                    for (var stocktaking : StocktakingMethod.values())
                        for (boolean sales : List.of(false, true))
                            for (boolean purchases : List.of(false, true))
                                for (String cost : List.of("PricesAverage", "LastPrice")) {
                                    var expected =
                                            new BusinessRunRequest(
                                                    ActivityType.PUBLIC,
                                                    discount,
                                                    tax,
                                                    stocktaking,
                                                    false,
                                                    sales,
                                                    purchases,
                                                    cost);
                                    System.setProperty(
                                            "business.directSales", Boolean.toString(sales));
                                    System.setProperty(
                                            "business.directPurchases",
                                            Boolean.toString(purchases));
                                    System.setProperty("business.costPolicy", cost);
                                    System.setProperty("business.additionalTax", "false");
                                    var snapshot = new HashMap<String, Object>(expected.fields());
                                    snapshot.put("origin", "https://offline.example");
                                    snapshot.put("branchId", "owned");
                                    var profile =
                                            new BranchProfile(
                                                    "studio", BranchSnapshot.from(snapshot));
                                    try (var scope = BranchProfileScope.bind(profile)) {
                                        Assert.assertEquals(
                                                new BusinessLevelSuitePolicy()
                                                        .selectedBusiness()
                                                        .orElseThrow(),
                                                expected);
                                    }
                                    Assert.assertEquals(
                                            System.getProperty("business.costPolicy"), cost);
                                    Assert.assertEquals(
                                            System.getProperty("business.directPurchases"),
                                            Boolean.toString(purchases));
                                }
        } finally {
            previous.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
        }
    }
}

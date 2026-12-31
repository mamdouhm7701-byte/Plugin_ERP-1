/* شرح الملف: استئناف جورنال المتعاملين لنفس المستأجر والفرع، دون تغيير قواعد الملكية أو التنظيف. */
package DealerModelTest;

import java.util.Map;
import java.util.Set;
import org.openqa.selenium.WebDriver;

final class DealerFixtureResume {
    static final Set<String> ENDPOINTS =
            Set.of(
                    "Areas",
                    "DealerClassifications",
                    "MainDealers",
                    "Customers",
                    "AgentItinerariesStatus",
                    "Agents",
                    "Accounts",
                    "Stores",
                    "Units",
                    "ItemCategories",
                    "Items",
                    "PriceLists",
                    "ItemTransactions-SalesOrder");

    private DealerFixtureResume() {}

    @SuppressWarnings("unchecked")
    static DealerTestData resume(WebDriver driver, String suffix) throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid fixture journal ID");
        var data = new DealerTestData(driver, suffix);
        var path = java.nio.file.Path.of("target", "dealer-fixtures", suffix + ".json");
        if (java.nio.file.Files.exists(path))
            for (Object value :
                    new org.json.JSONArray(TestSupport.FixtureJournals.read(path)).toList()) {
                var row = (Map<String, Object>) value;
                data.session.verify(row);
                String endpoint = (String) row.get("endpoint"), name = (String) row.get("name");
                if (name == null
                        || !name.startsWith("QA-")
                        || !ENDPOINTS.contains(endpoint)
                        || row.get("id") == null
                        || !(row.get("values") instanceof Map<?, ?>))
                    throw new AssertionError("Invalid owned fixture journal record");
                data.created.add(
                        new DealerTestData.Record(
                                endpoint,
                                row.get("id"),
                                name,
                                (Map<String, Object>) row.get("values")));
            }
        data.pendingWrites.resume(ENDPOINTS, "QA-");
        return data;
    }
}

/* شرح الملف: استئناف جورنال الأصناف لنفس المستأجر والفرع، دون تغيير قواعد الملكية أو عضوية المخزن. */
package ProductsTest;

import java.util.Map;
import java.util.Set;
import org.openqa.selenium.WebDriver;

final class ProductsFixtureResume {
    static final Set<String> ENDPOINTS =
            Set.of(
                    "Accounts",
                    "Units",
                    "ItemCategories",
                    "Stores",
                    "Items",
                    "PriceLists",
                    "ProductBranchStoreMembership");

    private ProductsFixtureResume() {}

    @SuppressWarnings("unchecked")
    static ProductsTestData resume(WebDriver driver, String suffix) throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid fixture journal ID");
        var data = new ProductsTestData(driver, suffix);
        var path = java.nio.file.Path.of("target", "products-fixtures", suffix + ".json");
        if (java.nio.file.Files.exists(path))
            for (Object value :
                    new org.json.JSONArray(TestSupport.FixtureJournals.read(path)).toList()) {
                var row = (Map<String, Object>) value;
                data.session.verify(row);
                String endpoint = (String) row.get("endpoint"), name = (String) row.get("name");
                if (name == null
                        || !name.startsWith("QA-PR-")
                        || !ENDPOINTS.contains(endpoint)
                        || row.get("id") == null
                        || !(row.get("values") instanceof Map<?, ?>))
                    throw new AssertionError("Invalid owned fixture journal record");
                data.created.add(
                        new ProductsTestData.Record(
                                endpoint,
                                row.get("id"),
                                name,
                                (Map<String, Object>) row.get("values")));
            }
        data.pendingWrites.resume(ENDPOINTS, "QA-PR-");
        return data;
    }
}

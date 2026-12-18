/* شرح الملف: استئناف جورنال البيانات الأساسية لنفس المستأجر والفرع، مع الإبقاء على قائمة الشاشات المسموحة. */
package TestSupport;

import java.util.Map;
import org.openqa.selenium.WebDriver;

final class BasicDataFixtureResume {
    private BasicDataFixtureResume() {}

    @SuppressWarnings("unchecked")
    static BasicDataFixtures resume(WebDriver driver, String suffix) throws java.io.IOException {
        if (!suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid fixture journal ID");
        var data = new BasicDataFixtures(driver, suffix);
        var path = java.nio.file.Path.of("target", "basic-data-fixtures", suffix + ".json");
        if (java.nio.file.Files.exists(path))
            for (Object value : new org.json.JSONArray(FixtureJournals.read(path)).toList()) {
                var row = (Map<String, Object>) value;
                data.session.verify(row);
                String endpoint = (String) row.get("endpoint"), name = (String) row.get("name");
                if (name == null
                        || (!name.startsWith("QA-BD-") || !name.endsWith("-" + suffix))
                        || !BasicDataFixtureEndpoints.ALLOWED.contains(endpoint)
                        || row.get("id") == null
                        || !(row.get("values") instanceof Map<?, ?>))
                    throw new AssertionError("Invalid owned fixture journal record");
                data.reservedNames.add(name);
                data.created.add(
                        new BasicDataFixtures.Record(
                                endpoint,
                                row.get("id"),
                                name,
                                (Map<String, Object>) row.get("values")));
            }
        var attempts = java.nio.file.Path.of("target", "basic-data-attempts", suffix + ".json");
        if (java.nio.file.Files.exists(attempts))
            for (Object value : new org.json.JSONArray(FixtureJournals.read(attempts)).toList()) {
                if (!(value instanceof Map<?, ?> row)
                        || !(row.get("name") instanceof String name)
                        || !name.endsWith("-" + suffix))
                    throw new AssertionError("Pending name belongs to another fixture run");
            }
        data.pendingWrites.resume(BasicDataFixtureEndpoints.ALLOWED, "QA-BD-");
        return data;
    }
}

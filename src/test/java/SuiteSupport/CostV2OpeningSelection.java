package SuiteSupport;

import java.util.*;
import org.json.JSONArray;
import org.testng.xml.XmlSuite;

/** Opt-in scope inside the existing Cost V2 Studio suite, avoiding replay of completed contexts. */
final class CostV2OpeningSelection {
    static final String PROPERTY = "costv2.opening.contexts";

    private CostV2OpeningSelection() {}

    static JSONArray requested(String level) {
        return requested(level, PROPERTY);
    }

    static JSONArray requested(String level, String property) {
        String scope = System.getProperty(property, "").strip();
        if (scope.isEmpty()) return null;
        if (!RunCodeFingerprint.isCostV2Level(level))
            throw new IllegalArgumentException(
                    "Opening context selection is restricted to Cost V2");
        return new JSONArray(Arrays.asList(scope.split(",", -1)));
    }

    static List<String> apply(List<XmlSuite> suites, JSONArray scope) {
        return apply(suites, scope, false);
    }

    static List<String> apply(List<XmlSuite> suites, JSONArray scope, boolean byTestName) {
        if (scope == null) return List.of();
        var requested = new LinkedHashSet<String>();
        for (Object value : scope) {
            String path = Objects.toString(value, "").strip();
            if (path.isEmpty() || !requested.add(path))
                throw new IllegalArgumentException(
                        "Opening selection must contain unique nonempty paths");
        }
        var available = new HashSet<String>();
        suites.forEach(
                s ->
                        s.getTests()
                                .forEach(
                                        t -> {
                                            if (byTestName) available.add(t.getName());
                                            else if (t.getXmlClasses().stream()
                                                    .anyMatch(
                                                            c ->
                                                                    c.getName()
                                                                            .equals(
                                                                                    "Purches.CostV2OpeningBalanceLifecycle")))
                                                available.add(
                                                        t.getLocalParameters().get("openingPath"));
                                        }));
        if (requested.isEmpty() || !available.containsAll(requested))
            throw new IllegalArgumentException("Unknown opening path; no ERP execution started");
        var selected = new ArrayList<String>();
        for (var suite : suites) {
            var tests =
                    suite.getTests().stream()
                            .filter(
                                    t ->
                                            requested.contains(
                                                    byTestName
                                                            ? t.getName()
                                                            : t.getLocalParameters()
                                                                    .get("openingPath")))
                            .toList();
            tests.forEach(t -> selected.add(t.getName()));
            suite.setTests(new ArrayList<>(tests));
        }
        return List.copyOf(selected);
    }
}

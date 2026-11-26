package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchProfile;
import Plugin_ERP.Util.*;

import org.json.JSONObject;
import org.testng.xml.*;

import java.nio.file.*;
import java.util.*;

/** Evidence only: does not plan, filter or schedule tests. */
final class RunSettingsEvidence {
    private RunSettingsEvidence() {}

    static int plannedBrowsers(List<XmlSuite> suites) {
        int maximum = 1;
        for (var suite : suites) {
            for (var test : suite.getTests()) {
                if (test.getParallel() != XmlSuite.ParallelMode.NONE)
                    maximum = Math.max(maximum, test.getThreadCount());
            }
            maximum = Math.max(maximum, plannedBrowsers(suite.getChildSuites()));
        }
        return maximum;
    }

    static void write(
            Path output,
            BusinessRunDialog.Selection choice,
            BranchProfile profile,
            int resourceWorkers,
            int selected,
            List<XmlSuite> suites) {
        try {
            var fields = new LinkedHashMap<String, Object>(choice.business().fields());
            fields.put("environment", choice.target().description().get("environment"));
            fields.put("tenant", choice.target().description().get("tenant"));
            fields.put("workers", selected);
            fields.put("requestedBrowsers", choice.workers());
            fields.put("plannedBrowserLimit", plannedBrowsers(suites));
            fields.put("browserLimitNote", "Planned ceiling, not measured browser utilization");
            fields.put("resourceProtection", choice.resourceProtection());
            var reductions = new ArrayList<String>();
            if (resourceWorkers < choice.workers()) reductions.add("resourceProtection");
            if (selected < resourceWorkers) reductions.add("reportedStoreHeadroom");
            fields.put("reductionReasons", reductions);
            fields.put("level", choice.level());
            fields.put("execution", choice.execution());
            fields.put("profile", profile.name());
            fields.put("profileFingerprint", profile.fingerprint());
            fields.put("codeFingerprint", RunCodeFingerprint.capture(Path.of("").toAbsolutePath()));
            fields.put("sharingSettingsVersion", FixtureSharingSettings.VERSION);
            fields.put("sharingSettings", FixtureSharingSettings.snapshot());
            fields.put("workerStoreSharingActive", TestSupport.WorkerStoreRuntime.active());
            for (String key :
                    List.of(
                            "fixture.stores.scope",
                            "login.mode",
                            "navigation.refresh",
                            "chrome.pageLoadStrategy",
                            "suite.longestFirst",
                            "video.enabled",
                            "allure.report.generate",
                            "allure.report.open")) {
                String value = PropertyReader.getProperty(key);
                fields.put(key, value == null ? "unset" : value);
            }
            Files.createDirectories(output);
            Files.writeString(
                    output.resolve("effective-settings.json"), new JSONObject(fields).toString(2));
            StabilitySelectionEvidence.write(
                    output, suites, "FINAL_EFFECTIVE_METHOD_SELECTION_NOT_INVOCATION_COUNTS");
        } catch (Exception failure) {
            RunPerformance.incomplete(output);
            Plugin_ERP.Bots.LogUtils.warn(
                    "Effective run evidence incomplete: " + failure.getClass().getSimpleName());
        }
    }
}

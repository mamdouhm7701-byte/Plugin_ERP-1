/* شرح الملف: تجهيز فرع الاختبار ثم بدء الحزمة وتنظيف الفرع عند الانتهاء.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.util.*;
import org.testng.xml.XmlSuite;

public class BusinessRunListener extends NativeInteractiveSuiteListener {
    private BranchProfile ownedProfile;
    private Path runOutput;
    private boolean cleanupDeferred;
    private Plugin_ERP.Util.RunPerformanceTimeline timing;
    private Path measurementOutput;
    private boolean preparationFailed;
    private final Map<String, String> previous = new LinkedHashMap<>();

    int resourceWorkerLimit(int requested, double freeGb, int cpus) {
        return safeWorkers(requested, freeGb, cpus);
    }

    private void set(String key, String value) {
        if (!previous.containsKey(key)) previous.put(key, System.getProperty(key));
        System.setProperty(key, value);
    }

    BusinessRunDialog.Selection selectBusiness() throws Exception {
        var selection = BusinessRunDialog.choose();
        if (selection != null && selection.level().equals("Sanity")) {
            String scope = SanityScope.choose();
            if (scope == null) return null;
            set("sanity.scope", scope);
        }
        return selection;
    }

    // Only the retention summary for a fresh branch can skip older files.
    private final long journalStartMillis = System.currentTimeMillis() - 5000;

    void confirmedBranchCreated(BranchProfile profile) {
        ownedProfile = profile;
    }

    void retainOwnedBranch(BranchProfile profile, Path output) throws Exception {
        long started = System.nanoTime();
        TestSupport.WorkerStoreRuntime.preserveRunForRecovery();
        RunOwnedFixtureRetention.complete(
                Path.of("").toAbsolutePath(), profile, output, started, journalStartMillis);
    }

    void cleanupOwnedBranch(BranchProfile profile, Path output) throws Exception {
        long started = System.nanoTime();
        boolean success = false;
        try {
            BusinessBranchCleanup.remove(Path.of("").toAbsolutePath(), profile, output);
            success = true;
        } catch (org.openqa.selenium.TimeoutException uncertain) {
            Plugin_ERP.Util.RunPerformance.unknownBranchResponse();
            throw uncertain;
        } finally {
            Plugin_ERP.Util.RunPerformance.stage(
                    "cleanup", "owned-branch", System.nanoTime() - started, !success);
            Plugin_ERP.Util.RunPerformance.write();
        }
    }

    BranchProfile prepare(BusinessRunRequest request, Path project, Path output) throws Exception {
        long started = System.nanoTime();
        boolean success = false;
        try {
            var profile =
                    BusinessBranchPreparation.prepare(
                            request, project, output, this::confirmedBranchCreated);
            success = true;
            return profile;
        } catch (org.openqa.selenium.TimeoutException uncertain) {
            Plugin_ERP.Util.RunPerformance.unknownBranchResponse();
            throw uncertain;
        } finally {
            Plugin_ERP.Util.RunPerformance.stage(
                    "setup", "owned-branch", System.nanoTime() - started, !success);
        }
    }

    List<XmlSuite> plan(Path project, BusinessRunDialog.Selection selection, Path output)
            throws Exception {
        return BusinessRunSuites.plan(
                project, selection.business(), selection.level(), selection.workers(), output);
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        Plugin_ERP.Util.Allur.AllureContextNoiseFilter.install();
        Plugin_ERP.Util.RunPerformance.RequestScope measurements = null;
        try {
            var choice = selectBusiness();
            if (choice == null) {
                suites.clear();
                System.out.println("Canceled. No business settings or tests changed.");
                return;
            }
            timing =
                    new Plugin_ERP.Util.RunPerformanceTimeline(
                            "Accepted run settings before planning/branch preparation; excludes"
                                    + " user dialog time");
            Plugin_ERP.Util.FixtureSharingSettings.sharedSalesBrowse();
            Path project = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
            acquire(project);
            TestSupport.WorkerStoreRuntime.workerMode();
            set("ExecutionType", choice.execution());
            try {
                choice.target().settings().forEach(this::set);
            } finally {
                choice.target().clearSecrets();
            }
            double freeGb =
                    ((com.sun.management.OperatingSystemMXBean)
                                            java.lang.management.ManagementFactory
                                                    .getOperatingSystemMXBean())
                                    .getFreeMemorySize()
                            / (1024d * 1024 * 1024);
            int workers =
                    choice.resourceProtection()
                            ? resourceWorkerLimit(
                                    choice.workers(),
                                    freeGb,
                                    Runtime.getRuntime().availableProcessors())
                            : choice.workers();
            int resourceWorkers = workers;
            Path output = project.resolve("target/validation/business-" + UUID.randomUUID());
            runOutput = output;
            pinEvidenceOutput(output);
            measurementOutput =
                    Path.of(System.getProperty("erp.run.evidence.output", output.toString()));
            Plugin_ERP.Util.RunPerformance.attachTimeline(measurementOutput, timing);
            timing =
                    Plugin_ERP.Util.RunPerformance.timeline(
                            measurementOutput, "Accepted run settings");
            measurements = Plugin_ERP.Util.RunPerformance.requests(measurementOutput, "setup");
            Files.createDirectories(output);
            Files.writeString(
                    output.resolve("run-settings.json"),
                    new org.json.JSONObject(
                                    Map.of(
                                            "target",
                                            choice.target().description(),
                                            "execution",
                                            choice.execution(),
                                            "requestedBrowsers",
                                            choice.workers(),
                                            "selectedBrowsers",
                                            workers,
                                            "resourceProtection",
                                            choice.resourceProtection()))
                            .toString(2));
            var profile = prepare(choice.business(), project, output.resolve("preparation"));
            ownedProfile = profile;
            int capacityWorkers =
                    CapacityPreflight.workerLimit(workers, output.resolve("preparation"));
            if (capacityWorkers < workers) {
                workers = capacityWorkers;
                Files.writeString(
                        output.resolve("run-settings.json"),
                        new org.json.JSONObject(
                                        Map.of(
                                                "target",
                                                choice.target().description(),
                                                "execution",
                                                choice.execution(),
                                                "requestedBrowsers",
                                                choice.workers(),
                                                "selectedBrowsers",
                                                workers,
                                                "resourceProtection",
                                                choice.resourceProtection(),
                                                "reason",
                                                "Available store headroom limits concurrent fixture"
                                                        + " setup"))
                                .toString(2));
                System.out.println(
                        "Browser limit reduced to " + workers + " by available store capacity.");
            }
            set("erp.active.owned.branch", profile.expected().branchId());
            set("branch.profile", profile.name());
            set("branch.profile.fingerprint", profile.fingerprint());
            set("branch.profile.select", "true");
            set("business.additionalTax", Boolean.toString(choice.business().additionalTax()));
            set("business.directSales", Boolean.toString(choice.business().directSales()));
            set("business.directPurchases", Boolean.toString(choice.business().directPurchases()));
            set("business.costPolicy", choice.business().costPolicy());
            BranchProfileCommand.write(
                    profile.name(),
                    project.resolve("config/branch-profiles"),
                    output.resolve("branch-profile.json"),
                    profile.fingerprint());
            TestSupport.WorkerStoreRuntime.startRun(
                    output.getFileName().toString(), profile, project, output, workers);
            var planned =
                    plan(
                            project,
                            new BusinessRunDialog.Selection(
                                    choice.business(),
                                    choice.level(),
                                    choice.execution(),
                                    choice.target(),
                                    workers,
                                    choice.resourceProtection()),
                            output);
            BusinessSuiteScheduling.orderFinalSelection(planned);
            RunSettingsEvidence.write(
                    measurementOutput, choice, profile, resourceWorkers, workers, planned);
            timing.mark("executionSchedulingStarted");
            suites.clear();
            suites.addAll(planned);
            set("erp.rerun.context", "");
            FailedRunStore.capture(choice, output);
            System.out.println("Business verified: " + choice.business().fields());
            System.out.println(
                    "Target: "
                            + choice.target().description()
                            + "; requested browsers: "
                            + choice.workers()
                            + "; selected maximum: "
                            + workers);
            System.out.println(
                    "Branch: " + profile.expected().branchId() + "; profile: " + profile.name());
            System.out.println("Native TestNG run; evidence and coverage limits: " + output);
        } catch (Exception | AssertionError failure) {
            preparationFailed = true;
            try {
                onExecutionFinish();
            } catch (Exception | AssertionError cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw new IllegalStateException(
                    "توقف التشغيل قبل بدء الاختبارات: " + failure.getMessage(), failure);
        } finally {
            if (measurements != null) measurements.close();
        }
    }

    boolean cleanupDeferred() {
        return cleanupDeferred;
    }

    String cleanedStatus() {
        return "CLEANED";
    }

    @Override
    public void onExecutionFinish() {
        String completion = preparationFailed ? "SETUP_FAILED" : "NO_OWNED_BRANCH";
        if (timing != null) timing.mark("finalCleanupStarted");
        var measurements =
                measurementOutput == null
                        ? null
                        : Plugin_ERP.Util.RunPerformance.requests(measurementOutput, "cleanup");
        try {
            if (ownedProfile != null) {
                var profile = ownedProfile;
                ownedProfile = null;
                try {
                    if (StudioStopControl.stopOnly()) {
                        cleanupDeferred = true;
                        completion = "CLEANUP_DEFERRED";
                        TestSupport.WorkerStoreRuntime.preserveRunForRecovery();
                    } else if (TestSupport.RunCleanupPolicy.retainOwnedFixtures()
                            && profile.name().matches("business-[a-f0-9]{16}")) {
                        retainOwnedBranch(profile, runOutput);
                        completion =
                                preparationFailed
                                        ? "SETUP_FAILED_RETAINED_BY_USER"
                                        : "RETAINED_BY_USER";
                    } else {
                        TestSupport.WorkerStoreRuntime.finishRun();
                        long cleanupStarted = System.nanoTime();
                        cleanupOwnedBranch(profile, runOutput);
                        completion =
                                preparationFailed
                                        ? "SETUP_FAILED_" + cleanedStatus()
                                        : cleanedStatus();
                        if (runOutput != null)
                            Files.writeString(
                                    runOutput.resolve("cleanup-policy.json"),
                                    new org.json.JSONObject()
                                            .put("cleanupEnabled", true)
                                            .put("status", completion)
                                            .put(
                                                    "cleanupMillis",
                                                    (System.nanoTime() - cleanupStarted)
                                                            / 1_000_000)
                                            .toString(2));
                    }
                } catch (Exception | AssertionError failure) {
                    completion = "RECOVERY_REQUIRED";
                    try {
                        BusinessBranchCleanup.recordPending(
                                Path.of("").toAbsolutePath(), profile, runOutput);
                    } catch (Exception evidenceFailure) {
                        failure.addSuppressed(evidenceFailure);
                    }
                    throw new IllegalStateException(
                            "Owned branch cleanup did not complete; preserve recovery evidence",
                            failure);
                }
            }
        } finally {
            if (measurements != null) measurements.close();
            if (timing != null && measurementOutput != null) {
                timing.finish(completion);
                Plugin_ERP.Util.RunPerformance.complete(measurementOutput);
            }
            super.onExecutionFinish();
            previous.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
            previous.clear();
        }
    }
}

/* شرح الملف: تجهيز فرع الاختبار ثم بدء الحزمة وتنظيف الفرع عند الانتهاء.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;

import org.testng.xml.XmlSuite;

import java.nio.file.*;
import java.util.*;

public class BusinessRunListener extends NativeInteractiveSuiteListener {
    private BranchProfile ownedProfile;
    private Path runOutput;
    private boolean cleanupDeferred;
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

    void confirmedBranchCreated(BranchProfile profile) {
        ownedProfile = profile;
    }

    void cleanupOwnedBranch(BranchProfile profile, Path output) throws Exception {
        long started = System.nanoTime();
        boolean success = false;
        try {
            BusinessBranchCleanup.remove(Path.of("").toAbsolutePath(), profile, output);
            success = true;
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
        try {
            var choice = selectBusiness();
            if (choice == null) {
                suites.clear();
                System.out.println("Canceled. No business settings or tests changed.");
                return;
            }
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
            Path output = project.resolve("target/validation/business-" + UUID.randomUUID());
            runOutput = output;
            pinEvidenceOutput(output);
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
            try {
                onExecutionFinish();
            } catch (Exception | AssertionError cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw new IllegalStateException(
                    "توقف التشغيل قبل بدء الاختبارات: " + failure.getMessage(), failure);
        }
    }

    boolean cleanupDeferred() {
        return cleanupDeferred;
    }

    @Override
    public void onExecutionFinish() {
        try {
            if (ownedProfile != null) {
                var profile = ownedProfile;
                ownedProfile = null;
                try {
                    if (StudioStopControl.stopOnly()) {
                        cleanupDeferred = true;
                        TestSupport.WorkerStoreRuntime.preserveRunForRecovery();
                    } else {
                        TestSupport.WorkerStoreRuntime.finishRun();
                        cleanupOwnedBranch(profile, runOutput);
                    }
                } catch (Exception | AssertionError failure) {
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

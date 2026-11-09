package SuiteSupport;

import org.testng.*;
import org.testng.annotations.*;
import org.testng.xml.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class StudioStopControlTest {
    @DataProvider
    public Object[][] pausedActions() {
        return new Object[][] {{true}, {false}};
    }

    @Test(dataProvider = "pausedActions")
    public void pausedRunFinishesTeardownThenResumesOrStopsInPlace(boolean resume)
            throws Exception {
        Path output = Files.createTempDirectory("studio-pause-");
        String previous = System.getProperty("erp.studio.stop.file");
        var firstTeardown = new CountDownLatch(1);
        var executions = new AtomicInteger();
        try (var executor = Executors.newSingleThreadExecutor()) {
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
            var suite = new XmlSuite();
            suite.setName("Pause contract");
            var group = new XmlTest(suite);
            group.setXmlClasses(List.of(new XmlClass(PauseProbe.class)));
            var engine = new TestNG();
            engine.setUseDefaultListeners(false);
            engine.setXmlSuites(List.of(suite));
            engine.addListener(new StudioStopControl());
            engine.addListener(
                    new IInvokedMethodListener() {
                        @Override
                        public void afterInvocation(IInvokedMethod method, ITestResult result) {
                            if (method.isTestMethod()
                                    && result.isSuccess()
                                    && executions.incrementAndGet() == 1) {
                                try {
                                    StudioStopControl.setPaused(output, true);
                                } catch (java.io.IOException failure) {
                                    throw new AssertionError(failure);
                                }
                            }
                            if (method.getTestMethod().isAfterMethodConfiguration())
                                firstTeardown.countDown();
                        }
                    });
            var finished = executor.submit(engine::run);
            try {
                Assert.assertTrue(
                        firstTeardown.await(5, TimeUnit.SECONDS), "Teardown must run during pause");
                Assert.expectThrows(
                        TimeoutException.class, () -> finished.get(450, TimeUnit.MILLISECONDS));
                Assert.assertEquals(executions.get(), 1);
                if (resume) StudioStopControl.setPaused(output, false);
                else StudioStopControl.request(output);
                finished.get(5, TimeUnit.SECONDS);
                Assert.assertEquals(executions.get(), resume ? 2 : 1);
            } finally {
                if (!finished.isDone()) finished.cancel(true);
            }
        } finally {
            if (previous == null) System.clearProperty("erp.studio.stop.file");
            else System.setProperty("erp.studio.stop.file", previous);
        }
    }

    public static final class PauseProbe {
        @Test(priority = 1)
        public void first() {}

        @Test(priority = 2)
        public void second() {}

        @AfterMethod(alwaysRun = true)
        public void cleanup() {}
    }

    @Test
    public void stopsNewCasesAndTheirSetupWhileAlwaysRunCleanupStillRuns() throws Exception {
        Path output = Files.createTempDirectory("studio-stop-");
        String previous = System.getProperty("erp.studio.stop.file");
        try {
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
            Probe.output = output;
            Probe.setups = Probe.executed = Probe.cleanups = 0;
            Probe.closed = false;
            var suite = new XmlSuite();
            suite.setName("Cooperative stop contract");
            var test = new XmlTest(suite);
            test.setName("No ERP access");
            test.setXmlClasses(List.of(new XmlClass(Probe.class)));
            var engine = new TestNG();
            engine.setUseDefaultListeners(false);
            engine.setXmlSuites(List.of(suite));
            engine.addListener(new StudioStopControl());
            engine.run();
            Assert.assertEquals(Probe.executed, 1);
            Assert.assertEquals(Probe.setups, 1, "Next case must not create fixtures");
            Assert.assertTrue(Probe.cleanups >= 1);
            Assert.assertTrue(Probe.closed, "AfterClass teardown must not be skipped");
            String original = Files.readString(output.resolve(StudioStopControl.FILE));
            StudioStopControl.request(output);
            Assert.assertEquals(Files.readString(output.resolve(StudioStopControl.FILE)), original);
        } finally {
            if (previous == null) System.clearProperty("erp.studio.stop.file");
            else System.setProperty("erp.studio.stop.file", previous);
        }
    }

    public static final class Probe {
        static Path output;
        static int setups, executed, cleanups;
        static boolean closed;

        @BeforeMethod
        public void setup() {
            setups++;
        }

        @Test(priority = 1)
        public void first() throws Exception {
            executed++;
            StudioStopControl.request(output);
        }

        @Test(priority = 2)
        public void second() {
            executed++;
        }

        @AfterMethod(alwaysRun = true)
        public void cleanup() {
            cleanups++;
        }

        @AfterClass(alwaysRun = true)
        public void close() {
            closed = true;
        }
    }
}

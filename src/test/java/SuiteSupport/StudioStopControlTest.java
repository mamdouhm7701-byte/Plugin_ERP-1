package SuiteSupport;

import org.testng.Assert;
import org.testng.TestNG;
import org.testng.annotations.*;
import org.testng.xml.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class StudioStopControlTest {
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

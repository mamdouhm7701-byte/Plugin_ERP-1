/* شرح الملف: يثبت الالتزام بالعدد اليدوي وبقاء سياسة الموارد التلقائية وحدود الاختيار الصحيحة. */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class WorkerResourcePolicyTest {
    @Test
    public void manualModeHonoursEveryValidCountEvenOnConstrainedHardware() {
        for (int count = 1; count <= 6; count++) {
            Assert.assertEquals(WorkerResourcePolicy.select(count, 0.1, 1, false), count);
            Assert.assertEquals(WorkerResourcePolicy.select(count, 0.1, 1, true), 1);
        }
        Assert.assertEquals(WorkerResourcePolicy.select(6, 8, 16, true), 6);
        Assert.assertEquals(WorkerResourcePolicy.select(6, 8, 4, true), 2);
        for (boolean mode : new boolean[] {true, false})
            for (int invalid : new int[] {0, 7})
                Assert.expectThrows(
                        IllegalArgumentException.class,
                        () -> WorkerResourcePolicy.select(invalid, 8, 16, mode));
    }
}

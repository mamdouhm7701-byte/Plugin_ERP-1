/* شرح الملف: منع استمرار التجربة على فرع أو إعدادات مختلفة عن المطلوب.
 */
package Plugin_ERP.BranchProfiles;

import java.time.Duration;
import java.util.Optional;
import org.openqa.selenium.WebDriver;

public final class BranchProfileGuard {
    private final Optional<BranchProfile> expected;
    private final AdditionalTaxExpectation additional = AdditionalTaxExpectation.capture();

    private BranchProfileGuard(Optional<BranchProfile> expected) {
        this.expected = expected;
    }

    public static BranchProfileGuard capture() {
        return new BranchProfileGuard(BranchProfileScope.currentOrSelected());
    }

    public void verify(WebDriver driver) {
        if (expected.isEmpty()) return;
        var state = BranchProfileReader.captureState(driver, Duration.ofSeconds(30));
        expected.orElseThrow().verify(state.profile());
        additional.verify(state.additionalEnabled(), state.additionalRate());
        StockEffectSelection.verify(driver);
        VerificationSnapshot.verified(driver, state.profile());
    }
}

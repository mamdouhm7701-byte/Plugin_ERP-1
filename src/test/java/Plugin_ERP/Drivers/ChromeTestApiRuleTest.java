package Plugin_ERP.Drivers;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ChromeTestApiRuleTest {
    private static final String URL = "https://test.example.invalid:8080/";
    private static final String KEY = "ERP_TESTURL_API_IPV4";
    private static final Map<String, String> HOSTED =
            Map.of(
                    "GITHUB_ACTIONS",
                    "true",
                    "RUNNER_ENVIRONMENT",
                    "github-hosted",
                    KEY,
                    "192.0.2.7");

    @Test
    public void mapsOnlyTheExactTestService() {
        Assert.assertEquals(
                Chrome.testApiRule(HOSTED, "Test", "TestURL", URL),
                "--host-resolver-rules=MAP api.test.example.invalid 192.0.2.7");
        Assert.assertEquals(Chrome.testApiRule(HOSTED, "Cloud", "TestURL", URL), "");
        Assert.assertEquals(Chrome.testApiRule(HOSTED, "Test", "NewTestURL", URL), "");
        for (String key : HOSTED.keySet()) {
            var missing = new HashMap<>(HOSTED);
            missing.remove(key);
            Assert.assertEquals(Chrome.testApiRule(missing, "Test", "TestURL", URL), "");
        }
        var other = new HashMap<>(HOSTED);
        other.put("RUNNER_ENVIRONMENT", "self-hosted");
        Assert.assertEquals(Chrome.testApiRule(other, "Test", "TestURL", URL), "");
    }

    @Test
    public void refusesMalformedAddressesAndAdditionalRules() {
        for (String address :
                List.of("256.2.3.4", "01.2.3.4", "192.0.2.7,MAP * 192.0.2.8", "example.invalid")) {
            var env = new HashMap<>(HOSTED);
            env.put(KEY, address);
            var error =
                    Assert.expectThrows(
                            IllegalArgumentException.class,
                            () -> Chrome.testApiRule(env, "Test", "TestURL", URL));
            Assert.assertFalse(error.getMessage().contains(address));
        }
    }
}

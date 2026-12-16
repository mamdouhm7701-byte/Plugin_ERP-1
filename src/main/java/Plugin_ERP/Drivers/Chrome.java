/* شرح الملف: فتح متصفح كروم بالطريقة المختارة للتشغيل.
 */
package Plugin_ERP.Drivers;

import Plugin_ERP.Bots.LogUtils;
import Plugin_ERP.Util.PropertyReader;
import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

public class Chrome extends AbstractDriver {
    static String testApiRule(
            Map<String, String> env, String environment, String tenant, String url) {
        String ip = env.getOrDefault("ERP_TESTURL_API_IPV4", "");
        if (ip.isBlank()
                || !"true".equals(env.get("GITHUB_ACTIONS"))
                || !"github-hosted".equals(env.get("RUNNER_ENVIRONMENT"))
                || !"Test".equals(environment)
                || !"TestURL".equals(tenant)) return "";
        var host = java.net.URI.create(url).getHost();
        if (host == null
                || !host.matches("[a-zA-Z0-9.-]+")
                || !ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))
            throw new IllegalArgumentException("Invalid Test API host mapping");
        for (String octet : ip.split("\\.")) {
            if (Integer.parseInt(octet) > 255 || (octet.length() > 1 && octet.startsWith("0")))
                throw new IllegalArgumentException("Invalid Test API address");
        }
        return "--host-resolver-rules=MAP api." + host + " " + ip;
    }

    private ChromeOptions getOptions() { // options

        ChromeOptions options = new ChromeOptions();
        if (Boolean.getBoolean("chrome.noProxyServer")) options.addArguments("--no-proxy-server");
        options.addArguments("--start-maximized");
        options.addArguments("--force-device-scale-factor=0.9");
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--disable-notifications");
        options.addArguments("--incognito");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--disable-infobars");
        options.addArguments("--disable-extensions");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        Map<String, Object> downloadPreferences = new HashMap<>();
        downloadPreferences.put(
                "download.default_directory",
                Path.of(System.getProperty("user.dir"), "target", "cash-export-downloads")
                        .toAbsolutePath()
                        .toString());
        downloadPreferences.put("download.prompt_for_download", false);
        downloadPreferences.put("download.directory_upgrade", true);
        options.setExperimentalOption("prefs", downloadPreferences);
        String executionType = PropertyReader.getProperty("ExecutionType");
        if ("LocalHeadless".equalsIgnoreCase(executionType)) {
            options.addArguments("--headless=new");
            if (!System.getenv().getOrDefault("ERP_TESTURL_API_IPV4", "").isBlank()) {
                String rule =
                        testApiRule(
                                System.getenv(),
                                PropertyReader.getProperty("Environment"),
                                PropertyReader.getProperty("Tenant"),
                                PropertyReader.getApplicationUrl());
                if (!rule.isEmpty()) {
                    options.addArguments(rule);
                    LogUtils.info("Hosted Test API mapping enabled for this Chrome session");
                }
            }
            options.addArguments("--window-size=1920,1080");
        }
        options.setAcceptInsecureCerts(true);
        String strategy = PropertyReader.getProperty("chrome.pageLoadStrategy");
        options.setPageLoadStrategy(
                strategy == null
                        ? PageLoadStrategy.EAGER
                        : PageLoadStrategy.valueOf(
                                strategy.trim().toUpperCase(java.util.Locale.ROOT)));

        return options;
    }

    @Override
    public WebDriver createDriver() {
        String type = PropertyReader.getProperty("ExecutionType");

        if (type == null) {
            LogUtils.error("ExecutionType is null");
            throw new IllegalArgumentException("ExecutionType is null");
        }

        // Local + LocalHeadless
        if (type.equalsIgnoreCase("Local") || type.equalsIgnoreCase("LocalHeadless")) {
            return new ChromeDriver(getOptions());
        }

        // Remote
        if (type.equalsIgnoreCase("Remote")) {
            try {
                String host = remotehost;
                String port = remoteport;

                String gridUrl = "http://" + host + ":" + port + "/wd/hub";
                return new RemoteWebDriver(new URL(gridUrl), getOptions());
            } catch (Exception e) {
                LogUtils.error("Failed to create RemoteWebDriver: " + e.getMessage());
                throw new RuntimeException("Failed to create RemoteWebDriver", e);
            }
        }

        LogUtils.error("Invalid Execution Type: " + type);
        throw new IllegalArgumentException("Invalid Execution Type: " + type);
    }
}

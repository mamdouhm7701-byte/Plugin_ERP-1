import Plugin_ERP.Util.ApiLoginSession;
import org.openqa.selenium.json.Json;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.*;

/** One isolated browser per linked account. The wire never returns credentials or raw exceptions. */
public final class ErpWorker {
    private static final Json JSON = new Json();
    private WebDriver driver;
    private String origin;
    private List<WebElement> controls = List.of();
    private String revision;
    private String stage = "starting";

    public static void main(String[] args) throws Exception {
        PrintStream wire = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        System.setOut(System.err);
        ErpWorker worker = new ErpWorker();
        Runtime.getRuntime().addShutdownHook(new Thread(worker::close));
        try (var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) {
                Map<String, Object> request = JSON.toType(line, Map.class);
                try {
                    Object result = worker.execute(request);
                    send(wire, Map.of("id", String.valueOf(request.get("id")), "result", result));
                } catch (Throwable failure) {
                    send(wire, Map.of("id", String.valueOf(request.get("id")), "stage", worker.stage,
                            "failureClass", failure.getClass().getSimpleName(),
                            "error", "ERP operation failed (" + failure.getClass().getSimpleName()
                            + "). Inspect the screen before retrying. A write may already have completed."));
                }
                wire.flush();
            }
        } finally { worker.close(); }
    }

    private static void send(PrintStream wire, Object value) {
        StringBuilder line = new StringBuilder();
        try (var output = JSON.newOutput(line)) {
            output.setPrettyPrint(false).write(value);
        }
        wire.println(line);
    }

    private Object execute(Map<String, Object> request) {
        String action = String.valueOf(request.get("action"));
        if (action.equals("health")) return Map.of("status", "ready", "sample", "السطر الأول\nالسطر الثاني");
        if (action.equals("login")) {
            origin = String.valueOf(request.get("domain"));
            System.setProperty("Environment", "Test");
            System.setProperty("TestURL", origin + "/#/login");
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--headless=new", "--window-size=1440,1000", "--disable-dev-shm-usage");
            if (System.getenv("ERP_CHROME_BINARY") != null) options.setBinary(System.getenv("ERP_CHROME_BINARY"));
            stage = "opening_browser";
            driver = new ChromeDriver(options);
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(45));
            driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(35));
            stage = "opening_login";
            driver.get(origin + "/#/login");
            stage = "authentication";
            ApiLoginSession.login(driver, String.valueOf(request.get("username")), String.valueOf(request.get("password")));
            stage = "reading_screen";
            return snapshot();
        }
        if (driver == null) throw new IllegalStateException("Sign in first");
        if (action.equals("navigate")) {
            String route = String.valueOf(request.get("route"));
            if (!route.startsWith("/") || route.contains(":") || route.contains("?"))
                throw new IllegalArgumentException("Use an ERP hash route from an inspected link");
            driver.get(origin + "/#" + route);
        } else if (action.equals("switch_tab")) {
            int index = ((Number) request.get("index")).intValue();
            driver.switchTo().window(new ArrayList<>(driver.getWindowHandles()).get(index));
        } else if (!action.equals("inspect")) {
            if (!Objects.equals(revision, String.valueOf(request.get("revision"))))
                throw new IllegalStateException("Inspect again to refresh control references");
            WebElement element = controls.get(((Number) request.get("control")).intValue());
            revision = null;
            String type = element.getDomAttribute("type");
            if ("password".equalsIgnoreCase(type) || "file".equalsIgnoreCase(type))
                throw new IllegalArgumentException("This control requires the connection page or user interaction");
            if (action.equals("click")) {
                String href = element.getDomAttribute("href");
                if (href != null && !href.isBlank()) {
                    URI target = URI.create(driver.getCurrentUrl()).resolve(href);
                    String targetHost = target.getHost();
                    if (!Objects.equals(targetHost, URI.create(origin).getHost())
                            && !Objects.equals(targetHost, "reporting2.plugin-erp.com"))
                        throw new IllegalArgumentException("Link leaves the linked ERP environment");
                }
                element.click();
            }
            else if (action.equals("fill")) {
                element.clear();
                element.sendKeys(String.valueOf(request.get("value")));
            } else if (action.equals("select")) new Select(element).selectByVisibleText(String.valueOf(request.get("value")));
            else if (action.equals("key")) {
                Keys key = switch (String.valueOf(request.get("key"))) {
                    case "Enter" -> Keys.ENTER;
                    case "Escape" -> Keys.ESCAPE;
                    case "ArrowDown" -> Keys.ARROW_DOWN;
                    case "Tab" -> Keys.TAB;
                    default -> throw new IllegalArgumentException("Unsupported key");
                };
                element.sendKeys(key);
            } else throw new IllegalArgumentException("Unknown operation");
        }
        return snapshot();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> snapshot() {
        new WebDriverWait(driver, Duration.ofSeconds(35)).until(d -> {
            JavascriptExecutor js = (JavascriptExecutor) d;
            return Boolean.TRUE.equals(js.executeScript("return document.readyState !== 'loading' && !document.querySelector('.loading-bg')"));
        });
        URI current = URI.create(driver.getCurrentUrl());
        String host = current.getHost();
        String tenantHost = URI.create(origin).getHost();
        if (!Objects.equals(host, tenantHost) && !Objects.equals(host, "reporting2.plugin-erp.com"))
            throw new IllegalStateException("Browser left the linked ERP environment");
        controls = driver.findElements(By.cssSelector("a,button,input:not([type=hidden]),textarea,select,[role=option],[role=combobox],[role=tab]"))
                .stream().filter(WebElement::isDisplayed).limit(350).toList();
        revision = UUID.randomUUID().toString();
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < controls.size(); i++) {
            WebElement element = controls.get(i);
            Object detail = ((JavascriptExecutor) driver).executeScript("""
                const e=arguments[0],secret=e.type==='password';
                const label=e.labels?.[0]?.innerText || e.getAttribute('aria-label') || e.placeholder || e.title || '';
                const href=e.getAttribute('href');
                return {tag:e.tagName.toLowerCase(),type:e.type||'',label,
                  text:(e.innerText||'').slice(0,150),value:secret?'[hidden]':(e.value||'').slice(0,500),
                  route:href?.startsWith('#/')?href.slice(1):null,disabled:!!e.disabled};
                """, element);
            Map<String, Object> item = new LinkedHashMap<>((Map<String, Object>) detail);
            item.put("control", i);
            items.add(item);
        }
        String text = driver.findElement(By.tagName("body")).getText();
        return Map.of("revision", revision, "page", current.getScheme() + "://" + host + current.getPath()
                + (current.getFragment() == null ? "" : "#" + current.getFragment().split("\\?")[0]),
                "text", text.substring(0, Math.min(text.length(), 24000)), "controls", items,
                "tabCount", driver.getWindowHandles().size());
    }

    private void close() {
        if (driver != null) { try { driver.quit(); } catch (RuntimeException ignored) {} driver = null; }
    }
}

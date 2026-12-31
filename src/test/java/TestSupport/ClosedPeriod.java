package TestSupport;

import static TestSupport.BasicDataFixtures.fields;

import Plugin_ERP.Drivers.Chrome;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.*;
import io.qameta.allure.Allure;
import java.time.*;
import java.util.*;
import java.util.function.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;

/**
 * Azure 8653. Vary the branch interval instead of backdating movements or opening a fiscal year.
 */
public final class ClosedPeriod implements AutoCloseable {
    public enum Case {
        INSIDE(-1, 1, false),
        NEW_SESSION(-1, 1, false),
        FIRST(0, 2, false),
        LAST(-2, 0, false),
        BEFORE(1, 3, true),
        AFTER(-3, -1, true),
        ADMIN(-1, 1, true);
        final int from, to;
        public final boolean allowed;

        Case(int from, int to, boolean allowed) {
            this.from = from;
            this.to = to;
            this.allowed = allowed;
        }

        Map<String, Object> settings(LocalDate day) {
            return Map.of(
                    "enableClosedPeriod",
                    true,
                    "closedPeriodFromDate",
                    day.plusDays(from).toString(),
                    "closedPeriodToDate",
                    day.plusDays(to).toString());
        }
    }

    @DataProvider(name = "closedPeriod")
    public static Object[][] cases() {
        // Optional rerun selection, e.g. ERP_8653_CASES=INSIDE,FIRST. Unset runs every case.
        String only = System.getenv("ERP_8653_CASES");
        var picked =
                only == null || only.isBlank()
                        ? List.of(Case.values())
                        : Arrays.stream(only.split(","))
                                .map(String::trim)
                                .map(Case::valueOf)
                                .toList();
        return picked.stream().map(row -> new Object[] {row}).toArray(Object[][]::new);
    }

    private final String username = "qa_period_" + UUID.randomUUID().toString().replace("-", "");
    private final String password = UUID.randomUUID() + "Aa1!";
    private final Set<String> permissions;
    private BasicDataFixtures users;
    private BasicDataFixtures.Record operator;
    private FixtureSession branch;
    private LocalDate day;
    private Case row;

    public ClosedPeriod(String... permissions) {
        this.permissions = Set.of(permissions);
        if (this.permissions.contains("skipClosedPeriod"))
            throw new IllegalArgumentException("Bypass not allowed");
    }

    public void run(WebDriver owner, Case scenario, Runnable prepare, Consumer<WebDriver> attempt)
            throws Exception {
        Assert.assertEquals(PropertyReader.getProperty("Environment"), "Test");
        day = LocalDate.now(ZoneId.of("Africa/Cairo"));
        row = scenario;
        if (branch == null) branch = new FixtureSession(owner);
        branch.verify();
        try (var period = new OwnedBranchOptions(owner, row.settings(day))) {
            prepare.run();
            if (row == Case.ADMIN) {
                verify(owner);
                attempt.accept(owner);
                return;
            }
            if (users == null) {
                users = new BasicDataFixtures(owner);
                users.beginScenario();
                var candidate =
                        users.fixture(
                                "period-operator",
                                "users",
                                fields(
                                        "userName",
                                        username,
                                        "passwordHash",
                                        password,
                                        "isAdmin",
                                        false,
                                        "isActive",
                                        true,
                                        "maxAllowedDiscount",
                                        0,
                                        "permissions",
                                        permissions.stream()
                                                .sorted()
                                                .map(id -> fields("permissionId", id))
                                                .toList(),
                                        "branches",
                                        List.of(fields("branchId", branch.branchId)),
                                        "defaultOtherPaymentMethods",
                                        List.of(),
                                        "imageUrl",
                                        "",
                                        "phone",
                                        "",
                                        "email",
                                        "",
                                        "base64Image",
                                        "",
                                        "imageExtension",
                                        ""));
                var stored = users.read(candidate);
                Assert.assertEquals(stored.get("isAdmin"), false);
                Assert.assertEquals(
                        ((List<?>) stored.get("permissions"))
                                .stream()
                                        .map(p -> ((Map<?, ?>) p).get("permissionId"))
                                        .collect(java.util.stream.Collectors.toSet()),
                        permissions);
                operator = candidate;
            }
            Assert.assertNotNull(operator, "Operator provisioning failed");
            WebDriver actor = BrowserSessionHealth.decorate(new Chrome().createDriver());
            try {
                actor.manage().window().setSize(new Dimension(1920, 1080));
                actor.get(PropertyReader.getApplicationUrl() + "/#/login");
                var login = new LoginPage(actor);
                login.Login(
                        LoginUsernames.withinSameCompany(
                                PropertyReader.getValidUsername(), username),
                        password);
                login.assertAuthenticatedBranch(branch.branchId, operator.id());
                verify(actor);
                attempt.accept(actor);
            } catch (Throwable failure) {
                // The listener only sees the owner window; keep the restricted user's screen.
                try {
                    Allure.addAttachment(
                            "Restricted user screen",
                            "image/png",
                            new java.io.ByteArrayInputStream(
                                    ((TakesScreenshot) actor).getScreenshotAs(OutputType.BYTES)),
                            "png");
                } catch (RuntimeException capture) {
                    failure.addSuppressed(capture);
                }
                throw failure;
            } finally {
                actor.quit();
            }
        }
    }

    private Map<?, ?> loadedContext(WebDriver actor) {
        var context =
                (Map<?, ?>)
                        VueComponentAccess.execute(
                                actor,
                                """
            const r=erpVue.root(),g=r.$store.getters,b=g['app/currentBranch'];
            if(!b?.id||typeof b.enableClosedPeriod!=='boolean')return null;
            return {origin:location.origin,branch:b.id,admin:g['auth/profile'].isAdmin,
              bypass:r.$can('skipClosedPeriod'),enabled:b.enableClosedPeriod,
              from:b.closedPeriodFromDate?.slice(0,10),to:b.closedPeriodToDate?.slice(0,10)};
            """);
        return context;
    }

    private void verify(WebDriver actor) {
        // Login can publish the branch ID before its options arrive. A false flag is definitive.
        var context =
                new WebDriverWait(actor, Duration.ofSeconds(25))
                        .withMessage("The session did not load the branch period settings")
                        .until(this::loadedContext);
        Assert.assertEquals(context.get("origin"), branch.origin);
        Assert.assertEquals(context.get("branch"), branch.branchId);
        Assert.assertEquals(context.get("admin"), row == Case.ADMIN, "Wrong principal");
        Assert.assertEquals(
                context.get("bypass"), row == Case.ADMIN, "Unexpected closed-period permission");
        Assert.assertEquals(context.get("enabled"), true);
        Assert.assertEquals(context.get("from"), day.plusDays(row.from).toString());
        Assert.assertEquals(context.get("to"), day.plusDays(row.to).toString());
        Allure.addAttachment(
                "Closed period",
                row + " | " + context.get("from") + " .. " + context.get("to") + " | " + day);
    }

    public void draft(WebDriver actor) {
        verify(actor);
        var value =
                VueComponentAccess.execute(
                        actor,
                        """
            const r=erpVue.root(),vm=r.$router.currentRoute.matched.at(-1).instances.default;
            const item=vm.selectedItem;
            return item?.transactionDate??item?.voucherDate??item?.date??item?.stocktakingDate??
              Object.keys(item||{}).filter(k=>/date/i.test(k));
            """);
        checkDate(value);
    }

    public void saved(Map<String, Object> stored, String marker) {
        Assert.assertTrue(row.allowed, "Unexpected save in closed period");
        Assert.assertNotNull(stored);
        Assert.assertNotNull(stored.get("id"));
        Assert.assertEquals(
                stored.get(stored.containsKey("notes") ? "notes" : "description"), marker);
        checkDate(
                stored.getOrDefault(
                        "transactionDate",
                        stored.getOrDefault(
                                "voucherDate",
                                stored.getOrDefault("date", stored.get("stocktakingDate")))));
    }

    private void checkDate(Object value) {
        Assert.assertTrue(
                value instanceof String date
                        && (date.equals(day.toString()) || date.startsWith(day + "T")),
                "Expected document day " + day + ", got " + value);
    }

    public enum Capture {
        SALES("__salesQA"),
        PURCHASE("__purchaseQA"),
        RECEIPT("__financialQA"),
        ADDITION("__storeQA"),
        BASIC("__basicDataQA");

        private final String key;

        Capture(String key) {
            this.key = key;
        }

        Counts read(WebDriver actor) {
            var snapshot =
                    (List<?>)
                            VueComponentAccess.execute(
                                    actor,
                                    """
                const c=window[arguments[0]];
                if(!c || !Array.isArray(c.saves))return null;
                return [c.attempts?.length??0,c.errors?.length??0,c.pending,c.saves.length];
                """,
                                    key);
            Assert.assertNotNull(snapshot, "Missing save capture " + name());
            return new Counts(
                    ((Number) snapshot.get(0)).intValue(),
                    ((Number) snapshot.get(1)).intValue(),
                    ((Number) snapshot.get(2)).intValue(),
                    ((Number) snapshot.get(3)).intValue());
        }
    }

    record Counts(int attempts, int errors, int pending, int saved) {
        void assertRejected(Counts before) {
            Assert.assertEquals(before.pending, 0, "Pending request before save");
            Assert.assertEquals(pending, 0, "Unresolved save");
            Assert.assertEquals(saved, before.saved, "Unexpected saved document");
            int submitted = attempts - before.attempts;
            Assert.assertTrue(submitted == 0 || submitted == 1, "Unexpected number of submissions");
            Assert.assertEquals(
                    errors - before.errors, submitted, "Missing rejection for submitted document");
        }
    }

    static boolean closedPeriodError(String text, String translation) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.contains(translation)
                || normalized.matches(".*(?:ضمن|داخل|في) (?:ال)?فترة (?:مالية )?مغلقة.*")
                || normalized.matches(".*الفترة (?:المالية )?مغلقة(?:[ .،!].*)?");
    }

    public void rejected(WebDriver actor, Runnable save, Capture capture) {
        Assert.assertFalse(row.allowed);
        // Some screens show the server's English text on the Arabic UI, so accept both locales.
        var messages =
                ((List<?>)
                                VueComponentAccess.execute(
                                        actor,
                                        "const r=erpVue.root();return ['ar','en'].map(l=>r.$t('dateInClosedPeriod',l));"))
                        .stream().map(String::valueOf).toList();
        Assert.assertTrue(
                messages.stream().noneMatch(m -> m.isBlank() || m.equals("dateInClosedPeriod")));
        Predicate<String> rejection =
                text -> messages.stream().anyMatch(m -> closedPeriodError(text, m));
        var feedback =
                By.cssSelector(
                        ".swal2-title,.swal2-html-container,.swal2-content,.toast-body,.b-toast-danger,.invalid-feedback,.alert-danger,.v-toast__item--error .v-toast__text");
        Supplier<List<String>> visible =
                () ->
                        actor.findElements(feedback).stream()
                                .filter(WebElement::isDisplayed)
                                .map(WebElement::getText)
                                .filter(t -> !t.isBlank())
                                .toList();
        Assert.assertFalse(
                visible.get().stream().anyMatch(rejection), "Stale closed-period feedback");
        var before = capture.read(actor);
        Assert.assertEquals(before.pending(), 0, "Pending request before save");
        save.run();
        var observed = new LinkedHashSet<String>();
        var wait =
                new WebDriverWait(actor, Duration.ofSeconds(15))
                        .ignoring(StaleElementReferenceException.class)
                        .withMessage(
                                () ->
                                        "Expected the closed-period rejection. Feedback: "
                                                + observed);
        var feedbackText =
                wait.until(
                        d -> {
                            var shown = visible.get();
                            observed.addAll(shown);
                            return shown.stream().filter(rejection).findFirst().orElse(null);
                        });
        var after =
                wait.until(
                        d -> {
                            var counts = capture.read(actor);
                            return counts.pending() == 0 ? counts : null;
                        });
        after.assertRejected(before);
        Allure.addAttachment(
                "Rejection",
                feedbackText + " | submissions=" + (after.attempts() - before.attempts()));
    }

    public void basicSave(
            WebDriver actor,
            BasicDataFixtures data,
            String endpoint,
            String marker,
            Runnable submit) {
        draft(actor);
        var capture = new BasicDataUiCapture(data, actor, data.journalSuffix(), data.reservedNames);
        capture.installCapture();
        try {
            if (row.allowed) {
                submit.run();
                var record =
                        new WebDriverWait(actor, Duration.ofSeconds(25))
                                .until(
                                        d -> {
                                            capture.collectUi();
                                            return data.captured(endpoint, marker);
                                        });
                saved(data.read(record), marker);
            } else {
                rejected(actor, submit, Capture.BASIC);
            }
        } finally {
            capture.awaitUiSettled();
            capture.collectUi();
            if (!row.allowed) Assert.assertNull(data.captured(endpoint, marker));
        }
    }

    @Override
    public void close() {
        if (users != null) users.close();
    }
}

/* شرح الملف: إنشاء فرع جديد للتجربة ومراجعة إعداداته.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.*;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;

public final class BusinessBranchPreparation {
    private BusinessBranchPreparation() {}

    static Map<String, Object> ownedBranchPayload(
            Map<String, Object> defaults, String name, BusinessRunRequest request) {
        var payload = new LinkedHashMap<>(defaults);
        payload.remove("id");
        if (payload.get("scalesNature") == null) payload.put("scalesNature", 0);
        payload.put("arabicName", name);
        payload.put("englishName", name);
        // Only the new owned branch: regression price-list cases require this visible control.
        payload.put("enablePriceLists", true);
        payload.putAll(request.fields());
        return payload;
    }

    static void verifyCreationOrigin(String actualOrigin, String requestedUrl) {
        var actual = java.net.URI.create(actualOrigin).resolve("/");
        var requested = java.net.URI.create(requestedUrl).resolve("/");
        if (!actual.equals(requested))
            throw new IllegalStateException(
                    "Authenticated origin differs from the selected target; branch creation"
                            + " refused");
    }

    static String activityLabel(List<? extends Map<String, ?>> options, String activity) {
        var matches = options.stream().filter(option -> activity.equals(option.get("id"))).toList();
        if (matches.size() != 1
                || !(matches.getFirst().get("arabicName") instanceof String name)
                || name.isBlank())
            throw new IllegalStateException(
                    "Native activity option is missing or ambiguous: " + activity);
        return name;
    }

    public static BranchProfile prepare(BusinessRunRequest request, Path project, Path output)
            throws Exception {
        return prepare(request, project, output, profile -> {});
    }

    static BranchProfile prepare(
            BusinessRunRequest request,
            Path project,
            Path output,
            java.util.function.Consumer<BranchProfile> confirmedCreation)
            throws Exception {
        return prepare(request, project, output, confirmedCreation, false);
    }

    static BranchProfile prepareAudit(
            BusinessRunRequest request,
            Path project,
            Path output,
            java.util.function.Consumer<BranchProfile> confirmedCreation)
            throws Exception {
        return prepare(request, project, output, confirmedCreation, true);
    }

    private static BranchProfile prepare(
            BusinessRunRequest request,
            Path project,
            Path output,
            java.util.function.Consumer<BranchProfile> confirmedCreation,
            boolean audit)
            throws Exception {
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("request.json"),
                new org.json.JSONObject(request.fields()).toString(2),
                StandardOpenOption.CREATE_NEW);
        migrateLegacyRegistries(project);
        var driver = WebDriverFactory.initDriver();
        try {
            openLogin(driver, PropertyReader.getApplicationUrl());
            var login = new LoginPage(driver);
            if ("api".equalsIgnoreCase(PropertyReader.getProperty("login.mode")))
                ApiLoginSession.login(
                        driver,
                        PropertyReader.getValidUsername(),
                        PropertyReader.getValidPassword());
            else login.Login(PropertyReader.getValidUsername(), PropertyReader.getValidPassword());
            login.AssertLoginPageTitle();
            var original = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
            verifyCreationOrigin(original.origin(), PropertyReader.getApplicationUrl());
            Path identityScope = audit ? AuditBranchRetention.identityScope(project) : output;
            boolean reusingAudit =
                    audit
                            && Files.exists(
                                    registryPath(
                                            project,
                                            creationKey(
                                                    request, original.origin(), identityScope)));
            CapacityPreflight.verify(driver, output, !reusingAudit);
            Files.copy(
                    output.resolve("capacity-preflight.json"),
                    output.resolve("capacity-before-branch.json"));
            Path profiles = project.resolve("config/branch-profiles");
            Files.createDirectories(profiles);
            BranchProfile selected =
                    create(
                            driver,
                            request,
                            project,
                            profiles,
                            output,
                            original.origin(),
                            confirmedCreation,
                            audit,
                            identityScope,
                            "QA-BUS-",
                            Map.of());
            // Newly created branches enter the header menu only after session hydration.
            driver.get(original.origin() + "/#/");
            driver.navigate().refresh();
            BranchProfileReader.capture(driver, Duration.ofSeconds(30));
            BranchSessionSelector.select(driver, selected);
            request.verify(read(driver, selected.expected().branchId()), original.origin());
            selected.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
            CapacityPreflight.verify(driver, output, false);
            Files.writeString(
                    output.resolve("verified.json"),
                    new org.json.JSONObject(
                                    Map.of(
                                            "profile",
                                            selected.name(),
                                            "fingerprint",
                                            selected.fingerprint(),
                                            "expected",
                                            selected.expected().fields(),
                                            "business",
                                            request.fields(),
                                            "verified",
                                            true))
                            .toString(2),
                    StandardOpenOption.CREATE_NEW);
            return selected;
        } catch (Exception | AssertionError failure) {
            try {
                if (failure instanceof Plugin_ERP.Util.ApiLoginFailure loginFailure)
                    Files.writeString(
                            output.resolve("authentication-failure.json"),
                            new org.json.JSONObject(loginFailure.safeDetails()).toString(2));
                if (driver instanceof TakesScreenshot camera)
                    Files.write(
                            output.resolve("failure.png"),
                            camera.getScreenshotAs(OutputType.BYTES));
            } catch (Exception | AssertionError evidenceFailure) {
                failure.addSuppressed(evidenceFailure);
            }
            throw failure;
        } finally {
            WebDriverFactory.quitDriver();
        }
    }

    static void openLogin(WebDriver driver, String url) {
        var timeouts = driver.manage().timeouts();
        Duration previous = timeouts.getPageLoadTimeout();
        // The first document loads ERP's uncached scripts before branch setup can begin.
        timeouts.pageLoadTimeout(Duration.ofSeconds(120));
        driver.get(url.replaceAll("/+$", "") + "/#/login");
        // A failed navigation discards this browser in prepare's finally block.
        timeouts.pageLoadTimeout(previous);
    }

    static Path registryPath(Path project, String key) throws java.io.IOException {
        if (!key.matches("[a-f0-9]{16}"))
            throw new IllegalArgumentException("Invalid owned branch registry key");
        Path durable = project.resolve("config/business-branch-state").resolve(key + ".json");
        Files.createDirectories(durable.getParent());
        Path legacy = project.resolve("target/business-branch-registry").resolve(key + ".json");
        if (!Files.exists(durable) && Files.isRegularFile(legacy)) Files.copy(legacy, durable);
        return durable;
    }

    static void migrateLegacyRegistries(Path project) throws java.io.IOException {
        Path legacy = project.resolve("target/business-branch-registry");
        if (!Files.isDirectory(legacy)) return;
        try (var files = Files.list(legacy)) {
            for (Path file :
                    files.filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().matches("[a-f0-9]{16}\\.json"))
                            .toList())
                registryPath(project, file.getFileName().toString().substring(0, 16));
        }
    }

    static String creationKey(BusinessRunRequest request, String origin, Path output)
            throws Exception {
        return HexFormat.of()
                .formatHex(
                        java.security.MessageDigest.getInstance("SHA-256")
                                .digest(
                                        (origin
                                                        + "\n"
                                                        + output.toAbsolutePath().normalize()
                                                        + "\n"
                                                        + new TreeMap<>(request.fields()))
                                                .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .substring(0, 16);
    }

    /** Non-mutating preflight: prove existing cleanup journals can be read before creating a branch. */
    public static void verifyCostV2CleanupReadable(Path project) throws Exception {
        BusinessBranchCleanup.pendingRecoveryFiles(project,"COST_V2_PREFLIGHT_NO_BRANCH");
    }

    public static BranchProfile prepareCostV2(
            WebDriver driver, BusinessRunRequest request, Path project, Path output,
            Map<String,Object> settings) throws Exception {
        Set<String> required=Set.of("costPricePolicy","immediatelyUpdateItemBalanceOnSales",
                "immediatelyUpdateItemBalanceOnPurch");
        var allowed=new java.util.HashSet<>(required);
        allowed.add("enableStorageTransferAcceptance");
        allowed.add("negativeItemBalancePolicy");
        allowed.add("enablePurchaseCosts");
        allowed.addAll(Set.of("enableClosedPeriod","closedPeriodFromDate","closedPeriodToDate"));
        if (!settings.keySet().containsAll(required) || !allowed.containsAll(settings.keySet())
                || settings.containsKey("enablePurchaseCosts")&&!(settings.get("enablePurchaseCosts") instanceof Boolean)
                || settings.containsKey("negativeItemBalancePolicy")
                    && !Set.of("None","Warning","Error").contains(settings.get("negativeItemBalancePolicy"))
                || settings.containsKey("enableStorageTransferAcceptance")
                    && !(settings.get("enableStorageTransferAcceptance") instanceof Boolean)
                || !Set.of("PricesAverage","LastPrice").contains(settings.get("costPricePolicy"))
                || !(settings.get("immediatelyUpdateItemBalanceOnSales") instanceof Boolean)
                || !(settings.get("immediatelyUpdateItemBalanceOnPurch") instanceof Boolean))
            throw new IllegalArgumentException("Invalid Cost V2 owned branch settings");
        if(settings.containsKey("enableClosedPeriod")||settings.containsKey("closedPeriodFromDate")||settings.containsKey("closedPeriodToDate")){
            boolean disabledWithoutDates=Boolean.FALSE.equals(settings.get("enableClosedPeriod"))
                    &&!settings.containsKey("closedPeriodFromDate")&&!settings.containsKey("closedPeriodToDate");
            if(!disabledWithoutDates){
              if(!Boolean.TRUE.equals(settings.get("enableClosedPeriod")))throw new IllegalArgumentException("Explicit owned closed-period range required");
              try{
                var from=java.time.LocalDate.parse((String)settings.get("closedPeriodFromDate"));
                var to=java.time.LocalDate.parse((String)settings.get("closedPeriodToDate"));
                if(to.isBefore(from))throw new IllegalArgumentException("Owned closed-period dates reversed");
              }catch(java.time.format.DateTimeParseException|ClassCastException|NullPointerException invalid){
                throw new IllegalArgumentException("Owned closed-period ISO dates required",invalid);
              }
            }
        }
        verifyCostV2CleanupReadable(project);
        var original=BranchProfileReader.capture(driver,Duration.ofSeconds(60));
        verifyCreationOrigin(original.origin(),CostV2Target.origin());
        Path normalized=output.toAbsolutePath().normalize();
        if (!normalized.startsWith(project.toAbsolutePath().normalize().resolve("CostCalculationV2")))
            throw new IllegalArgumentException("Cost V2 evidence must stay in its workspace");
        Files.createDirectories(normalized);
        Files.writeString(normalized.resolve("execution-target.json"),CostV2Target.configuration().toString(2),StandardOpenOption.CREATE_NEW);
        Files.createDirectories(project.resolve("config/branch-profiles"));
        Files.writeString(normalized.resolve("cost-settings.json"),
                new org.json.JSONObject(settings).toString(2),StandardOpenOption.CREATE_NEW);
        return create(driver,request,project,project.resolve("config/branch-profiles"),normalized,
                original.origin(),profile->{},false,normalized,"COST_V2_TEST-",Map.copyOf(settings));
    }

    public static void cleanupCostV2(WebDriver driver, Path project, BranchProfile profile,
                                     Path output) throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}"))
            throw new IllegalArgumentException("Invalid Cost V2 branch profile");
        CostV2Target.requireKnownOrigin(profile.expected().origin());
        Path registry=registryPath(project,profile.name().substring(9));
        var state=new org.json.JSONObject(Files.readString(registry));
        if (!("COST_V2_TEST-"+profile.name().substring(9)).equals(state.optString("owner")))
            throw new IllegalStateException("Cost V2 branch owner mismatch");
        BusinessBranchCleanup.remove(project,profile,output,driver);
    }

    private static void verifyCostSettings(Map<String,Object> stored, Map<String,Object> expected) {
        for (var field:expected.entrySet()) {
            if(Set.of("closedPeriodFromDate","closedPeriodToDate").contains(field.getKey())){
                Object value=stored.get(field.getKey());
                // Native isAllowedPeriod explicitly truncates both bounds to complete days.
                if(!(value instanceof String date)||date.length()<10||!date.substring(0,10).equals(field.getValue()))
                    throw new IllegalStateException("Owned closed-period date readback differs: "+field.getKey());
                continue;
            }
            if (!Objects.equals(stored.get(field.getKey()),field.getValue()))
                throw new IllegalStateException("Owned cost policy mismatch: "+field.getKey());
        }
    }

    private static BranchProfile create(
            WebDriver driver,
            BusinessRunRequest request,
            Path project,
            Path profiles,
            Path output,
            String origin,
            java.util.function.Consumer<BranchProfile> confirmedCreation,
            boolean audit,
            Path identityScope,
            String ownerPrefix,
            Map<String,Object> costSettings)
            throws Exception {
        String key = creationKey(request, origin, identityScope);
        if (!costSettings.isEmpty())
            key=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest((key+"\n"+new TreeMap<>(costSettings))
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8))).substring(0,16);
        String name = ownerPrefix + key;
        String profileName = "business-" + key;
        Path registry = registryPath(project, key);
        if (Files.exists(registry)) {
            var pending = new org.json.JSONObject(Files.readString(registry));
            if (audit && !"AUDIT".equals(pending.optString("purpose")))
                throw new IllegalStateException("Dedicated audit branch purpose mismatch");
            if (!origin.equals(pending.optString("origin"))
                    || !name.equals(pending.optString("owner"))
                    || !profileName.equals(pending.optString("profile")))
                throw new IllegalStateException(
                        "Owned branch registry identity changed; creation and reuse refused");
            if (!pending.has("branchId"))
                throw new IllegalStateException(
                        "An earlier branch creation has an unresolved response. Inspect "
                                + registry
                                + " before retrying; duplicate creation refused");
            var stored = read(driver, pending.getString("branchId"));
            request.verify(stored, origin);
            verifyCostSettings(stored,costSettings);
            if (!pending.getString("owner").equals(stored.get("arabicName")))
                throw new IllegalStateException("Branch ownership changed");
            return publish(profiles, pending.getString("profile"), snapshot(stored, origin));
        }
        var page = new ScreenPage(driver);
        page.open("branches/new", "انشاء فرع");
        var wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        @SuppressWarnings("unchecked")
        var activities =
                (List<Map<String, ?>>)
                        wait.until(
                                d ->
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const vm=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                                                return Array.isArray(vm?.activites)&&vm.activites.length?vm.activites:null;
                                                """));
        page.choose("نوع النشاط", activityLabel(activities, request.activity().code()));
        @SuppressWarnings("unchecked")
        Map<String, Object> defaults =
                (Map<String, Object>)
                        wait.until(
                                d ->
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const r=erpVue.root()?.$router?.currentRoute,vm=r?.matched?.at(-1)?.instances?.default;
                                                const value=vm?.selectedItem;
                                                return r?.path==='/branches/new'&&value&&!value.id&&
                                                  ['discountLevel','taxPolicy','stocktakingMethod','accounts','stores','scalesNature'].every(k=>k in value)&&value.accounts&&'salesAccountId' in value.accounts?JSON.parse(JSON.stringify(value)):null;
                                                """));
        var payload = ownedBranchPayload(defaults, name, request);
        payload.putAll(costSettings);
        var ownership =
                new org.json.JSONObject(
                        Map.of(
                                "owner",
                                name,
                                "profile",
                                profileName,
                                "origin",
                                origin,
                                "business",
                                request.fields(),
                                "status",
                                "CREATE_PENDING",
                                "retained",
                                true));
        Files.writeString(registry, ownership.toString(2), StandardOpenOption.CREATE_NEW);
        if (audit) {
            ownership.put("purpose", "AUDIT");
            Files.writeString(registry, ownership.toString(2));
        }
        Files.writeString(
                output.resolve("create-intent.json"),
                new org.json.JSONObject(payload).toString(2),
                StandardOpenOption.CREATE_NEW);
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(60));
        RunEnvironmentGate.beforeCreate("create");
        @SuppressWarnings("unchecked")
        var response =
                (Map<String, Object>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const respond=arguments[arguments.length-1],started=performance.now();
                                const done=value=>respond({...value,_performanceRequests:[{action:'create',milliseconds:performance.now()-started,failed:!!value.error}]});
                                erpVue.root().$store.dispatch('app/create',{url:'Branches',data:arguments[0]}).then(result=>{
                                  const value=result?.data||result;
                                  done({id:value?.id||(typeof value==='string'||typeof value==='number'?value:null)});
                                },error=>done({error:JSON.stringify(error?.response?.data||error?.data||{status:error?.status,message:error?.message,errors:error?.errors})}));
                                """,
                                payload);
        RunPerformance.branchRequests(response.get("_performanceRequests"));
        Files.writeString(
                output.resolve("create-response.json"),
                new org.json.JSONObject(response).toString(2),
                StandardOpenOption.CREATE_NEW);
        RunEnvironmentGate.observe("create", "Branches", response.get("error"));
        if (CapacityFailure.matches(Objects.toString(response.get("error"), "")))
            throw new IllegalStateException(
                    "ENVIRONMENT_BLOCKED: LICENSE_CAPACITY; "
                            + CapacityFailure.explanation()
                            + "; preserve registry "
                            + registry);
        if (response.get("id") == null || response.get("error") != null)
            throw new IllegalStateException(
                    "Branch creation was not confirmed; preserve pending registry " + registry);
        String id = response.get("id").toString();
        ownership.put("branchId", id).put("status", "CREATED_AWAITING_READBACK");
        Files.writeString(registry, ownership.toString(2));
        var expectedFields = new HashMap<String, Object>(request.fields());
        expectedFields.put("origin", origin);
        expectedFields.put("branchId", id);
        confirmedCreation.accept(
                new BranchProfile(profileName, BranchSnapshot.from(expectedFields)));
        var stored = read(driver, id);
        request.verify(stored, origin);
        verifyCostSettings(stored,costSettings);
        if (!name.equals(stored.get("arabicName")))
            throw new IllegalStateException("New branch ownership mismatch");
        Files.writeString(
                output.resolve("created-readback.json"),
                new org.json.JSONObject(stored).toString(2),
                StandardOpenOption.CREATE_NEW);
        var profile = publish(profiles, profileName, snapshot(stored, origin));
        ownership.put("status", "VERIFIED");
        Files.writeString(registry, ownership.toString(2));
        return profile;
    }

    private static BranchProfile publish(Path profiles, String name, BranchSnapshot snapshot)
            throws Exception {
        var profile = new BranchProfile(name, snapshot);
        Path file = profiles.resolve(name + ".properties");
        if (Files.exists(file)) {
            BranchProfiles.load(name, profiles).orElseThrow().verify(snapshot);
            return profile;
        }
        String value =
                snapshot.fields().entrySet().stream()
                                .map(e -> e.getKey() + "=" + e.getValue())
                                .collect(java.util.stream.Collectors.joining("\n"))
                        + "\n";
        Files.writeString(file, value, StandardOpenOption.CREATE_NEW);
        return profile;
    }

    private static BranchSnapshot snapshot(Map<String, Object> stored, String origin) {
        var fields = new HashMap<>(stored);
        fields.put("origin", origin);
        fields.put("branchId", stored.get("id"));
        return BranchSnapshot.from(fields);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(WebDriver driver, String id) {
        var result =
                (Map<String, Object>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const respond=arguments[arguments.length-1],started=performance.now(),done=value=>respond({...value,_performanceRequests:[{action:'get',milliseconds:performance.now()-started,failed:!!value.error}]});
                                erpVue.root().$store.dispatch('app/get',{url:'Branches',id:arguments[0]})
                                  .then(value=>done({value:value?.data||value}),error=>done({error:String(error)}));
                                """,
                                id);
        RunPerformance.branchRequests(result.get("_performanceRequests"));
        if (!(result.get("value") instanceof Map<?, ?>))
            throw new IllegalStateException("Cannot read selected branch " + id);
        return (Map<String, Object>) result.get("value");
    }
}

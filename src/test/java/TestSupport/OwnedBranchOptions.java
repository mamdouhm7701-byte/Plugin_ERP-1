/* شرح الملف: يفعّل إعدادات محددة داخل فرع التجربة المملوك فقط، ويحفظ الإعداد السابق قبل التغيير ويعيده بعد الانتهاء. لو تغيّر الفرع أو عدّل شخص آخر الإعداد، يوقف العمل ويحفظ سجل الاسترجاع. */
package TestSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.*;
import org.openqa.selenium.WebDriver;

public final class OwnedBranchOptions implements AutoCloseable {
    private static final Set<String> ALLOWED =
            Set.of(
                    "enableCostCenters",
                    "enableLoyaltyPointsSystem",
                    "allowBypassCreditLimit",
                    "isItemTransactionLineDuplicate",
                    "enableStorageTransferAcceptance",
                    "enableBlockSystem");
    private static final Set<String> POLICIES =
            Set.of("minSalesPricePolicy", "negativeItemBalancePolicy");
    private static final String FROM = "closedPeriodFromDate", TO = "closedPeriodToDate";
    private static final Set<String> PERIOD = Set.of("enableClosedPeriod", FROM, TO);
    private final WebDriver driver;
    private final BranchProfile profile;
    private final String owner;
    private final Path journal;
    private final Map<String, Object> original, desired;
    private boolean closed;

    public OwnedBranchOptions(WebDriver driver, Map<String, ?> options) throws Exception {
        this.driver = driver;
        profile = BranchProfiles.selected().orElseThrow();
        desired = validated(options);
        owner = "QA-BUS-" + profile.name().replaceFirst("^business-", "");
        verifyRegistry();
        original = values(read());
        journal = Path.of("target/posting-recovery/branch-options-" + UUID.randomUUID() + ".json");
        FixtureJournals.write(
                journal,
                List.of(
                        Map.of(
                                "kind",
                                "OWNED_BRANCH_OPTIONS",
                                "profile",
                                profile.name(),
                                "origin",
                                profile.expected().origin(),
                                "branchId",
                                profile.expected().branchId(),
                                "owner",
                                owner,
                                "original",
                                journalValues(original),
                                "desired",
                                desired)));
        try {
            update(desired, original);
            verifyValues(desired);
            reload();
        } catch (Exception | AssertionError failure) {
            try {
                close();
            } catch (Exception | AssertionError cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private OwnedBranchOptions(WebDriver driver, Path recovery) throws Exception {
        this.driver = driver;
        profile = BranchProfiles.selected().orElseThrow();
        owner = "QA-BUS-" + profile.name().replaceFirst("^business-", "");
        Path folder = Path.of("target/posting-recovery").toRealPath();
        journal = recovery.toRealPath();
        if (!journal.getParent().equals(folder)
                || !journal.getFileName().toString().matches("branch-options-[a-f0-9-]+\\.json"))
            throw new IllegalArgumentException("Expected an exact owned branch-options journal");
        var rows = new JSONArray(FixtureJournals.read(journal));
        if (rows.length() != 1)
            throw new IllegalStateException("Expected one branch options record");
        var row = rows.getJSONObject(0);
        if (!"OWNED_BRANCH_OPTIONS".equals(row.optString("kind"))
                || !profile.name().equals(row.optString("profile"))
                || !profile.expected().branchId().equals(row.optString("branchId"))
                || !profile.expected().origin().equals(row.optString("origin"))
                || !owner.equals(row.optString("owner")))
            throw new IllegalStateException("Branch options recovery identity mismatch");
        original = optionMap(row.getJSONObject("original"));
        desired = validated(row.getJSONObject("desired").toMap());
        restoration(original, original, desired);
        verifyRegistry();
    }

    private static Map<String, Object> optionMap(JSONObject object) {
        return storedOptions(object.toMap());
    }

    public static void recover(WebDriver driver, Path journal) throws Exception {
        new OwnedBranchOptions(driver, journal).close();
    }

    private void verifyRegistry() throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}"))
            throw new IllegalStateException("Branch options require a fresh run-owned branch");
        var state =
                new JSONObject(
                        Files.readString(
                                Path.of(
                                        "config/business-branch-state",
                                        profile.name().substring(9) + ".json")));
        if (!profile.name().equals(state.optString("profile"))
                || !owner.equals(state.optString("owner"))
                || !profile.expected().branchId().equals(state.optString("branchId"))
                || !profile.expected().origin().equals(state.optString("origin"))
                || !"VERIFIED".equals(state.optString("status")))
            throw new IllegalStateException("Owned branch options registry mismatch");
    }

    static Map<String, Object> validated(Map<String, ?> options) {
        if (options.keySet().equals(PERIOD)) {
            var dates = periodValues(options);
            if (!Boolean.TRUE.equals(dates.get("enableClosedPeriod"))
                    || dates.get(FROM) == null
                    || dates.get(TO) == null
                    || dates.get(FROM).toString().compareTo(dates.get(TO).toString()) > 0)
                throw new IllegalArgumentException("Expected an enabled, ordered closed period");
            return dates;
        }
        if (options.isEmpty()
                || options.entrySet().stream()
                        .anyMatch(
                                entry ->
                                        !(ALLOWED.contains(entry.getKey())
                                                        && entry.getValue() instanceof Boolean)
                                                && !(POLICIES.contains(entry.getKey())
                                                        && entry.getValue() instanceof String value
                                                        && Set.of("None", "Warning", "Error")
                                                                .contains(value))))
            throw new IllegalArgumentException(
                    "Only explicit supported branch flags and sales policies are allowed");
        return Map.copyOf(options);
    }

    /** Preserve the observed numeric default exactly; never interpret it as a requested policy. */
    static Map<String, Object> storedOptions(Map<String, ?> options) {
        if (options.keySet().equals(PERIOD)) return periodValues(options);
        var result = new LinkedHashMap<String, Object>();
        var named = new LinkedHashMap<String, Object>();
        options.forEach(
                (key, value) -> {
                    if (POLICIES.contains(key)
                            && value instanceof Number number
                            && new java.math.BigDecimal(number.toString()).signum() == 0)
                        result.put(key, 0);
                    else {
                        result.put(key, value);
                        named.put(key, value);
                    }
                });
        if (result.isEmpty()) throw new IllegalArgumentException("Missing stored branch options");
        if (!named.isEmpty()) {
            if (!Collections.disjoint(PERIOD, named.keySet()))
                throw new IllegalArgumentException("Closed period must be isolated");
            validated(named);
        }
        return Map.copyOf(result);
    }

    private static Map<String, Object> journalValues(Map<String, Object> values) {
        var result = new LinkedHashMap<>(values);
        result.replaceAll((k, v) -> v == null ? JSONObject.NULL : v);
        return result;
    }

    private static Map<String, Object> periodValues(Map<String, ?> options) {
        if (!(options.get("enableClosedPeriod") instanceof Boolean))
            throw new IllegalArgumentException("Expected a closed period flag");
        var copy = new LinkedHashMap<String, Object>(options);
        for (var key : List.of(FROM, TO)) {
            if (copy.get(key) == null) continue;
            var value = copy.get(key).toString();
            if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}(T00:00:00(\\.0+)?)?"))
                throw new IllegalArgumentException("Expected a local day");
            copy.put(key, java.time.LocalDate.parse(value.substring(0, 10)).toString());
        }
        return Collections.unmodifiableMap(copy);
    }

    private Map<String, Object> values(Map<String, Object> branch) {
        var result = new LinkedHashMap<String, Object>();
        for (String key : desired.keySet()) {
            result.put(key, branch.get(key));
        }
        return storedOptions(result);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> read() throws Exception {
        verifyRegistry();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
        var result =
                (Map<String, Object>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const [id,owner,origin,done]=arguments,s=erpVue.root().$store;
                                if(location.origin!==origin||s.getters['app/currentBranch']?.id!==id)
                                  return done({error:'Branch session changed'});
                                s.dispatch('app/get',{url:'Branches',id}).then(raw=>{
                                  const b=raw?.data||raw;
                                  if(b?.id!==id||b.arabicName!==owner||b.englishName!==owner||b.isMaster===true)
                                    return done({error:'Branch ownership changed'});
                                  done({branch:b});
                                },e=>done({error:String(e)}));
                                """,
                                profile.expected().branchId(),
                                owner,
                                profile.expected().origin());
        if (!(result.get("branch") instanceof Map<?, ?>))
            throw new IllegalStateException(
                    "Owned branch options read refused: " + result.get("error"));
        return (Map<String, Object>) result.get("branch");
    }

    @SuppressWarnings("unchecked")
    private void update(Map<String, Object> next, Map<String, Object> expected) throws Exception {
        read();
        var result =
                (Map<String, Object>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const [id,owner,origin,next,expected,done]=arguments,s=erpVue.root().$store;
                                if(location.origin!==origin||s.getters['app/currentBranch']?.id!==id)
                                  return done({error:'Branch session changed'});
                                s.dispatch('app/get',{url:'Branches',id}).then(async raw=>{
                                  const b=raw?.data||raw;
                                  if(b?.id!==id||b.arabicName!==owner||b.englishName!==owner||b.isMaster===true)
                                    return done({error:'Branch ownership changed'});
                                  const actual=k=>['closedPeriodFromDate','closedPeriodToDate'].includes(k)
                                    ? (b[k]==null?null:String(b[k]).replace(/T00:00:00(?:\\.0+)?$/,''))
                                    : b[k];
                                  if(Object.keys(expected).some(k=>actual(k)!==expected[k]))
                                    return done({error:'Concurrent branch option change'});
                                  try {await s.dispatch('app/update',{url:'Branches',data:{...b,...next}});done({ok:true});}
                                  catch(e){
                                    const data=e?.response?.data||e?.data||e,errors=data?.errors||{};
                                    const fields=Object.keys(errors).filter(k=>/^[a-zA-Z.]+$/.test(k));
                                    const codes=Array.isArray(errors)?errors.map(x=>x?.code).filter(c=>/^[a-zA-Z0-9_.-]+$/.test(c||'')):[];
                                    done({error:'Branch update rejected: '+(e?.response?.status||e?.status||data?.status||'unknown')
                                      +' fields='+fields.join(',')+' codes='+codes.join(',')});
                                  }
                                },e=>done({error:String(e)}));
                                """,
                                profile.expected().branchId(),
                                owner,
                                profile.expected().origin(),
                                next,
                                expected);
        if (!Boolean.TRUE.equals(result.get("ok")))
            throw new IllegalStateException(
                    "Owned branch option update refused: " + result.get("error"));
    }

    private void verifyValues(Map<String, Object> expected) throws Exception {
        if (!values(read()).equals(expected))
            throw new AssertionError("Persisted owned branch options differ from expectation");
    }

    private void reload() {
        driver.navigate().refresh();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    static Map<String, Object> restoration(
            Map<String, ?> current, Map<String, ?> original, Map<String, ?> desired) {
        validated(desired);
        var saved = storedOptions(original);
        var observed = storedOptions(current);
        if (!original.keySet().equals(desired.keySet())
                || !current.keySet().equals(desired.keySet()))
            throw new IllegalStateException("Branch option restoration keys differ");
        for (String key : desired.keySet())
            if (!Objects.equals(observed.get(key), desired.get(key))
                    && !Objects.equals(observed.get(key), saved.get(key)))
                throw new IllegalStateException("Refusing changed branch option: " + key);
        return saved;
    }

    @Override
    public void close() throws Exception {
        if (closed) return;
        var current = values(read());
        var prior = restoration(current, original, desired);
        if (!current.equals(prior)) update(prior, current);
        verifyValues(original);
        reload();
        FixtureJournals.write(journal, List.of());
        closed = true;
    }
}

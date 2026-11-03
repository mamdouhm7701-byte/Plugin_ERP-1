/* شرح الملف: يفعّل مراكز التكلفة أو نقاط الولاء داخل فرع التجربة المملوك فقط، ويحفظ الإعداد السابق قبل التغيير ويعيده بعد الانتهاء. لو تغيّر الفرع أو عدّل شخص آخر الإعداد، يوقف العمل ويحفظ سجل الاسترجاع. */
package TestSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Util.VueComponentAccess;

import org.json.*;
import org.openqa.selenium.WebDriver;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;

public final class OwnedBranchOptions implements AutoCloseable {
    private static final Set<String> ALLOWED =
            Set.of("enableCostCenters", "enableLoyaltyPointsSystem");
    private final WebDriver driver;
    private final BranchProfile profile;
    private final String owner;
    private final Path journal;
    private final Map<String, Boolean> original, desired;
    private boolean closed;

    public OwnedBranchOptions(WebDriver driver, Map<String, Boolean> options) throws Exception {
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
                                original,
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
        original = booleanMap(row.getJSONObject("original"));
        desired = booleanMap(row.getJSONObject("desired"));
        restoration(original, original, desired);
        verifyRegistry();
    }

    private static Map<String, Boolean> booleanMap(JSONObject object) {
        var result = new LinkedHashMap<String, Boolean>();
        for (String key : object.keySet()) {
            if (!(object.get(key) instanceof Boolean value))
                throw new IllegalArgumentException("Recovery option is not boolean: " + key);
            result.put(key, value);
        }
        return validated(result);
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

    static Map<String, Boolean> validated(Map<String, Boolean> options) {
        if (options.isEmpty()
                || !ALLOWED.containsAll(options.keySet())
                || options.values().stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException(
                    "Only explicit supported branch option flags are allowed");
        return Map.copyOf(options);
    }

    private Map<String, Boolean> values(Map<String, Object> branch) {
        var result = new LinkedHashMap<String, Boolean>();
        for (String key : desired.keySet()) {
            if (!(branch.get(key) instanceof Boolean value))
                throw new IllegalStateException("Branch option is not a boolean: " + key);
            result.put(key, value);
        }
        return result;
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
    private void update(Map<String, Boolean> next, Map<String, Boolean> expected) throws Exception {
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
                                  if(Object.keys(expected).some(k=>b[k]!==expected[k]))
                                    return done({error:'Concurrent branch option change'});
                                  try {await s.dispatch('app/update',{url:'Branches',data:{...b,...next}});done({ok:true});}
                                  catch(e){done({error:String(e)});}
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

    private void verifyValues(Map<String, Boolean> expected) throws Exception {
        if (!values(read()).equals(expected))
            throw new AssertionError("Persisted owned branch options differ from expectation");
    }

    private void reload() {
        driver.navigate().refresh();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    static Map<String, Boolean> restoration(
            Map<String, Boolean> current,
            Map<String, Boolean> original,
            Map<String, Boolean> desired) {
        validated(desired);
        validated(original);
        validated(current);
        if (!original.keySet().equals(desired.keySet())
                || !current.keySet().equals(desired.keySet()))
            throw new IllegalStateException("Branch option restoration keys differ");
        for (String key : desired.keySet())
            if (!Objects.equals(current.get(key), desired.get(key))
                    && !Objects.equals(current.get(key), original.get(key)))
                throw new IllegalStateException("Refusing changed branch option: " + key);
        return Map.copyOf(original);
    }

    @Override
    public void close() throws Exception {
        if (closed) return;
        var current = values(read());
        update(restoration(current, original, desired), current);
        verifyValues(original);
        reload();
        FixtureJournals.write(journal, List.of());
        closed = true;
    }
}

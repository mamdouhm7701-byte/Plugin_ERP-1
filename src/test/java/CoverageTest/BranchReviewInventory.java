package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchSnapshot;
import Plugin_ERP.Util.VueComponentAccess;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** Read only the authorized list and its matching details. Never attach names or contact fields. */
final class BranchReviewInventory {
    private BranchReviewInventory() {}

    static Map<String, Object> readOptions(
            WebDriver driver, BranchSnapshot expected, Set<String> fields) {
        Object result =
                VueComponentAccess.executeAsync(
                        driver,
                        """
            const [origin,id,keys,done]=arguments,s=erpVue.root().$store;
            if(location.origin!==origin||s.getters['app/currentBranch']?.id!==id)return done(null);
            s.dispatch('app/get',{url:'Branches',id}).then(raw=>{
              const b=raw?.data||raw;
              if(b?.id!==id)return done(null);
              done(Object.fromEntries(keys.filter(k=>Object.hasOwn(b,k)).map(k=>[k,b[k]])));
            },()=>done(null));
            """,
                        expected.origin(),
                        expected.branchId(),
                        List.copyOf(fields));
        if (!(result instanceof Map<?, ?> values))
            throw new AssertionError("Cannot verify the active branch");
        var saved = new TreeMap<String, Object>();
        values.forEach((key, value) -> saved.put(key.toString(), value));
        return saved;
    }

    static void compare(
            Map<String, Object> saved, Map<String, Object> form, Map<String, String> fields) {
        var errors = new ArrayList<String>();
        fields.forEach(
                (key, id) -> {
                    if (saved.get(key) == null
                            || !form.containsKey(key)
                            || !Objects.equals(saved.get(key), form.get(key)))
                        errors.add(id + " " + key);
                });
        Assert.assertTrue(errors.isEmpty(), "Branch option differences " + errors);
    }

    static JSONObject capture(WebDriver driver, BranchSnapshot expected) {
        var rows = new ArrayList<Map<String, Object>>();
        var seen = new HashSet<String>();
        int total = -1;
        for (int page = 1; page <= 200; page++) {
            Object response =
                    VueComponentAccess.executeAsync(
                            driver,
                            """
                const [origin,branch,page,done]=arguments,s=erpVue.root().$store;
                if(location.origin!==origin||s.getters['app/currentBranch']?.id!==branch)return done(null);
                s.dispatch('app/get',{url:'Branches?pageNumber='+page+'&pageSize=500'}).then(dto=>{
                 if(!Array.isArray(dto?.pageData)||!Number.isInteger(dto.totalRecords))return done(null);
                 done({total:dto.totalRecords,ids:dto.pageData.map(b=>b.id)});
                },()=>done(null));
                """,
                            expected.origin(),
                            expected.branchId(),
                            page);
            if (!(response instanceof Map<?, ?> slice)
                    || !(slice.get("ids") instanceof List<?> ids))
                throw new AssertionError("Invalid branch page " + page);
            int count = ((Number) slice.get("total")).intValue();
            if (total < 0) total = count;
            Assert.assertEquals(count, total, "Branch count changed during review");
            Assert.assertFalse(ids.isEmpty(), "No paging progress");
            for (Object value : ids) {
                if (!(value instanceof String id) || id.isBlank() || !seen.add(id))
                    throw new AssertionError("Missing or duplicate branch ID");
                var row = new LinkedHashMap<String, Object>();
                row.put("index", rows.size() + 1);
                row.put("current", id.equals(expected.branchId()));
                Object details =
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                    const [origin,branch,id,done]=arguments,s=erpVue.root().$store;
                    if(location.origin!==origin||s.getters['app/currentBranch']?.id!==branch)return done(null);
                    s.dispatch('app/get',{url:'Branches',id}).then(raw=>{
                      const b=raw?.data||raw;
                      if(b?.id!==id)return done(null);
                      const {activityType,discountLevel,taxPolicy,stocktakingMethod,costPricePolicy}=b;
                      done({activityType,discountLevel,taxPolicy,stocktakingMethod,costPricePolicy});
                    },()=>done(null));
                    """,
                                expected.origin(),
                                expected.branchId(),
                                id);
                if (details instanceof Map<?, ?> fields)
                    fields.forEach((k, v) -> row.put(k.toString(), v));
                rows.add(row);
            }
            if (rows.size() >= total) break;
        }
        return new JSONObject().put("total", total).put("rows", rows);
    }

    static void verify(JSONObject inventory, BranchSnapshot expected) {
        var rows = inventory.getJSONArray("rows");
        Assert.assertEquals(rows.length(), inventory.getInt("total"), "Incomplete branch list");
        int matches = 0;
        var gaps = new ArrayList<String>();
        for (Object raw : rows) {
            var row = (JSONObject) raw;
            if (row.getBoolean("current")) {
                matches++;
                for (String key :
                        List.of("activityType", "discountLevel", "taxPolicy", "stocktakingMethod"))
                    Assert.assertEquals(row.optString(key), expected.fields().get(key), key);
            }
            for (String key :
                    List.of(
                            "activityType",
                            "discountLevel",
                            "taxPolicy",
                            "stocktakingMethod",
                            "costPricePolicy"))
                if (row.optString(key).isBlank()) gaps.add(row.getInt("index") + " " + key);
        }
        Assert.assertEquals(matches, 1, "Active branch missing from list");
        Assert.assertTrue(gaps.isEmpty(), "Missing branch details " + gaps);
    }
}

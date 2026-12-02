package StoreTest;

import java.util.*;
import java.util.function.Function;

/** A missing adjustment is meaningful only after a complete, stable paginated read. */
final class CostV2AuditPages {
    private CostV2AuditPages() {}
    static List<Map<?,?>> complete(String endpoint,Function<String,Object> query){
        var rows=new ArrayList<Map<?,?>>();var seen=new HashSet<Object>();Long total=null;
        for(int page=1;page<=200;page++){
            Object response=query.apply(endpoint+"&pageNumber="+page+"&pageSize=500");
            if(!(response instanceof Map<?,?> dto)||!(dto.get("pageData") instanceof List<?> values)
                    ||!(dto.get("totalRecords") instanceof Number n)||n.longValue()<0||n.doubleValue()!=n.longValue())
                throw new AssertionError("Adjustment pagination must expose rows and integral totalRecords");
            if(total!=null&&total!=n.longValue())throw new AssertionError("Adjustment total changed during pagination");
            total=n.longValue();int before=seen.size();
            for(Object value:values){
                if(!(value instanceof Map<?,?> row)||row.get("id")==null||!seen.add(row.get("id")))
                    throw new AssertionError("Adjustment identity missing or duplicated during pagination");
                rows.add(row);
            }
            if(seen.size()>total)throw new AssertionError("Adjustment rows exceeded declared total");
            if(seen.size()==total)return List.copyOf(rows);
            if(seen.size()==before)throw new AssertionError("Adjustment pagination did not advance to declared total");
        }
        throw new AssertionError("Adjustment pagination limit reached before complete read");
    }
}

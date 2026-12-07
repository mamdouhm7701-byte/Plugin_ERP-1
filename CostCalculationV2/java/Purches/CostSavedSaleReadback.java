package Purches;

import java.time.Duration;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.FluentWait;

/** Re-read the same owned document within a bound; never re-save, substitute a cost, or hide a persistent difference. */
final class CostSavedSaleReadback {
    private CostSavedSaleReadback() {}
    static Map<String,Object> await(Supplier<Map<String,Object>> read,String quantity,String unitCost,
            Duration limit,Map<String,Object> observation) {
        var first=read.get();observation.put("first",first);
        var last=new java.util.concurrent.atomic.AtomicReference<>(first);
        try{
            new FluentWait<>(read).withTimeout(limit).pollingEvery(Duration.ofMillis(250)).until(source->{
                var current=source.get();last.set(current);return matches(current,quantity,unitCost);
            });
        }catch(TimeoutException mismatch){observation.put("settledToExpected",false);}
        observation.put("last",last.get());observation.put("settledToExpected",matches(last.get(),quantity,unitCost));
        return last.get();
    }
    static boolean matches(Map<String,Object> document,String quantity,String cost){
        if(document==null||!(document.get("lines") instanceof List<?> lines)||lines.size()!=1)return false;
        var line=(Map<?,?>)lines.getFirst();
        if(line.get("quantity")==null||line.get("costPrice")==null)return false;
        return new BigDecimal(line.get("quantity").toString()).compareTo(new BigDecimal(quantity))==0
                &&new BigDecimal(line.get("costPrice").toString()).compareTo(new BigDecimal(cost))==0;
    }
}

package Purches;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Exact stock checks, using the original purchase scenario's bounded post-save settlement wait. */
final class CostStockCheckpoint {
    record Readback(Map<String,Object> item,Map<String,Object> stock){}
    private CostStockCheckpoint(){}
    @SuppressWarnings("unchecked") static Readback readOnce(Supplier<Map<String,Object>> read,Object store,
                                                            String quantity,String cost){
        var snapshot=readOwned(read,store);
        equal(snapshot.stock().get("currentBalance"),quantity,"quantity");
        if(cost!=null)equal(snapshot.stock().get("costPrice"),cost,"unit cost");
        return snapshot;
    }
    static Readback await(WebDriver driver,Supplier<Map<String,Object>> read,Object store,String quantity,String cost){
        return await(driver,read,store,quantity,cost,Duration.ofSeconds(30));
    }
    static Readback await(WebDriver driver,Supplier<Map<String,Object>> read,Object store,String quantity,String cost,Duration timeout){
        var last=new java.util.concurrent.atomic.AtomicReference<Readback>();
        try{
            return new WebDriverWait(driver,timeout).until(d->{
                var value=readOwned(read,store);last.set(value);
                return matches(value.stock().get("currentBalance"),quantity)
                        &&(cost==null||matches(value.stock().get("costPrice"),cost))?value:null;
            });
        }catch(TimeoutException unsettled){
            var value=last.get();
            if(value!=null){
                equal(value.stock().get("currentBalance"),quantity,"quantity");
                if(cost!=null)equal(value.stock().get("costPrice"),cost,"unit cost");
            }
            throw unsettled;
        }
    }
    @SuppressWarnings("unchecked") private static Readback readOwned(Supplier<Map<String,Object>> read,Object store){
        var item=Objects.requireNonNull(read.get(),"Owned item disappeared");
        if(!(item.get("stores") instanceof List<?> stores))throw new AssertionError("Missing owned stock rows");
        var rows=stores.stream().filter(r->r instanceof Map<?,?> m&&Objects.equals(m.get("storeId"),store)).toList();
        if(rows.size()!=1)throw new AssertionError("Exactly one stock row for the owned warehouse required");
        var row=(Map<String,Object>)rows.getFirst();
        return new Readback(item,row);
    }
    private static boolean matches(Object actual,String expected){
        return actual!=null&&new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected))==0;
    }
    private static void equal(Object actual,String expected,String label){
        if(actual==null||new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected))!=0)
            throw new AssertionError("Stock "+label+" mismatch: expected "+expected+", actual "+actual);
    }
}

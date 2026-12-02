package Purches;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2SourceDocumentTest {
    private static Map<String,Object> source(){return new LinkedHashMap<>(Map.of("id","owned-sale","net",500,"isComplete",false,
            "lines",List.of(Map.of("id","line","itemId","owned-item","unitId","piece","quantity",5,"price",100,"costPrice",10))));}
    @Test public void returnMetadataDoesNotMasqueradeAsAChangedFinancialSource(){
        var before=source();var after=source();after.put("isComplete",true);after.put("returnTransactionCode","owned-return");after.put("net",500.0);
        Assert.assertTrue(CostV2SourceDocument.differences(before,after).isEmpty());
    }
    @Test public void identityQuantityAndCostChangesRemainVisible(){
        for(String key:List.of("id","itemId","unitId","quantity","price","costPrice")){
            var before=source();var after=source();var line=new LinkedHashMap<>((Map<String,Object>)((List<?>)after.get("lines")).getFirst());
            line.put(key,key.endsWith("Id")||key.equals("id")?"changed":99);after.put("lines",List.of(line));
            Assert.assertEquals(CostV2SourceDocument.differences(before,after),List.of("lines[0]."+key));
        }
        var after=source();after.put("net",400);Assert.assertEquals(CostV2SourceDocument.differences(source(),after),List.of("net"));
    }
}

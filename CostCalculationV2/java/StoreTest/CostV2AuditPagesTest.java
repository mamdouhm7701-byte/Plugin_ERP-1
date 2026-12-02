package StoreTest;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2AuditPagesTest {
    @Test public void readsEveryPageBeforeAcceptingAdjustmentAbsence(){
        var requests=new ArrayList<String>();
        var rows=CostV2AuditPages.complete("Adjustments?storeId=owned",url->{requests.add(url);
            return Map.of("totalRecords",2,"pageData",List.of(Map.of("id",url.contains("pageNumber=1&")?"first":"second")));});
        Assert.assertEquals(rows.size(),2);Assert.assertEquals(requests.size(),2);
        Assert.assertTrue(requests.stream().allMatch(s->s.startsWith("Adjustments?storeId=owned&")));
    }
    @Test public void incompleteOrChangingPaginationCannotQualifyZeroDuplicates(){
        Assert.expectThrows(AssertionError.class,()->CostV2AuditPages.complete("A?storeId=x",u->Map.of("pageData",List.of(),"totalRecords",1)));
        var page=new AtomicInteger();Assert.expectThrows(AssertionError.class,()->CostV2AuditPages.complete("A?storeId=x",u->
                page.incrementAndGet()==1?Map.of("pageData",List.of(Map.of("id","first")),"totalRecords",2):Map.of("pageData",List.of(Map.of("id","second")),"totalRecords",3)));
    }
    @Test public void duplicateIdentityAndMissingCountFailClosed(){
        Assert.expectThrows(AssertionError.class,()->CostV2AuditPages.complete("A?storeId=x",u->Map.of("pageData",List.of(Map.of("id","same"),Map.of("id","same")),"totalRecords",2)));
        Assert.expectThrows(AssertionError.class,()->CostV2AuditPages.complete("A?storeId=x",u->Map.of("pageData",List.of())));
        Assert.expectThrows(AssertionError.class,()->CostV2AuditPages.complete("A?storeId=x",u->Map.of("pageData",List.of(),"totalRecords",0.5)));
    }
    @Test public void explicitlyCompleteEmptyResultIsAccepted(){
        Assert.assertTrue(CostV2AuditPages.complete("A?storeId=x",u->Map.of("pageData",List.of(),"totalRecords",0)).isEmpty());
    }
}

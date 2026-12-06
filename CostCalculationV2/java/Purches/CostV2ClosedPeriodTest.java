package Purches;

import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.Path;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import org.testng.Assert;
import org.testng.annotations.*;

/** A branch-local date guard fixture. Never closes/reopens a shared fiscal period or edits permissions. */
public final class CostV2ClosedPeriodTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"owned-closed-period-purchase","owned-closed-period-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","owned-closed-period"})
    @SuppressWarnings("unchecked")
    public void ownedClosedDayRejectsPurchaseOrRequiresVerifiedCurrentPermissionException(String policy)throws Exception{
        CostV2OwnedCase.runOwnedClosedPeriod(this,policy,"owned-closed-period-purchase",c->{
            String id="CV2-216";c.result.put("caseIds",List.of(id));var item=c.item("closed-period-purchase",0,0);var control=c.item("closed-period-control",17,7);
            String marker="QA-PU-closed-period-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"10","20");
            var context=(Map<String,Object>)VueComponentAccess.execute(c.driver,"""
                const root=erpVue.root(),branch=root.$store.getters['app/currentBranch'];
                const vm=root.$router.currentRoute.matched.at(-1).instances.default;
                return {branchId:branch.id,enabled:branch.enableClosedPeriod,from:branch.closedPeriodFromDate,to:branch.closedPeriodToDate,
                  documentDate:vm.selectedItem.transactionDate,permissionException:root.$can('skipClosedPeriod'),
                  nativeAllowed:vm.isAllowedPeriod(vm.selectedItem.transactionDate)};
                """);
            c.result.put("ownedClosedPeriodContext",context);c.persist();
            Assert.assertEquals(context.get("branchId"),c.result.get("ownedBranchId"));Assert.assertEquals(context.get("enabled"),true);
            String day=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo")).toString();
            Assert.assertTrue(context.get("from").toString().startsWith(day));Assert.assertTrue(context.get("to").toString().startsWith(day));
            Assert.assertTrue(context.get("documentDate").toString().startsWith(day),"Test document must actually fall in the owned closed day");
            Assert.assertTrue(context.get("permissionException") instanceof Boolean,"Permission result must be explicit, not inferred from save outcome");
            boolean permitted=Boolean.TRUE.equals(context.get("permissionException"));
            Assert.assertEquals(context.get("nativeAllowed"),permitted,"Native closed-period function must reflect the observed permission");
            String requiredFeedback=VueComponentAccess.execute(c.driver,"return erpVue.root().$t('dateInClosedPeriod');").toString();
            try{
                if(!page.puSaveDisabled())page.puSave(false);
                new WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->!page.puSaves().isEmpty()
                        ||d.findElements(By.cssSelector(".swal2-title,.swal2-html-container,.b-toast-danger,.invalid-feedback"))
                        .stream().filter(WebElement::isDisplayed).anyMatch(e->e.getText().contains(requiredFeedback)));
                page.puSettled();
            }finally{
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
                c.result.put("closedPeriodSaves",page.puSaves());c.result.put("closedPeriodErrors",page.puSaveErrors());c.persist();
            }
            Assert.assertEquals(page.puSaves().size(),permitted?1:0,"Closed-day save requires the verified permission exception");
            if(permitted){
                var saved=page.puSaves().getFirst();var invoice=new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
                var stored=c.data.read(invoice);c.result.put("permissionExceptionPurchaseReadback",stored);
                Assert.assertTrue(stored.get("transactionDate").toString().startsWith(day));
                c.result.put("coverageLimit","Current principal has the documented exception; denial for a separate restricted principal is not executed by this invocation");
            }else{
                Assert.assertTrue(page.puAttempts().isEmpty(),"Native date guard must reject before create dispatch");
                c.result.put("coverageLimit","Current principal has no exception; a separately privileged bypass invocation is not claimed");
            }
            c.snapshot(control,1,"closed-period-control-unchanged","17","7",id);
            c.snapshot(item,1,"owned-closed-period-final",permitted?"10":"0",permitted?"20":"0",id);
        });
    }
}

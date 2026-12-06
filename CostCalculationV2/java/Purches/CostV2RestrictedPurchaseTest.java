package Purches;

import Plugin_ERP.Drivers.Chrome;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.*;
import TestSupport.*;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** CV2-217: owned principal, isolated browser, actual update denial, privileged source readback.
 * Principal creation/login contract reused from PermissionsCoverageTest; no existing user is changed. */
public final class CostV2RestrictedPurchaseTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"restricted-historical-purchase","restricted-purchase-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","restricted-historical-purchase"})
    @SuppressWarnings("unchecked")
    public void ownedRestrictedPrincipalCannotEditHistoricalPurchaseOrChangeItsStock(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"restricted-historical-purchase",c->{
            String id="CV2-217";c.result.put("caseIds",List.of(id));var item=c.item("restricted-source",0,0);
            var control=c.item("restricted-control",17,7);
            var source=new CostV2PurchaseGaps(c).create(item,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(1));
            var before=c.data.read(source);c.snapshot(item,1,"restricted-before","10","10",id);
            Assert.assertEquals(CostV2OwnedCase.number(before.get("net")).intValueExact(),115,
                    "This recipe requires the existing15% rate; never send a knowingly invalid denial payload");
            // Obtain a valid changed DTO from the same native editor; never invent financial payload fields.
            var editor=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            editor.puEdit("purch-invoice",source.id(),source.name(),item.name());
            Assert.assertFalse(editor.puLineReadOnly(item.name(),"سعر الشراء"),"Privileged native price editor is unavailable");
            editor.puSetLine(item.name(),"سعر الشراء","20");editor.puWaitNet("230.00");
            var payload=editor.puDocument();Assert.assertEquals(payload.get("id"),source.id());
            Assert.assertEquals(payload.get("notes"),before.get("notes"));
            var payloadLine=(Map<?,?>)((List<?>)payload.get("lines")).getFirst();
            Assert.assertEquals(CostV2OwnedCase.number(payloadLine.get("price")).intValueExact(),20);
            Assert.assertEquals(CostV2OwnedCase.number(payloadLine.get("quantity")).intValueExact(),10);
            var session=new FixtureSession(c.driver);var principals=new BasicDataFixtures(c.driver);
            c.dependencies.add(principals);
            // The existing basic-fixture owner uses QA-BD names and strips passwordHash from journals.
            // Its independent durable journal is checked by branch cleanup just like purchase journals.
            String username="COST_V2_TEST_denied_"+UUID.randomUUID().toString().replace("-","");
            String password=UUID.randomUUID()+"Aa1!";
            var principal=principals.fixture("COST-V2-restricted-principal","users",BasicDataFixtures.fields(
                    "userName",username,"passwordHash",password,"isAdmin",false,"isActive",true,
                    "maxAllowedDiscount",0,"permissions",List.of(),
                    "branches",List.of(BasicDataFixtures.fields("branchId",session.branchId)),
                    "defaultOtherPaymentMethods",List.of(),"imageUrl","","phone","","email","",
                    "base64Image","","imageExtension",""));
            var persisted=principals.read(principal);
            Assert.assertEquals(persisted.get("id"),principal.id());
            Assert.assertEquals(persisted.get("userName"),username);Assert.assertEquals(persisted.get("isActive"),true);Assert.assertEquals(persisted.get("isAdmin"),false);
            Assert.assertTrue(persisted.get("permissions") instanceof List<?> permissions&&permissions.isEmpty(),
                    "Restricted principal must have no permissions, not an unknown permission DTO");
            c.result.put("restrictedPrincipal",Map.of("id",principal.id(),"branchId",session.branchId,"permissionsCount",0));c.persist();
            WebDriver limited=new Chrome().createDriver();
            try{
                limited.get(Plugin_ERP.Util.PropertyReader.getApplicationUrl().replaceAll("/+$","")+"/#/login");
                var login=new LoginPage(limited);
                login.Login(LoginUsernames.withinSameCompany(PropertyReader.getValidUsername(),username),password);
                login.assertAuthenticatedBranch(session.branchId,principal.id());
                limited.get(Plugin_ERP.Util.PropertyReader.getApplicationUrl().replaceAll("/+$","")+"/#/purch-invoice/edit/"+source.id());
                new WebDriverWait(limited,Duration.ofSeconds(25)).until(d->
                    d.getCurrentUrl().contains("error-404")||Boolean.TRUE.equals(VueComponentAccess.execute(d,
                        "const r=erpVue.root()?.$router?.currentRoute;return r?.path===arguments[0]&&!!r?.matched?.at(-1)?.instances?.default;","/purch-invoice/edit/"+source.id())));
                Assert.assertTrue(limited.findElements(By.cssSelector("button[data-action-type='save'],button[data-action-type='saveAndPrint']"))
                        .stream().noneMatch(e->e.isDisplayed()&&e.isEnabled()),"Restricted UI exposes an enabled save action");
                // Known PurchaseFixtureApi app/update contract. Persist intent before the one owned attempt.
                c.result.put("restrictedUpdateIntent",Map.of("endpoint","Purchases","id",source.id(),"requestedPrice",20));c.persist();
                Map<String,Object> outcome;
                try{outcome=(Map<String,Object>)VueComponentAccess.executeAsync(limited,"""
                    const [id,branch,data,done]=arguments;
                    const root=erpVue.root(),actual=root?.$store?.getters['app/currentBranch']?.id;
                    if(actual!==branch||data.id!==id)return done({guardFailed:true});
                    root.$store.dispatch('app/update',{url:'Purchases',data}).then(()=>done({status:200}),
                        e=>done({status:e?.response?.status||e?.status||0}));
                    """,source.id(),session.branchId,payload);
                }catch(RuntimeException|AssertionError uncertain){
                    c.retainUncertainWrite("Restricted-session owned update did not return a definitive outcome");throw uncertain;
                }
                c.result.put("restrictedUpdateOutcome",outcome);c.persist();
                if(!outcome.containsKey("status")||"0".equals(String.valueOf(outcome.get("status"))))
                    c.retainUncertainWrite("Restricted-session update response does not establish commit or rejection");
                // Never treat invalid input, expired login, timeout, or server500 as a permission pass.
                Assert.assertEquals(String.valueOf(outcome.get("status")),"403","A valid authenticated owned update must be denied by authorization");
            }finally{
                try{limited.quit();}finally{
                    c.result.put("sourceReadbackAfterRestrictedSession",c.data.read(source));
                    c.result.put("stockReadbackAfterRestrictedSession",c.readStock(item,1));c.persist();
                }
            }
            var after=c.data.read(source);c.result.put("sourceAfterRestrictedAttempt",after);
            Assert.assertTrue(CostV2SourceDocument.differences(before,after).isEmpty(),"Rejected update changed source financial fields");
            Assert.assertEquals(after.get("id"),source.id());
            c.snapshot(item,1,"restricted-purchase-final","10","10",id);
            c.snapshot(control,1,"restricted-control-unchanged","17","7",id);
        });
    }
}

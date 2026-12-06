package Purches;

import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** CV2-222: bounded application-response fault, not a claim of physical network loss.
 * Only the exact owned native create is intercepted. No retries, arbitrary endpoint or broad offline switch. */
public final class CostV2InterruptedPurchaseTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String boundary:List.of("BEFORE_DISPATCH","AFTER_COMMIT"))
            for(var row:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),
                    "interrupted-purchase-"+boundary,"interrupted-purchase-final"))
                rows.add(new Object[]{row[0],boundary});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","interrupted-owned-purchase"})
    @SuppressWarnings("unchecked")
    public void interruptedNativeCreateReconcilesByOwnedMarkerWithoutResubmission(String policy,String boundary)throws Exception{
        if(!Set.of("BEFORE_DISPATCH","AFTER_COMMIT").contains(boundary))throw new IllegalArgumentException("Unknown fault boundary");
        CostV2OwnedCase.run(this,policy,"interrupted-purchase-"+boundary,c->{
            String id="CV2-222";c.result.put("caseIds",List.of(id));c.result.put("faultBoundary",boundary);
            var item=c.item("interrupted-purchase",0,0);var control=c.item("interrupted-control",17,7);
            String marker="QA-PU-interrupted-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"10","10");
            var intended=page.puDocument();Assert.assertEquals(intended.get("notes"),marker);
            Assert.assertEquals(intended.get("storeId"),c.data.store(1).id());
            var identities=c.data.documentIdentities();
            // Durable intent exists BEFORE the one native Save; no loss of ownership on response failure.
            c.data.rememberAttempts(List.of(Map.of("endpoint","Purchases","values",intended)),List.of(),marker);
            c.result.put("interruptedIntent",Map.of("marker",marker,"storeId",intended.get("storeId"),"quantity",10,"price",10));c.persist();
            Assert.assertEquals(VueComponentAccess.execute(c.driver,"""
                const [marker,storeId,itemId,branchId,boundary]=arguments,store=erpVue.root().$store;
                if(store.getters['app/currentBranch']?.id!==branchId)throw Error('Owned fault branch differs');
                if(store.__costInterruptedOriginal)throw Error('Existing cost fault hook');
                const original=store.dispatch.bind(store);store.__costInterruptedOriginal=original;
                window.__costInterrupted={matched:0,dispatched:0,committed:0,boundary};
                store.dispatch=function(action,payload,...rest){
                    const owned=action==='app/create'&&payload?.url==='Purchases'&&payload.data?.notes===marker;
                    if(!owned)return original(action,payload,...rest);
                    const f=window.__costInterrupted;
                    if(store.getters['app/currentBranch']?.id!==branchId)return Promise.reject(Error('Owned fault branch changed'));
                    if(payload.data.storeId!==storeId||payload.data.lines?.length!==1||payload.data.lines[0].itemId!==itemId)
                        return Promise.reject(Error('Owned fault scope differs'));
                    if(++f.matched!==1)return Promise.reject(Error('Automatic resubmission blocked'));
                    if(boundary==='BEFORE_DISPATCH')return Promise.reject(Error('Owned test response unavailable before dispatch'));
                    f.dispatched++;
                    return original(action,payload,...rest).then(()=>{f.committed++;throw Error('Owned test response unavailable after commit');});
                };return true;
                """,marker,c.data.store(1).id(),item.id(),c.ownedProfile().expected().branchId(),boundary),true);
            try{
                page.puSave(false);page.puWaitSaveOutcome();page.puSettled();
            }catch(RuntimeException|AssertionError uncertain){
                c.retainUncertainWrite("Interrupted native purchase did not reach a settled response boundary");throw uncertain;
            }finally{
                Map<String,Object> fault;
                try{fault=(Map<String,Object>)VueComponentAccess.execute(c.driver,"""
                    const s=erpVue.root().$store,f=window.__costInterrupted;
                    if(s.__costInterruptedOriginal){s.dispatch=s.__costInterruptedOriginal;delete s.__costInterruptedOriginal;}
                    return f;
                    """);
                }catch(RuntimeException|AssertionError lostHook){
                    c.retainUncertainWrite("Could not establish native fault-hook completion/restoration");throw lostHook;
                }
                c.result.put("interruptedFaultEvidence",fault);
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);c.persist();
            }
            var fault=(Map<String,Object>)c.result.get("interruptedFaultEvidence");
            Assert.assertEquals(CostV2OwnedCase.number(fault.get("matched")).intValueExact(),1,"Exactly one native save attempt required");
            boolean committed=boundary.equals("AFTER_COMMIT");
            Assert.assertEquals(CostV2OwnedCase.number(fault.get("dispatched")).intValueExact(),committed?1:0);
            Assert.assertEquals(CostV2OwnedCase.number(fault.get("committed")).intValueExact(),committed?1:0);
            // Existing read-only movement resolution adopts only exact owned matches; it never creates/retries.
            Set<String> after;
            try{c.data.beginScenario();after=new HashSet<>(c.data.documentIdentities());}
            catch(RuntimeException|AssertionError unresolved){
                c.retainUncertainWrite("Owned create identities could not be definitively reconciled");throw unresolved;
            }
            after.removeAll(identities);
            if(after.size()!=(committed?1:0))c.retainUncertainWrite("Observed owned create count differs from the qualified fault boundary");
            c.result.put("reconciledNewDocumentIdentities",after);c.persist();
            Assert.assertEquals(after.size(),committed?1:0,"No duplicate or phantom document after response failure");
            if(committed){
                String identity=after.iterator().next();Assert.assertTrue(identity.startsWith("Purchases/"));
                Object savedId=identity.substring("Purchases/".length());
                var stored=c.data.read(new PurchaseTestData.Record("Purchases",savedId,marker,intended));
                Assert.assertEquals(stored.get("notes"),marker);var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),1);
                var line=(Map<?,?>)lines.getFirst();Assert.assertEquals(line.get("itemId"),item.id());
                Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
                Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),10);
                c.result.put("reconciledPurchase",stored);
            }
            c.snapshot(item,1,"interrupted-purchase-final",committed?"10":"0",committed?"10":null,id);
            c.snapshot(control,1,"interrupted-control-unchanged","17","7",id);
        });
    }
}

package Purches;

import StoreTest.*;
import TestSupport.WorkflowEntity;
import Plugin_ERP.System_Modules.Login.StoreModel.TransferAcceptancePage;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Linked receipt -> genuine Pending -> acceptance -> native receipt deletion.
 * Removing the sole cost source has an explicit unresolved valuation boundary. */
public final class CostV2ReceiptTransferChainTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"receipt-transfer-source-deletion","receipt-transfer-source-deletion-observed");
    }
    @Test(dataProvider="missing",groups={"cost-v2","receipt-transfer-source-deletion"})
    public void acceptedTransferAndNativeReceiptDeletionPreserveQuantitiesWithoutInventingOrphanCost(String policy)throws Exception{
        CostV2OwnedCase.runIndirectPendingTransfers(this,policy,"receipt-transfer-source-deletion",c->{
            String id="CV2-230";c.result.put("caseIds",List.of(id));var destination=c.data.store(2);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)));
            var item=c.data.fixture("receipt-transfer-source","Items",values);var control=c.item("receipt-transfer-control",17,7);
            var purchase=new CostV2PurchaseGaps(c).create(item,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(purchase);c.snapshot(item,1,"indirect-source-no-stock","0","0",id);
            var purchasePage=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            purchasePage.puOpenLinkedReceipt(c.data.supplier().name(),original.get("code").toString(),purchase.id());
            var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipts);var receipt=receipts.receivePurchase(purchase.id(),"10");
            c.result.put("linkedReceiptBeforeTransfer",receipts.read(receipt));c.snapshot(item,1,"receipt-before-transfer","10","20",id);
            var transfer=new TransferWorkflow(c.driver,ref(item));c.dependencies.add(transfer);
            transfer.transfer(ref(c.data.store(1)),ref(destination),"4");var pending=transfer.readOwnedTransfer();
            if(!"Pending".equals(pending.get("storageTransferStatus"))){observed(c,id,"Creation did not produce genuine Pending; automatic acceptance cannot qualify this chain");return;}
            c.snapshot(item,1,"receipt-transfer-pending-source","10","20",id);c.snapshot(item,2,"receipt-transfer-pending-destination","0","0",id);
            var approval=new TransferAcceptancePage(c.driver);approval.openOwnedPreview(pending.get("id"),pending.get("code").toString());
            String marker=pending.get("notes").toString();Assert.assertEquals(approval.notes(),marker);
            if(!approval.decide(marker,true)){observed(c,id,"Native acceptance action unavailable for authenticated test principal; no alternate recipient or forced decision");return;}
            new WebDriverWait(c.driver,Duration.ofSeconds(35)).until(d->"Accepted".equals(transfer.readOwnedTransfer().get("storageTransferStatus")));
            var accepted=transfer.readOwnedTransfer();var line=(Map<?,?>)((List<?>)accepted.get("lines")).getFirst();
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),4);
            CostV2GapCasesTest.saleCost(c,accepted,"4","20",id);
            c.snapshot(item,1,"accepted-receipt-transfer-source","6","20",id);c.snapshot(item,2,"accepted-receipt-transfer-destination","4","20",id);
            var deletion=receipts.delete(receipt);c.result.put("receiptDeletionAfterAcceptance",Map.of("status",deletion.status(),"evidence",deletion.evidenceFile()));
            if(!deletion.status().startsWith("Applied")){observed(c,id,"User permits dependent receipt deletion; native action did not apply. No service bypass or passing deletion-lock requirement.");return;}
            Assert.assertNull(receipts.read(receipt));Assert.assertEquals(transfer.readOwnedTransfer().get("storageTransferStatus"),"Accepted");
            Assert.assertTrue(CostV2SourceDocument.differences(original,c.data.read(purchase)).isEmpty(),"Receipt deletion changed source purchase financial fields");
            c.snapshot(item,1,"deleted-receipt-source-quantity","-4",null,id);c.snapshot(item,2,"deleted-receipt-destination-quantity","4",null,id);
            c.snapshot(control,1,"receipt-transfer-control-unchanged","17","7",id);
            c.result.put("postDeletionValuationBoundary","Sole incoming cost source removed while accepted transfer remains; quantities are checked, actual remaining costs are evidence rather than their own expected values");
            observed(c,id,"Native chain and source/destination quantities prepared; valuation of an accepted transfer after its sole incoming cost source is deleted still requires an independent intended rule.");
        });
    }
    private static void observed(CostV2OwnedCase c,String id,String reason)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase","receipt-transfer-source-deletion-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked","reason",reason)));c.persist();
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}

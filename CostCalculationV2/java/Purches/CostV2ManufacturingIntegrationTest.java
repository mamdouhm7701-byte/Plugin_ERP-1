package Purches;

import Invoice.SalesWorkflow;
import StoreTest.*;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Whole owned source/manufacturing/transfer/sale/return/count/price-edit chain, retaining closed audit. */
public final class CostV2ManufacturingIntegrationTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-full-history-chain","manufacturing-full-chain-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","manufacturing-full-history-chain","retained-inventory-audit"})
    public void rawHistoricalPriceChangeReconcilesManufacturingTransferReturnAndExactCount(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"manufacturing-full-history-chain",c->{
            String id="CV2-187";c.result.put("caseIds",List.of(id));var raw=c.item("full-chain-raw",0,0);var destination=c.data.store(2);
            var purchases=new CostV2PurchaseGaps(c);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var source=purchases.create(raw,"100","10",day);c.snapshot(raw,1,"raw-purchase-before-full-chain","100","10",id);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);values.put("isManufacturingItem",true);
            values.put("componentsStoreId",c.data.store(1).id());
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)));
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("full-chain-product","Items",values);
            var manufacturing=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(manufacturing);var made=manufacturing.create("10",day);CostV2GapCasesTest.saleCost(c,made,"10","20",id);
            c.snapshot(raw,1,"raw-consumed-once","80","10",id);c.snapshot(product,1,"product-before-transfer","10","20",id);
            var transfer=new TransferWorkflow(c.driver,ref(product));c.dependencies.add(transfer);
            transfer.transfer(ref(c.data.store(1)),ref(destination),"4");c.result.put("ownedProductTransfer",transfer.readOwnedTransfer());
            c.snapshot(product,1,"source-after-transfer","6","20",id);c.snapshot(product,2,"destination-after-transfer","4","20",id);
            var sales=new SalesWorkflow(c.driver,ref(product),ref(destination),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(sales);var sale=sales.sell("2");CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"2","20",id);
            c.snapshot(product,2,"destination-after-sale","2","20",id);
            var returns=new SalesWorkflow(c.driver,ref(product),ref(destination),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(returns);var returned=returns.returnPart(sale,"1");CostV2GapCasesTest.saleCost(c,returns.readOwned(returned),"1","20",id);
            c.snapshot(product,2,"destination-after-return","3","20",id);
            // Exact count adds no surplus/shortage valuation assumption to this historical integration case.
            c.retainInventoryAudit();new CostV2Stocktaking(c.driver,c.output).executeBorrowed(policy,ref(destination),ref(product),product.values(),
                    new BigDecimal("3"),new BigDecimal("3"),new BigDecimal("20"),id);
            var count=new JSONObject(Files.readString(c.output.resolve("stocktaking-result.json")));
            if(!count.optBoolean("checksCompleted")||!count.getJSONArray("differences").isEmpty())throw new AssertionError("Exact count/zero adjustment qualification incomplete");
            c.snapshot(product,2,"exact-count-does-not-change-stock","3","20",id);
            if(!purchases.editPrice(source,raw,"15")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","historical-raw-price-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native raw purchase edit unavailable after dependent chain; user permits edits, no forced update or passed lock requirement")));c.persist();return;
            }
            c.result.put("rawPurchaseAfterHistoricalEdit",c.data.read(source));c.result.put("manufacturingAfterHistoricalEdit",manufacturing.read());
            c.result.put("saleAfterHistoricalEdit",sales.readOwned(sale));c.result.put("returnAfterHistoricalEdit",returns.readOwned(returned));
            CostV2GapCasesTest.saleCost(c,manufacturing.read(),"10","30",id);CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"2","30",id);
            CostV2GapCasesTest.saleCost(c,returns.readOwned(returned),"1","30",id);
            c.snapshot(raw,1,"raw-after-full-chain-source-edit","80","15",id);
            c.snapshot(product,1,"source-product-after-historical-edit","6","30",id);
            c.result.put("independentChainOracle","Source100@15=value1500. Raw80@15=value1200. Manufacturing10 consumes20 raw,value300,unit30. Product stock6+3=9,value270; net sold1,value30.1200+270+30=1500. Exact count3 has zero adjustment.");
            c.snapshot(product,2,"manufacturing-full-chain-final","3","30",id);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}

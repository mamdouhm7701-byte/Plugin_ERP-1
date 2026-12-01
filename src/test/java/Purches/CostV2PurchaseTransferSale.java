package Purches;

import Invoice.SalesWorkflow;
import StoreTest.TransferWorkflow;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.WebDriver;

/** CV2-054: stock received from a purchase is transferred and sold from the second warehouse. */
final class CostV2PurchaseTransferSale implements AutoCloseable {
    @FunctionalInterface interface Check {
        void stock(int warehouse,String phase,String quantity,String cost) throws Exception;
    }
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record item;
    private TransferWorkflow transfer;
    private SalesWorkflow sale;

    CostV2PurchaseTransferSale(WebDriver driver,PurchaseTestData data,PurchaseTestData.Record item) {
        this.driver=driver;this.data=data;this.item=item;
    }

    void execute(Check check,Map<String,Object> result,List<String> differences) throws Exception {
        check.stock(1,"chain-after-purchase-source","10","20");
        check.stock(2,"chain-before-transfer-destination","0","0");
        transfer=new TransferWorkflow(driver,ref(item),"COST_V2_TEST-");
        transfer.transfer(ref(data.store(1)),ref(data.store(2)),"4");
        check.stock(1,"chain-after-transfer-source","6","20");
        check.stock(2,"chain-after-transfer-destination","4","20");
        sale=new SalesWorkflow(driver,ref(item),ref(data.store(2)),ref(data.customer()),ref(data.agent(false)),"COST_V2_TEST-");
        var saved=sale.readOwned(sale.sell("1"));
        var line=(Map<?,?>)((List<?>)saved.get("lines")).getFirst();
        var cogs=new BigDecimal(line.get("costPrice").toString()).multiply(new BigDecimal(line.get("quantity").toString()));
        result.put("compoundSale",Map.of("id",saved.get("id"),"storeId",saved.get("storeId"),
                "expectedCOGS",20,"actualCOGS",cogs,"itemId",line.get("itemId")));
        if(cogs.compareTo(new BigDecimal("20"))!=0)differences.add("Destination sale COGS: expected 20, actual "+cogs);
        check.stock(1,"chain-after-sale-source","6","20");
        check.stock(2,"chain-after-sale-destination","3","20");
    }

    private static WorkflowEntity ref(PurchaseTestData.Record record) {return new WorkflowEntity(record.id(),record.name());}
    @Override public void close() {
        if(sale!=null)sale.close();
        if(transfer!=null)transfer.close();
    }
}

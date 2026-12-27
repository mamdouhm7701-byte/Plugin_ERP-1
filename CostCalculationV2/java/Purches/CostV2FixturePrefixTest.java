package Purches;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2FixturePrefixTest {
    @Test public void retentionKeepsInvoiceAndMastersForExplicitRecovery() throws Exception {
        String level=System.getProperty(TestSupport.RunCleanupPolicy.LEVEL);
        String enabled=System.getProperty(TestSupport.RunCleanupPolicy.ENABLED);
        var api=new PurchaseFixtureApiStub();
        var driver=api.driver();
        String suffix=java.util.UUID.randomUUID().toString().substring(0,12);
        try{
            var request=new org.json.JSONObject().put("level","XML:CostCalculationV2/suites/01-purchases-testng.xml");
            TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData",false));
            var data=new PurchaseTestData(driver,suffix,"COST_V2_TEST-");
            var invoice=data.seedPurchase(1,"Purchases","2026-12-02","1","0");
            var unit=data.unit(1);
            data.close();
            Assert.assertNotNull(data.read(invoice));
            Assert.assertNotNull(data.read(unit));
            Assert.assertTrue(api.deletes.isEmpty());
            TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData",true));
            PurchaseTestData.resume(driver,suffix,"COST_V2_TEST-").close();
            Assert.assertTrue(api.records.isEmpty());
        }finally{
            if(level==null)System.clearProperty(TestSupport.RunCleanupPolicy.LEVEL);
            else System.setProperty(TestSupport.RunCleanupPolicy.LEVEL,level);
            if(enabled==null)System.clearProperty(TestSupport.RunCleanupPolicy.ENABLED);
            else System.setProperty(TestSupport.RunCleanupPolicy.ENABLED,enabled);
        }
    }
    @Test public void movementCleanupRetainsOwnedMastersAndResumableJournal()throws Exception{
        var api=new PurchaseFixtureApiStub();var driver=api.driver();
        var data=new PurchaseTestData(driver,"c05c05c0-127","COST_V2_TEST-");
        var invoice=data.seedPurchase(1,"Purchases","2026-12-02","1","0");var unit=data.unit(1);
        data.deleteOwnedMovements();
        Assert.assertNull(data.read(invoice),"Cross-owner master cleanup must not begin while this owner's movement survives");
        Assert.assertNotNull(data.read(unit),"Movement phase must retain owned masters for dependency ordering");
        Assert.assertFalse(api.records.isEmpty());
        var resumed=PurchaseTestData.resume(driver,"c05c05c0-127","COST_V2_TEST-");resumed.close();
        Assert.assertTrue(api.records.isEmpty(),"Normal resumed cleanup must verify deleted movements and remove retained masters");
    }
    @org.testng.annotations.Test
    public void linkedScopeCannotReplayTheFullLifecycleOrUseDirectPurchasing() {
        String before=System.getProperty("costv2.purchase.scope");
        try {
            System.clearProperty("costv2.purchase.scope");
            org.testng.Assert.assertFalse(CostV2PurchaseLifecycle.linkedReceiptOnly(true));
            System.setProperty("costv2.purchase.scope","linked-only");
            org.testng.Assert.assertTrue(CostV2PurchaseLifecycle.linkedReceiptOnly(false));
            org.testng.Assert.expectThrows(IllegalArgumentException.class,()->CostV2PurchaseLifecycle.linkedReceiptOnly(true));
            System.setProperty("costv2.purchase.scope","unknown");
            org.testng.Assert.expectThrows(IllegalArgumentException.class,()->CostV2PurchaseLifecycle.linkedReceiptOnly(false));
        } finally {
            if(before==null)System.clearProperty("costv2.purchase.scope");else System.setProperty("costv2.purchase.scope",before);
        }
    }
    @Test
    public void customPrefixKeepsOwnershipAndCleanup() {
        var api = new PurchaseFixtureApiStub();
        var data = new PurchaseTestData(api.driver(),"c05c05c0-123","COST_V2_TEST-");
        var unit = data.unit(1);
        Assert.assertTrue(unit.name().startsWith("COST_V2_TEST-"));
        Assert.assertTrue(data.owns(unit,data.read(unit)));
        data.close();
        Assert.assertTrue(api.records.isEmpty());
    }
    @Test
    public void customPrefixCanResumeOwnedJournal() throws Exception {
        var api = new PurchaseFixtureApiStub();
        var original = new PurchaseTestData(api.driver(),"c05c05c0-125","COST_V2_TEST-");
        var unit = original.unit(1);
        var resumed = PurchaseTestData.resume(api.driver(),"c05c05c0-125","COST_V2_TEST-");
        Assert.assertTrue(resumed.owns(unit,resumed.read(unit)));
        resumed.close();
        Assert.assertTrue(api.records.isEmpty());
    }
    @Test
    public void rejectsUnrecognizedPrefixBeforeBrowserAccess() {
        Assert.expectThrows(IllegalArgumentException.class,
                () -> new PurchaseTestData(null,"c05c05c0-124","UNOWNED-"));
    }

    @Test
    public void recoveredStoreReuseDoesNotCreateDuplicateAccountsOrWarehouse() throws Exception {
        var api = new PurchaseFixtureApiStub();
        var original = new PurchaseTestData(api.driver(), "c05c05c0-126", "COST_V2_TEST-");
        var store = original.store(1);
        var resumed = PurchaseTestData.resume(api.driver(), "c05c05c0-126", "COST_V2_TEST-");
        resumed.reuseRecoveredStore(1, store);
        int before = api.records.size();
        Assert.assertEquals(resumed.store(1).id(), store.id());
        Assert.assertEquals(api.records.size(), before, "Reusing a journaled warehouse must not create new accounts");
        Assert.expectThrows(IllegalArgumentException.class, () -> resumed.reuseRecoveredStore(1,
                new PurchaseTestData.Record("Stores", "unowned", "COST_V2_TEST-unowned", java.util.Map.of())));
        resumed.close();
        Assert.assertTrue(api.records.isEmpty());
    }
}

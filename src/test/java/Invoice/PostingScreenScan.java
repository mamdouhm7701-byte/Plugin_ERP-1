package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.VueComponentAccess;
import SuiteSupport.UiScanner;
import TestSupport.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.openqa.selenium.*;
import org.testng.Assert;

/** Scanner extension inside the owned Test posting lifecycle. */
final class PostingScreenScan {
    private final WebDriver driver;
    private final SalesTestData data;

    private final FixtureSession session;
    private final Path folder;
    private final JSONObject results = new JSONObject();

    PostingScreenScan(WebDriver driver, SalesTestData data) {
        this.driver = driver;
        this.data = data;

        session = new FixtureSession(driver);
        folder =
                System.getenv("ERP_UI_SCAN") == null
                        ? null
                        : Path.of(
                                "target/ui/archive",
                                UUID.fromString(System.getenv("ERP_UI_SCAN")).toString(),
                                "documents");
    }

    private void save() {
        if (folder == null) return;
        try {
            Files.createDirectories(folder);
            Files.writeString(folder.resolve("results.json"), results.toString(2));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void release() {
        VueComponentAccess.execute(driver, "window.__releaseReportPosting?.();");
    }

    void run() {
        if (!"Test".equals(Plugin_ERP.Util.PropertyReader.getProperty("Environment"))
                || !"TestURL".equals(Plugin_ERP.Util.PropertyReader.getProperty("Tenant")))
            throw new IllegalStateException("Test only");
        results.put("environment", "Test");
        release();
        var controls = controls(driver);
        results.put("screen", controls);
        var options = controls.getJSONObject("options");
        boolean manufacturingOnly = "ManufacturingOrder".equals(System.getenv("ERP_POSTING_KINDS"));
        results.put(
                "Sales",
                manufacturingOnly
                        ? new JSONObject().put("status", "not-selected")
                        : new JSONObject().put("status", "reversed").put("voucherRemoved", true));
        save();
        var requested = Set.of(System.getenv().getOrDefault("ERP_POSTING_KINDS", "all").split(","));
        for (String kind :
                List.of(
                        "ReturnSales",
                        "SalesOrder",
                        "Purch",
                        "ReturnPurch",
                        "Collections",
                        "Payments",
                        "Expenses",
                        "Incomes",
                        "CustomerDiscounts",
                        "SupplierDiscounts",
                        "TransfersAndSettlements",
                        "ExchangeOrder",
                        "AdditionOrder",
                        "StorageTransfer",
                        "DamageAdjustment",
                        "ManufacturingOrder",
                        "ShortageAdjustment",
                        "OverflowAdjustment",
                        "Salary")) {
            var row = new JSONObject();
            results.put(kind, row);
            if (!options.has(kind)) row.put("status", "not-observed");
            else if (kind.equals("ShortageAdjustment")
                    || kind.equals("OverflowAdjustment")
                    || kind.equals("Salary")) row.put("status", "inspect-only");
            else if (!requested.contains("all") && !requested.contains(kind))
                row.put("status", "not-selected");
            else {
                session.verify();
                row.put("status", "creating");
                save();
                try {
                    PostingSources.create(
                            driver,
                            kind,
                            source ->
                                    cycle(kind, options.getString(kind), row, source, null, false));
                    row.put("ownerClosed", true);
                } catch (RuntimeException | AssertionError failure) {
                    row.put("failure", failure.getClass().getSimpleName());
                    var frame =
                            Arrays.stream(failure.getStackTrace())
                                    .filter(
                                            f ->
                                                    f.getClassName().startsWith("Invoice.")
                                                            || f.getClassName()
                                                                    .startsWith("StoreTest.")
                                                            || f.getClassName()
                                                                    .startsWith(
                                                                            "FinancialMovementsTest.")
                                                            || f.getClassName()
                                                                    .startsWith("Purches."))
                                    .findFirst();
                    row.put("location", frame.map(Object::toString).orElse("unknown"));
                    System.err.println("Posting scan " + kind + ": " + failure);
                    save();
                    if (manufacturingOnly
                            || row.optBoolean("unsafe")
                            || row.optString("status").equals("reversed")
                            || failure.getSuppressed().length > 0) throw failure;
                } finally {
                    release();
                }
            }
            save();
        }
    }

    static JSONObject controls(WebDriver driver) {
        new ScreenPage(driver).open("post-vouchers", "الترحيل الي الحسابات");
        return new JSONObject(
                (Map<?, ?>)
                        VueComponentAccess.execute(
                                driver,
                                """
                                const keys={Sales:'includeSales',ReturnSales:'includeReturnSales',SalesOrder:'includeSalesOrder',
                                  Purch:'includePurch',ReturnPurch:'includeReturnPurch',Expenses:'includeExpenses',Incomes:'includeIncomes',
                                  TransfersAndSettlements:'transfersAndSettlements',Collections:'customerCollection',Payments:'paymentTransaction',
                                  CustomerDiscounts:'customerDiscountTransaction',SupplierDiscounts:'Supplier Discount Transaction',
                                  ShortageAdjustment:'shortageAdjustment',OverflowAdjustment:'overflowAdjustment',Salary:'postSalary',
                                  ExchangeOrder:'Exchange Order Transaction',AdditionOrder:'Addition Order Transaction',
                                  StorageTransfer:'Storage Transfer Transaction',DamageAdjustment:'Damage Adjustment Transaction',
                                  ManufacturingOrder:'manufacturingOrder'};
                                const labels=[...document.querySelectorAll('legend,label')].filter(e=>e.getClientRects().length)
                                    .map(e=>e.innerText.trim()).filter(Boolean);
                                const result={};
                                for(const [key,i18n] of Object.entries(keys)){
                                    const text=erpVue.root().$t(i18n);
                                    if(labels.filter(v=>v===text).length===1)result[key]=text;
                                }
                                return {options:result,labels:labels.slice(0,32)};
                                """));
    }

    boolean verify(String kind, boolean rejection) {
        var label = controls(driver).getJSONObject("options").getString(kind);
        var row = new JSONObject();
        try {
            PostingSources.create(
                    driver,
                    kind,
                    control -> {
                        PostingDocument inspect =
                                target -> cycle(kind, label, row, target, control, rejection);
                        if (kind.equals("ManufacturingOrder") && !rejection)
                            StoreTest.InventoryPostingDocuments.withValuedManufacturing(
                                    driver, inspect);
                        else PostingSources.create(driver, kind, inspect);
                    });
            if (rejection && row.optBoolean("businessRejection")) {
                Assert.assertEquals(row.getString("status"), "not-posted");
                return false;
            }
            Assert.assertEquals(row.getString("status"), "reversed");
            Assert.assertTrue(row.getBoolean("voucherRemoved"));
            return true;
        } finally {
            release();
        }
    }

    private List<Map<String, Object>> vouchers(Object id) {
        var result = new ArrayList<Map<String, Object>>();
        var rows = (List<?>) data.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData");
        Assert.assertTrue(rows.size() < 500);
        for (Object value : rows) {
            var detail = data.lookup("Vouchers/" + ((Map<?, ?>) value).get("id"));
            if (id.equals(detail.get("sourceTransactionId"))) result.add(detail);
        }
        return result;
    }

    private void cycle(
            String kind,
            String label,
            JSONObject row,
            PostingDocument.Source target,
            PostingDocument.Source control,
            boolean rejection) {
        target = PostingLedger.withPostingState(kind, target, this::vouchers);
        control = PostingLedger.withPostingState(kind, control, this::vouchers);
        var id = target.id();
        var read = target.read();
        var before = read.get();
        String code = Objects.toString(before.get("code"), "");
        row.put("status", "created").put("id", id).put("code", code);
        if (kind.equals("SalesOrder")) row.put("paid", before.get("paid"));
        save();
        Assert.assertNotNull(id);
        Assert.assertEquals(before.get("id"), id);
        Assert.assertEquals(before.get("isPosted"), false);
        Assert.assertTrue(code.matches("[1-9][0-9]*"));
        Assert.assertTrue(vouchers(id).isEmpty());
        String comparison = control == null ? null : PostingLedger.controlCode(control);
        if (control != null) {
            Assert.assertNotEquals(code, comparison);
            Assert.assertNotEquals(id, control.id());
            Assert.assertTrue(vouchers(control.id()).isEmpty());
            target.verifyStock().run();
            control.verifyStock().run();
        }
        var ledgerBefore = rejection ? PostingRejection.snapshot(data) : null;
        if (rejection) PostingRejection.recordCost(before);
        var screen = OwnedReportPosting.guardedOpen(driver, "include" + kind, label, code);
        UiScanner.checkpoint(driver, "posting/" + kind, "before-post");
        session.verify();
        if (kind.equals("ManufacturingOrder")
                && folder != null
                && kind.equals(System.getenv("ERP_POSTING_KINDS"))) {
            var line = (Map<?, ?>) ((List<?>) before.get("lines")).getFirst();
            var cost = new JSONObject();
            for (String field : List.of("quantity", "costPrice", "total", "price"))
                cost.put(field, line.get(field));
            row.put("beforePosting", cost);
            save();
            Assert.assertEquals(cost.getDouble("quantity"), 3.0);
            Assert.assertEquals(
                    cost.getDouble("costPrice"), 160.0, "Saved manufacturing unit cost");
        }
        Path journal =
                Path.of("target/posting-recovery", "document-" + UUID.randomUUID() + ".json");
        var identity =
                SalesTestData.fields(
                        "branchId",
                        session.branchId,
                        "origin",
                        session.origin,
                        "sourceId",
                        id,
                        "documentKind",
                        kind,
                        "code",
                        code);
        FixtureJournals.write(journal, List.of(identity));
        row.put("unsafe", true).put("status", "submitting");
        save();
        Object voucherId = null;
        Throwable primary = null;
        try {
            screen.click("ترحيل");
            try {
                OwnedReportPosting.await(driver, "Posting/post");
            } catch (AssertionError failure) {
                if (!rejection || !PostingRejection.confirmed(driver)) throw failure;
                row.put("businessRejection", true);
                return;
            }
            UiScanner.checkpoint(driver, "posting/" + kind, "post-success");
            screen.dismissSuccess();
            Assert.assertEquals(read.get().get("isPosted"), true);
            var found = vouchers(id);
            Assert.assertEquals(found.size(), 1);
            Assert.assertEquals(found.getFirst().get("isCanceled"), false);
            voucherId = Objects.requireNonNull(found.getFirst().get("id"));
            identity.put("voucherId", voucherId);
            FixtureJournals.write(journal, List.of(identity));
            row.put("voucher", voucherId).put("status", "posted");
            save();
            if (control != null) {
                Assert.assertEquals(PostingLedger.controlCode(control), comparison);
                Assert.assertTrue(vouchers(control.id()).isEmpty());
                PostingLedger.verify(kind, target, before, found.getFirst());
                target.verifyStock().run();
                control.verifyStock().run();
            }
        } catch (RuntimeException | AssertionError failure) {
            primary = failure;
            throw failure;
        } finally {
            try {
                var current = read.get();
                if (Boolean.TRUE.equals(current.get("isPosted"))) {
                    session.verify();
                    reverse(kind, label, code);
                    var after = read.get();
                    row.put("postedAfterReversal", after.getOrDefault("isPosted", JSONObject.NULL));
                    save();
                    var canceled =
                            voucherId == null
                                    ? vouchers(id)
                                    : List.of(data.lookup("Vouchers/" + voucherId));
                    Assert.assertEquals(canceled.size(), 1);
                    var voucher = canceled.getFirst();
                    Assert.assertEquals(voucher.get("sourceTransactionId"), id);
                    if (voucherId != null) Assert.assertEquals(voucher.get("id"), voucherId);
                    Assert.assertEquals(voucher.get("isCanceled"), true);
                    row.put("canceled", true);
                    save();
                    Assert.assertEquals(after.get("isPosted"), false);
                    target.beforeVoucherRemoval().run();
                    new SalesFixtureApi(driver, session.origin, session.branchId, session::verify)
                            .call("delete", "Vouchers", Map.of("id", voucher.get("id")));
                    Assert.assertTrue(vouchers(id).isEmpty());
                    row.put("voucherRemoved", true)
                            .put("status", voucherId == null ? "recovered" : "reversed");
                    row.put("unsafe", false);
                    save();
                    FixtureJournals.write(journal, List.of());
                    if (control != null) {
                        Assert.assertEquals(PostingLedger.controlCode(control), comparison);
                        Assert.assertTrue(vouchers(control.id()).isEmpty());
                        target.verifyStock().run();
                        control.verifyStock().run();
                    }
                } else {
                    Assert.assertNull(voucherId, "Posted document changed before reversal");
                    Assert.assertEquals(current.get("isPosted"), false);
                    Assert.assertTrue(vouchers(id).isEmpty());
                    Assert.assertEquals(
                            VueComponentAccess.execute(
                                    driver,
                                    "return"
                                            + " window.__reportPosting.operations.some(o=>o.state==='pending')"),
                            false);
                    if (rejection && row.optBoolean("businessRejection")) {
                        session.verify();
                        Assert.assertEquals(current.get("id"), id);
                        Assert.assertEquals(current.get("code"), before.get("code"));
                        Assert.assertEquals(PostingLedger.controlCode(control), comparison);
                        Assert.assertTrue(vouchers(control.id()).isEmpty());
                        target.verifyStock().run();
                        control.verifyStock().run();
                        Assert.assertEquals(
                                PostingRejection.snapshot(data),
                                ledgerBefore,
                                "تغيرت القيود أو أرصدة الحسابات بعد رفض الترحيل");
                    }
                    row.put("status", "not-posted");
                    FixtureJournals.write(journal, List.of());
                }
                row.put("unsafe", false);
                save();
                release();
            } catch (RuntimeException | AssertionError cleanup) {
                if (primary == null) throw cleanup;
                primary.addSuppressed(cleanup);
            }
        }
    }

    private void reverse(String kind, String label, String code) {
        var reverse = OwnedReportPosting.guardedOpen(driver, "include" + kind, label, code);
        UiScanner.checkpoint(driver, "posting/" + kind, "before-unpost");
        reverse.click("الغاء الترحيل");
        reverse.visibleElement(By.cssSelector(".swal2-confirm"));
        UiScanner.checkpoint(driver, "posting/" + kind, "confirm-unpost");
        reverse.confirm(true);
        OwnedReportPosting.await(driver, "Posting/unPost");
        UiScanner.checkpoint(driver, "posting/" + kind, "unpost-success");
        reverse.dismissSuccess();
    }
}

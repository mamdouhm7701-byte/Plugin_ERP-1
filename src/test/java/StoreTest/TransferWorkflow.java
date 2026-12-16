/* شرح الملف: تنفيذ رحلة تمر بأكثر من مستند مع مراجعة الربط بينها، ضمن المخازن.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;
import TestSupport.WorkflowEntity;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

public final class TransferWorkflow implements AutoCloseable {
    private static final String ENDPOINT = "ItemTransactions-storageTransfer";
    private final StoreTestData data;
    private final StoreModulePage page;
    private final WebDriverWait wait;
    private final WorkflowEntity item;
    private final String prefix;
    private final WebDriver driver;
    private String marker;
    private StoreTestData.Record savedTransfer;
    private Object costNativeFailure;

    public Object costNativeFailureDiagnostics() {
        return costNativeFailure;
    }

    StoreTestData.Record savedTransfer() {
        return java.util.Objects.requireNonNull(savedTransfer, "No owned transfer was saved");
    }

    public TransferWorkflow(WebDriver driver, WorkflowEntity item) {
        this(driver, item, "QA-ST-");
    }

    public TransferWorkflow(WebDriver driver, WorkflowEntity item, String prefix) {
        this.driver = driver;
        this.prefix = prefix;
        this.item = item;
        data = new StoreTestData(driver, UUID.randomUUID().toString().substring(0, 12), prefix);
        data.beginScenario();
        page = new StoreModulePage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    @SuppressWarnings("unchecked")
    public void transfer(WorkflowEntity from, WorkflowEntity to, String quantity) {
        transfer(from, to, quantity, null);
    }

    @SuppressWarnings("unchecked")
    public void transfer(WorkflowEntity from, WorkflowEntity to, String quantity, String unitName) {
        transfer(from, to, quantity, unitName, null);
    }

    @SuppressWarnings("unchecked")
    public void transfer(
            WorkflowEntity from,
            WorkflowEntity to,
            String quantity,
            String unitName,
            java.time.LocalDate date) {
        transfer(from, to, quantity, unitName, date, false);
    }

    public void transferByName(WorkflowEntity from, WorkflowEntity to, String quantity) {
        transfer(from, to, quantity, null, null, true);
    }

    @SuppressWarnings("unchecked")
    private void transfer(
            WorkflowEntity from,
            WorkflowEntity to,
            String quantity,
            String unitName,
            java.time.LocalDate date,
            boolean byName) {
        costNativeFailure = null;
        capture();
        page.smOpen("storage-transfer/new");
        marker = prefix + "E2E-" + UUID.randomUUID().toString().substring(0, 12);
        page.smCapture(marker, from.id(), item.id());
        page.smChoose("من مخزن", from.name());
        page.smChoose("الي مخزن", to.name());
        page.smNotes(marker);
        if (byName) page.smAddName(item.name());
        else page.smAddPicker(item.name());
        if (unitName != null)
            new Plugin_ERP.System_Modules.Login.StoreModel.AdditionOrderPage(driver)
                    .unit(item.name(), unitName);
        page.smQuantity(item.name(), quantity);
        if (date != null
                && !new Plugin_ERP.Util.AppDatePicker(driver).selectField("date", date.toString()))
            throw new org.testng.SkipException(
                    "Native transfer date unavailable; no forced saved date");
        chooseCurrentCostApprover();
        page.smSave(false);
        try {
            wait.until(
                    d -> {
                        capture();
                        return !page.smSaves().isEmpty();
                    });
        } catch (org.openqa.selenium.TimeoutException failure) {
            Allure.addAttachment(
                    "E2E transfer save diagnostics",
                    "application/json",
                    page.smDiagnostics(),
                    ".json");
            if (prefix.equals("COST_V2_TEST-"))
                try {
                    Object nativeState =
                            Plugin_ERP.Util.VueComponentAccess.execute(
                                    driver,
                                    """
                    const visible=e=>!!e.getClientRects().length;
                    const validation=[...document.querySelectorAll('.invalid-feedback,.text-danger,.swal2-title,.swal2-html-container,.tooltip-inner')]
                      .filter(visible).map(e=>e.innerText.trim()).filter(Boolean);
                    const invalid=[...document.querySelectorAll('form input,form select,form textarea')].filter(visible)
                      .filter(e=>e.validity?.valid===false||e.getAttribute('aria-invalid')==='true')
                      .map(e=>({name:e.name||e.id||'',message:e.validationMessage||'',ariaInvalid:e.getAttribute('aria-invalid')}));
                    const q=[erpVue.root()],seen=new Set();let owned=null;
                    while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                      const s=vm.$data?.selectedItem;
                      if(typeof s?.notes==='string'&&s.notes.startsWith(arguments[0])){
                        owned={transactionDate:s.transactionDate,transactionTime:s.transactionTime,storeId:s.storeId,destinationStoreId:s.destinationStoreId,
                          lines:(s.lines||[]).map(l=>({itemId:l.itemId,unitId:l.unitId,quantity:l.quantity,unitConversionRate:l.unitConversionRate,price:l.price,total:l.total}))};break;}}
                    return {validation,invalid,ownedDraft:owned};
                    """,
                                    marker);
                    costNativeFailure = nativeState;
                    Allure.addAttachment(
                            "Cost transfer native validation and owned draft",
                            "application/json",
                            new org.json.JSONObject((Map<?, ?>) nativeState).toString(),
                            ".json");
                } catch (RuntimeException diagnostics) {
                    failure.addSuppressed(diagnostics);
                }
            throw new AssertionError(
                    "Owned transfer was not saved: " + page.smSaveErrors(), failure);
        }
        page.smSettled();
        capture();
        var saved = page.smSaves().get(page.smSaves().size() - 1);
        var values = (Map<String, Object>) saved.get("values");
        var stored = data.read(new StoreTestData.Record(ENDPOINT, saved.get("id"), marker, values));
        savedTransfer = new StoreTestData.Record(ENDPOINT, saved.get("id"), marker, values);
        Assert.assertEquals(stored.get("storeId"), from.id(), "مطابقة المخزن");
        Assert.assertEquals(stored.get("destinationStoreId"), to.id());
        if (date != null)
            Assert.assertTrue(stored.get("transactionDate").toString().startsWith(date.toString()));
        Assert.assertEquals(stored.get("notes"), marker, "مطابقة الملاحظات");
        var lines = (List<Map<String, Object>>) stored.get("lines");
        Assert.assertEquals(lines.size(), 1);
        Assert.assertEquals(lines.get(0).get("itemId"), item.id(), "مطابقة الصنف");
        Assert.assertEquals(
                new BigDecimal(lines.get(0).get("quantity").toString())
                        .compareTo(new BigDecimal(quantity)),
                0,
                "مطابقة الكمية");
        Allure.addAttachment(
                "Supply chain transfer",
                "application/json",
                new org.json.JSONObject(stored).toString(),
                ".json");
        page.smDismiss();
    }

    @SuppressWarnings("unchecked")
    public void capture() {
        if (marker == null || !marker.equals(page.smCaptureMarker())) return;
        data.rememberAttempts(page.smAttempts(), page.smSaves(), marker);
        for (var saved : page.smSaves()) {
            Assert.assertEquals(saved.get("endpoint"), ENDPOINT);
            data.track(
                    ENDPOINT, saved.get("id"), marker, (Map<String, Object>) saved.get("values"));
        }
    }

    private void chooseCurrentCostApprover() {
        boolean cost = prefix.equals("COST_V2_TEST-");
        boolean warehouse = prefix.equals("QA-ST-");
        if (!cost && !warehouse) return;
        boolean required =
                Boolean.TRUE.equals(
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                "return erpVue.root().$store.getters['app/currentBranch'].enableStorageTransferAcceptance===true;"));
        if (!required) return;
        String name;
        try {
            name =
                    (String)
                            wait.until(
                                    d ->
                                            Plugin_ERP.Util.VueComponentAccess.execute(
                                                    d,
                                                    """
                const root=erpVue.root(),branch=root.$store.getters['app/currentBranch'];
                const owned=arguments[0]
                  ? String(branch.arabicName||'').startsWith('COST_V2_TEST-')
                  : String(branch.arabicName||'').startsWith('QA-BUS-');
                if(!owned)throw new Error('Refuse approval selection outside an owned branch');
                const id=root.$store.state.auth.profile?.userId;
                const vm=root.$router.currentRoute.matched.at(-1)?.instances?.default;
                if(id==null||!Array.isArray(vm?.users))return null;
                const rows=vm.users.filter(u=>String(u.id)===String(id));
                if(rows.length!==1||typeof rows[0].userName!=='string'||!rows[0].userName.trim())return null;
                return vm.users.filter(u=>u.userName===rows[0].userName).length===1?rows[0].userName:null;
                """,
                                                    cost));
        } catch (org.openqa.selenium.TimeoutException unavailable) {
            throw new org.testng.SkipException(
                    "Authenticated test principal is unavailable or ambiguous in native approval choices; no other recipient selected");
        }
        String label =
                Plugin_ERP.Util.VueComponentAccess.execute(
                                driver, "return erpVue.root().$t('userStorageTransferAcceptance');")
                        .toString();
        page.smChoose(label, name);
        Assert.assertTrue(
                Boolean.TRUE.equals(
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                """
            const root=erpVue.root(),vm=root.$router.currentRoute.matched.at(-1).instances.default;
            return String(vm.selectedItem.approverUserId)===String(root.$store.state.auth.profile.userId);
            """)),
                "Approval recipient must be the authenticated test principal; no recipient details persisted in knowledge");
    }

    public Map<String, Object> readOwnedTransfer() {
        var record = savedTransfer();
        var stored = data.read(record);
        Assert.assertTrue(
                stored != null && data.owns(record, stored),
                "Refusing unrelated transfer readback");
        return stored;
    }

    @Override
    public void close() {
        capture();
        data.close();
    }
}

/* شرح الملف: تنفيذ رحلة تمر بأكثر من مستند مع مراجعة الربط بينها، ضمن المخازن.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;

import TestSupport.WorkflowEntity;

import io.qameta.allure.Allure;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    StoreTestData.Record savedTransfer() {
        return java.util.Objects.requireNonNull(savedTransfer, "No owned transfer was saved");
    }

    public TransferWorkflow(WebDriver driver, WorkflowEntity item) {
        this(driver,item,"QA-ST-");
    }

    public TransferWorkflow(WebDriver driver, WorkflowEntity item,String prefix) {
        this.driver=driver;
        this.prefix=prefix;
        this.item = item;
        data = new StoreTestData(driver,UUID.randomUUID().toString().substring(0,12),prefix);
        data.beginScenario();
        page = new StoreModulePage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    @SuppressWarnings("unchecked")
    public void transfer(WorkflowEntity from, WorkflowEntity to, String quantity) {
        transfer(from,to,quantity,null);
    }
    @SuppressWarnings("unchecked")
    public void transfer(WorkflowEntity from, WorkflowEntity to, String quantity,String unitName) {
        capture();
        page.smOpen("storage-transfer/new");
        marker = prefix+"E2E-" + UUID.randomUUID().toString().substring(0, 12);
        page.smCapture(marker, from.id(), item.id());
        page.smChoose("من مخزن", from.name());
        page.smChoose("الي مخزن", to.name());
        page.smNotes(marker);
        page.smAddPicker(item.name());
        if(unitName!=null)new Plugin_ERP.System_Modules.Login.StoreModel.AdditionOrderPage(driver).unit(item.name(),unitName);
        page.smQuantity(item.name(), quantity);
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
    public Map<String,Object> readOwnedTransfer(){
        var record=savedTransfer();var stored=data.read(record);
        Assert.assertTrue(stored!=null&&data.owns(record,stored),"Refusing unrelated transfer readback");return stored;
    }

    @Override
    public void close() {
        capture();
        data.close();
    }
}

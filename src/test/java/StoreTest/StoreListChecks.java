/* شرح الملف: مراجعة قيم كل عمود ظاهر لسند المخزن، بالكود والتاريخ والنوع والكمية والمتعامل أو المخازن والتوقيت حسب الشاشة. يحتفظ بفشل ملاحظات التالف المعروف، ويشمل البحث ومسحه والتصدير إلى PDF وExcel.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.*;

import io.qameta.allure.*;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

import java.time.Duration;
import java.util.*;

final class StoreListChecks {
    private final StoreScenarioTest owner;

    StoreListChecks(StoreScenarioTest owner) {
        this.owner = owner;
    }

    void SM_ListStructure() {
        var record = owner.create(owner.baselineMode(), false, owner.defaultParty());
        owner.find(record);
        var row = owner.page.smDisplayedOwnedRow(owner.marker);
        var stored = owner.data.read(record);
        TestSupport.DisplayedRowAssertions.text(row, stored.get("code").toString(), "الكود");
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(
                        TestSupport.DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                java.time.LocalDate.now(),
                "تاريخ الحركة الظاهر يطابق يوم إنشاء السند");
        if (owner.kind().party() || owner.kind() == StoreMovementKind.MANUFACTURING) {
            String type =
                    switch (owner.kind()) {
                        case ADDITION -> "اذن استلام";
                        case EXCHANGE -> "إذن صرف";
                        case MANUFACTURING -> "إذن تصنيع";
                        default -> throw new IllegalStateException("Unexpected order kind");
                    };
            TestSupport.DisplayedRowAssertions.text(row, type, "نوع الحركة");
            TestSupport.DisplayedRowAssertions.amount(row, "3", "الكمية");
            if (owner.kind() == StoreMovementKind.MANUFACTURING) {
                TestSupport.DisplayedRowAssertions.text(row, "", "نوع البند");
                TestSupport.DisplayedRowAssertions.text(row, "", "المتعامل");
            }
        }

        if (owner.kind().party()) {
            TestSupport.DisplayedRowAssertions.text(row, owner.selectedParty.name(), "المتعامل");
            TestSupport.DisplayedRowAssertions.text(
                    row, owner.partyLabel(owner.defaultParty()), "نوع البند");
        } else if (owner.kind() == StoreMovementKind.TRANSFER) {
            TestSupport.DisplayedRowAssertions.text(row, owner.data.store(1).name(), "من مخزن");
            TestSupport.DisplayedRowAssertions.text(row, owner.data.store(2).name(), "الي مخزن");
            TestSupport.DisplayedRowAssertions.text(row, "حركة جديدة", "حالة الترحيل");
        } else if (owner.kind() != StoreMovementKind.MANUFACTURING) {
            if (owner.kind() == StoreMovementKind.DAMAGE) {
                TestSupport.DisplayedRowAssertions.text(
                        row, owner.data.store(1).name(), "اسم المخزن");
                String time = Objects.toString(stored.get("transactionTime"), "");
                Assert.assertFalse(time.isBlank(), "توقيت الحركة محفوظ");
                java.time.LocalTime.parse(time);
                TestSupport.DisplayedRowAssertions.text(row, time, "توقيت الحركة");
            }
            if (owner.kind() == StoreMovementKind.DAMAGE
                    && owner.marker.equals(stored.get("notes"))
                    && TestSupport.DisplayedRowAssertions.column(row, "الملاحظات", "ملاحظات")
                            .isBlank()) {
                Allure.addAttachment(
                        "بيانات تسوية التالف المحفوظة وصفها الظاهر",
                        "application/json",
                        new org.json.JSONObject(
                                        Map.of(
                                                "code",
                                                stored.get("code"),
                                                "expectedNotes",
                                                owner.marker,
                                                "displayedRow",
                                                row))
                                .toString(),
                        ".json");
                throw new AssertionError(
                        "استعراض تسوية التالف يعرض ملاحظات فارغة رغم حفظها وقراءتها صحيحة لنفس كود"
                                + " السند");
            }
            TestSupport.DisplayedRowAssertions.text(row, owner.marker, "الملاحظات", "ملاحظات");
        }
    }

    void SM_ExportPdf() {
        owner.export("pdf");
    }

    void SM_ExportExcel() {
        owner.export("excel");
    }

    void export(String format) {
        var record = owner.create(owner.baselineMode(), false, owner.defaultParty());
        owner.find(record);
        StoreExportAssertions.assertExportDownloaded(
                owner.caseDriver(), () -> owner.page.smExport(format), format);
    }

    void SM_SearchAndReset() {
        var record = owner.create(owner.baselineMode(), false, owner.defaultParty());
        owner.find(record);
        if (owner.kind() == StoreMovementKind.DAMAGE) {
            Assert.assertFalse(
                    owner.page.smHasListSearch(),
                    "Damage-list contract changed; add explicit search coverage");
            owner.find(record);
            Assert.assertTrue(
                    owner.page.smHasDocument(record.name()),
                    "Owned damage record must survive reopening its list");
            Allure.addAttachment(
                    "Damage list search capability",
                    "text/plain",
                    "No search control is exposed; verified list reopening, not text-search"
                            + " coverage.");
            return;
        }
        Assert.assertTrue(owner.page.smHasListSearch());
        owner.page.smSearch("999999999999");
        new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(25))
                .until(d -> !owner.page.smHasDocument(record.name()));
        owner.page.smSearch(owner.data.read(record).get("code").toString());
        new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(25))
                .until(d -> owner.page.smHasDocument(record.name()));
    }
}

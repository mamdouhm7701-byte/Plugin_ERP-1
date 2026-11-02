/* شرح الملف: حالتان منفصلتان لمسودة محضر الجرد:مطابقة صفها بالكود والتاريخ والمخزن وحالة جديد، ومطابقة الكمية الكسرية والملاحظات بعد إعادة فتحها. يثبت أن الحفظ لم يؤثر على المخزون، ويحذف كل مسودة قبل الحالة التالية دون إقفال الجرد أو ترك تاريخ ترحيل. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StocktakingDraftPage;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class StocktakingDraftListValuesTest extends InventoryCoverageScenario {
    protected String endpoint() {
        return "Stocktakings";
    }

    protected String route() {
        return "inventory";
    }

    protected String title() {
        return "انشاء محضر جديد";
    }

    protected int stockDirection() {
        return 0;
    }

    @Test
    public void draftRowShowsItsCodeDateStoreAndNewStatusWithoutChangingStock() {
        prepare("1.25");
        var record = save();
        var saved = documents.read(record);
        Assert.assertEquals(saved.get("isComplete"), false, "المحضر لم يقفل");
        Assert.assertEquals(saved.get("isPosted"), false, "المحضر لم يرحل");
        var list = new StocktakingDraftPage(driver);
        list.openDrafts();
        var row = list.displayedDraft(saved.get("code").toString());
        DisplayedRowAssertions.text(row, saved.get("code").toString(), "الكود");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                LocalDate.now());
        DisplayedRowAssertions.text(row, refs.store(1).name(), "المخزن");
        DisplayedRowAssertions.text(row, "جديد", "الحالة");
        balance(before);
        Allure.addAttachment(
                "صف مسودة الجرد الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    @Test
    public void reopenedDraftRetainsFractionalActualQuantityAndNotesWithoutChangingStock() {
        prepare("1.25");
        var record = save();
        var saved = documents.read(record);
        var line = (Map<?, ?>) ((java.util.List<?>) saved.get("lines")).getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        Assert.assertEquals(
                new BigDecimal(line.get("actualQuantity").toString())
                        .compareTo(new BigDecimal("1.25")),
                0);
        var draft = new StocktakingDraftPage(driver);
        draft.editDraft(record.id());
        Assert.assertEquals(draft.notesValue(), marker, "الملاحظات ظاهرة كما أُدخلت");
        Assert.assertEquals(
                new BigDecimal(draft.actualQuantity(item.name())).compareTo(new BigDecimal("1.25")),
                0,
                "الرصيد الفعلي ظاهر1.25");
        Assert.assertEquals(documents.read(record).get("isComplete"), false);
        balance(before);
        Allure.parameter("الكمية الفعلية المطلوبة", "1.25");
        Allure.parameter("الملاحظات المطلوبة", marker);
    }
}

package Plugin_ERP.Util.Allur;

import io.qameta.allure.model.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class DirectFailureReasonTest {
    @Test
    public void nestedRootCauseIsExplainedWithoutInventingAProductDefect() {
        Assert.assertTrue(
                DirectFailureReason.explain(
                                "journey failed", "Caused by: net::ERR_INTERNET_DISCONNECTED")
                        .contains("انقطع"));
        Assert.assertTrue(
                DirectFailureReason.explain("Branch profile mismatch: taxPolicy", "")
                        .contains("طريقة الضريبة"));
        Assert.assertTrue(
                DirectFailureReason.explain("Branch profile mismatch: discountLevel", "")
                        .contains("نوع الخصم"));
        Assert.assertTrue(
                DirectFailureReason.explain("TimeoutException", "").contains("لم يتحدد السبب"));
        Assert.assertTrue(DirectFailureReason.explain("unrecognized", "").contains("لا تكفي"));
        Assert.assertFalse(
                DirectFailureReason.explain("private-secret-value", "").contains("private-secret"));
    }

    @Test
    public void everyFailureAndSkipGetsAVisibleReasonWithoutChangingOutcomeOrOriginalTrace() {
        for (var status : List.of(Status.FAILED, Status.BROKEN, Status.SKIPPED)) {
            var details =
                    new StatusDetails()
                            .setMessage("wrapper")
                            .setTrace("Caused by: net::ERR_INTERNET_DISCONNECTED");
            var test =
                    new TestResult()
                            .setStatus(status)
                            .setStatusDetails(details)
                            .setDescriptionHtml("<p>الخطوات</p>");
            var writer = new ReportResultMetadata();
            writer.beforeTestWrite(test);
            writer.beforeTestWrite(test);
            Assert.assertEquals(test.getStatus(), status);
            Assert.assertSame(test.getStatusDetails(), details);
            Assert.assertEquals(
                    test.getStatusDetails().getTrace(),
                    "Caused by: net::ERR_INTERNET_DISCONNECTED");
            Assert.assertTrue(test.getDescriptionHtml().startsWith("<section"));
            Assert.assertEquals(
                    test.getDescriptionHtml().split("<h2>وقفنا ليه؟</h2>", -1).length, 2);
            Assert.assertTrue(test.getDescriptionHtml().contains("الخطوات"));
        }
    }

    @Test
    public void responseNumbersServicesAndUnknownEvidenceRemainDistinct() {
        var rows =
                RequestFailureExplanation.fromRecordedText(
                        "Fixture delete Stores: {\"status\":500,\"message\":\"private detail\"}");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("path"), "/Stores");
        String html = RequestFailureExplanation.html(rows);
        Assert.assertTrue(html.contains("500"));
        Assert.assertTrue(html.contains("حذف البيانات"));
        Assert.assertTrue(html.contains("داخل الخادم"));
        Assert.assertFalse(html.contains("private detail"));
        Assert.assertTrue(
                RequestFailureExplanation.fromRecordedText("Failure somewhere 500").isEmpty());
        Assert.assertTrue(RequestFailureExplanation.html(List.of()).contains("غير مسجلين"));
        for (int status : List.of(400, 401, 403, 404, 409, 422, 429, 500, 502, 503, 504))
            Assert.assertFalse(
                    RequestFailureExplanation.meaning(status).matches("(?s).*[A-Za-z].*"));
    }

    @Test
    public void failureSourcesUseEvidenceAndGiveAnExplicitReviewAction() {
        String[][] examples = {
            {"net::ERR_INTERNET_DISCONNECTED", "خطأ في الاتصال"},
            {"tab crashed", "خطأ في المتصفح"},
            {"sessionnotcreatedexception", "خطأ في المتصفح"},
            {"Fixture delete Stores: {\"status\":500}", "خطأ من الخادم"},
            {"status code 503", "خطأ من الخادم"},
            {"HTTP 502", "خطأ من الخادم"},
            {"execution timeout expired", "خطأ من الخادم"},
            {"status: 403", "مشكلة دخول أو صلاحيات"},
            {"Branch profile mismatch: taxPolicy", "توقف للحماية أو تجهيز البيانات"},
            {"InvalidSelectorException", "خطأ في الاختبار"},
            {"cost difference", "اختلاف في نتيجة البرنامج — يحتاج مراجعة"},
            {"NoSuchElementException", "تعذر تنفيذ خطوة على الشاشة — يحتاج مراجعة"},
            {"TimeoutException", "تعذر تنفيذ خطوة على الشاشة — يحتاج مراجعة"},
            {"unrecognized", "مصدر العطل غير محسوم — يحتاج مراجعة"}
        };
        for (String[] row : examples) {
            var source = OutcomeClassification.source("wrapper", row[0], "");
            Assert.assertEquals(source.label(), row[1], row[0]);
            Assert.assertFalse(source.review().isBlank());
            Assert.assertTrue(source.html().contains("المراجعة المطلوبة"));
            Assert.assertFalse(source.html().matches("(?s).*[A-Za-z]+</p>.*"));
        }
        Assert.assertEquals(
                OutcomeClassification.source("comparison failed", "", "APPLICATION_DEFECT").label(),
                "خطأ مؤكد في البرنامج");
        Assert.assertTrue(
                OutcomeClassification.source("expected [10] but found [9]", "", "")
                        .label()
                        .contains("يحتاج مراجعة"));
        Assert.assertFalse(
                OutcomeClassification.source("random 500 items", "", "")
                        .label()
                        .equals("خطأ من الخادم"));
        var test =
                new TestResult()
                        .setStatus(Status.BROKEN)
                        .setStatusDetails(new StatusDetails().setMessage("tab crashed"));
        new ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(
                test.getLabels().stream()
                        .anyMatch(
                                l ->
                                        l.getName().equals("تصنيف العطل")
                                                && l.getValue().equals("خطأ في المتصفح")));
        Assert.assertTrue(test.getDescriptionHtml().contains("أساس التصنيف"));
        Assert.assertTrue(
                RequestFailureExplanation.html(
                                List.of(Map.of("status", 500, "path", "/api/Stores")))
                        .contains("خطأ من الخادم"));
    }

    @Test
    public void everyRegisteredExplanationUsesSpacedNumberedSteps() {
        int count = 0;
        for (String reference : ScenarioCaseDescriptions.references()) {
            String[] pair = reference.split("#", 2);
            String html = ScenarioCaseDescriptions.html(pair[0], pair[1]);
            Assert.assertTrue(
                    html.contains("<ol>") && html.contains("margin-bottom:20px"), reference);
            Assert.assertTrue(
                    html.contains("بيانات التجربة") && html.contains("النتيجة المطلوبة"),
                    reference);
            Assert.assertFalse(html.contains("||"), reference);
            count++;
        }
        Assert.assertTrue(count >= 1649);
    }

    @Test
    public void selectedBranchModesAndCostPolicyHaveClearArabicReasons() {
        Assert.assertTrue(
                DirectFailureReason.explain("Branch cost policy differs from the run selection", "")
                        .contains("طريقة التكلفة الفعلية"));
        Assert.assertTrue(
                DirectFailureReason.explain("Persisted cost policy does not match the request", "")
                        .contains("لم تغيّر إعداد الفرع"));
        Assert.assertTrue(
                DirectFailureReason.explain(
                                "Not applicable to the selected cost policy; run separately", "")
                        .contains("لا تُحسب ناجحة"));
        Assert.assertTrue(
                DirectFailureReason.explain(
                                "Branch direct sales/purchases differ from the run selection", "")
                        .contains("وضع المبيعات أو المشتريات"));
    }
}

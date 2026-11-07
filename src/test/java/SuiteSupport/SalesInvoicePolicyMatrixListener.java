/* شرح الملف: يفتح تشغيل مراجعة المبيعات ونقاط البيع والمطعم على سياسات الضريبة الثلاث ونوعَي الخصم، بنفس تجهيز الفروع وتنظيفها المعتمد. */
package SuiteSupport;

public final class SalesInvoicePolicyMatrixListener extends XmlReviewSuiteListener {
    @Override
    BusinessRunDialog.Selection selection() throws Exception {
        String previous = System.getProperty("xml.review.default");
        System.setProperty("xml.review.default", XmlSuiteCatalog.SALES_POLICY_REVIEW);
        try {
            return BusinessRunDialog.choose(true);
        } finally {
            if (previous == null) System.clearProperty("xml.review.default");
            else System.setProperty("xml.review.default", previous);
        }
    }
}

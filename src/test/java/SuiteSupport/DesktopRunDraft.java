/* شرح الملف: يجمع اختيارات البيزنس المشتركة بين التشغيل المحلي وGitHub بدون الاحتفاظ ببيانات الدخول. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.Set;

record DesktopRunDraft(
        BusinessRunRequest business,
        String environment,
        String tenant,
        int workers,
        boolean headless,
        boolean resourceProtection) {
    DesktopRunDraft {
        if (!Set.of("Cloud", "Test").contains(environment))
            throw new IllegalArgumentException("اختار Cloud أو Test");
        tenant = tenant.strip();
        if (!tenant.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}"))
            throw new IllegalArgumentException("اكتب اسم التننت بحروف إنجليزية أو أرقام أو شرطة");
        if (workers < 1 || workers > 6)
            throw new IllegalArgumentException("اختار من ١ إلى ٦ متصفحات");
        java.util.Objects.requireNonNull(business);
    }
}

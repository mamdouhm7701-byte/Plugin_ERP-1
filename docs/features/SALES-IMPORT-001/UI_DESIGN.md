# UI-D2 - Simple sales invoice upload

Feature SALES-IMPORT-001. Revision r2. Proposed design; no app implementation. Replaces UI-D1.

Use one existing screen/modal, matching the ERP's existing visual style.

```text
رفع فواتير المبيعات من Excel

[تنزيل النموذج]
[اختيار ملف]  اسم الملف المختار  [رفع]

عند وجود خطأ:
الصف 7: كود العميل غير موجود. صحح الملف وارفعه مرة أخرى.

عند صحة البيانات:
عدد الفواتير | الإجمالي | المدفوع | المتبقي
[حفظ الفواتير]

بعد الحفظ:
رسالة بالنتيجة وعدد الفواتير التي تم حفظها.
```

Keep preview/confirmation inline as the user previously requested. Show a compact invoice list/detail only if needed to check the uploaded data; avoid exposing implementation identifiers or recovery workflows. Error messages use row/field and familiar Arabic words. While saving, prevent repeated clicks. If outcome is uncertain, say so plainly and reconcile through existing services before retry; never invent success or hide an actual partially completed batch.

Policy/discount level come from the selected branch. Their verification stays in existing business logic; no new policy controls are added here. Keep keyboard access, clear errors, RTL and readable amounts within the existing component conventions. No new dashboard, navigation flow or application framework is needed. Story approval is the only approval gate.

import type { Options, Selection } from "./studioModel";

export function RunExtras({ form, options, onChange }: {
  form: Selection; options?: Options; onChange: (form: Selection) => void;
}) {
  const remote = form.mode === "github";
  return <>
    <label className="switch-card">
      <input type="checkbox" checked={form.sendMail}
        disabled={!remote && !options?.mail?.ready && !form.sendMail}
        onChange={(event) => onChange({ ...form, sendMail: event.target.checked })} />
      <span><strong>إرسال التقرير على Gmail بعد التشغيل</strong><small>
        {remote ? "للمستلمين المضبوطين في أسرار GitHub. لازم تكون إعدادات البريد موجودة هناك."
          : options?.mail?.ready ? <>المستلمون: <bdi>{options.mail.recipients}</bdi>. الإرسال بعد انتهاء التشغيل، مع توضيح حالة التنضيف في التقرير.</>
            : "جهّز Gmail من Set-ReportMail.ps1 على جهازك عشان تفعّل الإرسال."}
      </small></span>
    </label>
    <label className="switch-card">
      <input type="checkbox" checked={form.recordVideo}
        onChange={(event) => onChange({ ...form, recordVideo: event.target.checked })} />
      <span><strong>تسجيل فيديو للمشاكل</strong><small>بيسجل خطوات الاختبار، ويحتفظ بفيديو الحالات الفاشلة فقط داخل تقرير Allure.</small></span>
    </label>
  </>;
}

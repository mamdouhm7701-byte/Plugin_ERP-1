/* شرح الملف: يلخّص اختيارات المستخدم ويشرح اللي هيحصل بعد بداية التشغيل. */
import { type Selection, activities, taxes, selected } from "./studioModel";
import { type Suite, suiteBrief } from "./SuitePicker";
export function SetupGuide({
  form,
  suite,
}: {
  form: Selection;
  suite?: Suite;
}) {
  const remote = form.mode === "github";
  const activity = selected(activities, form.activity);
  return (
    <aside className="guide-aside">
      <section className="card live-summary">
        <span className="eyebrow">تجربتك في سطرين</span>
        <h2>{suite?.label || "اختار حزمة"}</h2>
        <p>{suiteBrief(suite)}</p>
        <dl>
          <div>
            <dt>الحساب</dt>
            <dd>
              <bdi>
                {form.environment} / {form.tenant || "—"}
              </bdi>
            </dd>
          </div>
          {!suite?.hr && <div>
            <dt>النشاط</dt>
            <dd>{activity}</dd>
          </div>}
          {!suite?.hr && <div>
            <dt>الضريبة</dt>
            <dd>{selected(taxes, form.tax)}</dd>
          </div>}
        </dl>
        <span className="local-label">
          {remote ? "على GitHub" : "على الجهاز الحالي"}
        </span>
      </section>
      <section className="card next-guide">
        <h3>إيه اللي هيحصل بعد البداية؟</h3>
        <ol>
          <li>
            <strong>تجهيز</strong>
            <span>{suite?.hr ? "الدخول لشؤون الموظفين على الحساب المختار." : "تجهيز فرع وبيانات التجربة."}</span>
          </li>
          <li>
            <strong>اختبار</strong>
            <span>عرض عدد الحالات ونتيجة كل حالة.</span>
          </li>
          <li>
            <strong>تقرير وتنضيف</strong>
            <span>افتح التقرير أول ما يجهز، وتابع التنضيف لحد النهاية.</span>
          </li>
        </ol>
      </section>
      <details className="card help-guide">
        <summary>أول مرة تستخدم الاستوديو؟</summary>
        <p>
          امشي مع زر «التالي». كل اختيار تحته شرح، وتقدر ترجع تعدّل قبل البداية.
        </p>
        <p>
          نجحت = الحالة وافقت المتوقع. فشلت = فيه فرق محتاج مراجعة. لم تنفّذ =
          الحالة ما كملتش التنفيذ.
        </p>
      </details>
    </aside>
  );
}

/* شرح الملف: يشرح إعدادات الحساب والضريبة والخصم والجرد والمتصفحات ويعرض الاختيارات المناسبة للتشغيل. */
import type { Selection, Options } from "./studioModel";
import { activities, taxes, discounts, inventory } from "./studioModel";
function Choice({
  label,
  hint,
  value,
  options,
  onChange,
  ltr = false,
  disabled = false,
}: {
  label: string;
  hint: string;
  value: string;
  options: string[][];
  onChange: (value: string) => void;
  ltr?: boolean;
  disabled?: boolean;
}) {
  const id = "choice-" + label.replaceAll(" ", "-");
  return (
    <label className="field">
      <span>{label}</span>
      <select
        disabled={disabled}
        aria-label={label}
        aria-describedby={id}
        value={value}
        dir={ltr ? "ltr" : "rtl"}
        onChange={(event) => onChange(event.target.value)}
      >
        {options.length ? (
          options.map(([id, name]) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))
        ) : (
          <option value="">مفيش حسابات محفوظة</option>
        )}
      </select>
      <small id={id}>{hint}</small>
    </label>
  );
}
function Switch({
  label,
  hint,
  checked,
  onChange,
}: {
  label: string;
  hint: string;
  checked: boolean;
  onChange: (value: boolean) => void;
}) {
  return (
    <label className="switch-card">
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
      />
      <span>
        <strong>{label}</strong>
        <small>{hint}</small>
      </span>
    </label>
  );
}

export function RunOptions({
  step,
  form,
  options,
  onChange,
}: {
  step: number;
  form: Selection;
  options?: Options;
  onChange: (value: Selection) => void;
}) {
  const remote = form.mode === "github";
  const invoiceReview = form.suite === "sales-invoice-policy-review-testng.xml";
  function update<K extends keyof Selection>(name: K, value: Selection[K]) {
    onChange({ ...form, [name]: value });
  }
  return (
    <>
      {" "}
      {step === 1 && (
        <>
          <div className="fields">
            <Choice
              label="البيئة"
              hint="اختار Cloud أو Test حسب النسخة اللي عايز تجرب عليها."
              value={form.environment}
              options={[
                ["Cloud", "Cloud"],
                ["Test", "Test"],
              ]}
              ltr
              onChange={(value) => {
                const environment = value as Selection["environment"];
                onChange({
                  ...form,
                  environment,
                  tenant: options?.[environment][0] || "",
                });
              }}
            />
            {remote ? (
              <label className="field">
                <span>الحساب (التننت)</span>
                <input
                  aria-label="الحساب (التننت)"
                  dir="ltr"
                  value={form.tenant}
                  onChange={(event) => update("tenant", event.target.value)}
                  placeholder="Demo"
                />
                <small>
                  اسم التننت المرتبط بأسرار البيئة المختارة على GitHub.
                </small>
              </label>
            ) : (
              <>
                {" "}
                <Choice
                  label="الحساب (التننت)"
                  hint="ده الحساب اللي الاختبار هيدخل عليه ببيانات الدخول المحفوظة."
                  value={form.tenant}
                  options={(options?.[form.environment] || []).map((value) => [
                    value,
                    value,
                  ])}
                  ltr
                  onChange={(value) => update("tenant", value)}
                />
              </>
            )}
            <Choice
              label="النشاط"
              disabled={invoiceReview}
              hint="النشاط بيحدد الشاشات والحالات المناسبة اللي الرن هيختارها."
              value={form.activity}
              options={activities}
              onChange={(value) =>
                onChange({
                  ...form,
                  activity: value,
                  additionalTax: value === "RESTAURANT" && form.additionalTax,
                })
              }
            />
          </div>
          {!options && (
            <div className="inline-note" role="status">
              بنحمّل الحسابات المحفوظة. لو التحميل وقف، جرّب إعادة تحميل الشاشة.
            </div>
          )}
          {!remote && options && !form.tenant && (
            <div className="inline-note" role="alert">
              البيئة دي مفيهاش حسابات محفوظة. اختار بيئة تانية أو ضيف بيانات
              الحساب في إعدادات المشروع.
            </div>
          )}
        </>
      )}
      {step === 2 && (
        <>
          {invoiceReview && (
            <p className="inline-note">
              مراجعة الفواتير بتجرّب السياسات الثلاث مع نوعي الخصم تلقائيًا على
              المطاعم. اختيار الضريبة والخصم هنا بيُستبدل بالتركيبات الست.
            </p>
          )}
          <div className="fields">
            <Choice
              label="سياسة الضريبة"
              disabled={invoiceReview}
              hint="طريقة حساب الضريبة اللي هيتجهّز بيها فرع التجربة."
              value={form.tax}
              options={taxes}
              onChange={(value) => update("tax", value)}
            />
            <Choice
              label="مكان الخصم"
              disabled={invoiceReview}
              hint="اختار خصم الفاتورة كلها أو خصم كل صنف لوحده."
              value={form.discount}
              options={discounts}
              onChange={(value) => update("discount", value)}
            />
            <Choice
              label="نظام الجرد"
              hint="نفس نظام الجرد اللي عايز تراجع سلوك البرنامج عليه."
              value={form.stocktaking}
              options={inventory}
              onChange={(value) => update("stocktaking", value)}
            />
          </div>
          <div className="inline-note">
            <strong>اختياراتك هتتطبّق فعلًا.</strong> مشغّل المشروع هيجهّز فرع
            التجربة بالإعدادات دي قبل الحالات.
          </div>
          {form.activity === "RESTAURANT" && (
            <Switch
              label="تفعيل الضريبة الإضافية للمطعم"
              hint="بتحدد إذا كان فرع المطاعم في الرن هيشتغل بالإضافية."
              checked={form.additionalTax}
              onChange={(value) => update("additionalTax", value)}
            />
          )}
        </>
      )}
      {step === 3 && (
        <>
          <Choice
            label="عدد المتصفحات"
            hint={
              remote
                ? "GitHub يقبل من ٣ إلى ٦ متصفحات. الحالات المستقلة المسموح بتوازيها هي اللي تشتغل مع بعض."
                : "٣ متصفحات معناها تشغيل الحالات المسموح بتوازيها مع بعض. العدد الفعلي بيتأثر بحماية الموارد وتنظيم الحالات."
            }
            value={String(form.workers)}
            options={(remote ? [3, 4, 5, 6] : [1, 2, 3, 4, 5, 6]).map(
              (value) => [
                String(value),
                value === 1 ? "متصفح واحد" : value + " متصفحات",
              ],
            )}
            onChange={(value) => update("workers", Number(value))}
          />
          {!remote && (
            <Switch
              label="شغّل في الخلفية (هيدلس)"
              hint="لما تفعّلها، المتصفحات تشتغل من غير نوافذ. هتتابع التقدم والنتائج من هنا."
              checked={form.headless}
              onChange={(value) => update("headless", value)}
            />
          )}
          {!remote && (
            <Switch
              label="ضبط العدد حسب موارد الجهاز"
              hint="يسمح للمشغّل يقلل عدد المتصفحات لو موارد الجهاز مش كفاية."
              checked={form.resourceProtection}
              onChange={(value) => update("resourceProtection", value)}
            />
          )}
          {!remote && (
            <Switch
              label="مشاركة بيانات قراءة استعراض المبيعات"
              hint="الحالات المؤهلة بتشارك فاتورتين داخل كل كلاس. باقي الحالات بتحتفظ ببياناتها الخاصة."
              checked={form.shareSalesBrowseData}
              onChange={(value) => update("shareSalesBrowseData", value)}
            />
          )}
          <div className="inline-note">
            عايز تشوف خطوات الاختبار في المتصفحات؟ اقفل «شغّل في الخلفية».
          </div>
        </>
      )}
    </>
  );
}

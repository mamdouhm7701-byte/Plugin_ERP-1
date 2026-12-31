import { resolveSuite, supportsRetention } from "./studioModel";
/* شرح الملف: يرشد المستخدم لاختيار الحزمة ومكان تشغيلها وقواعدها، ويراجعها معه قبل البداية. */
import { useEffect, useRef, useState, type FormEvent } from "react";
import { motion } from "motion/react";
import { SuitePicker } from "./SuitePicker";
import { GitHubSettings, type StudioApi } from "./GitHubSettings";
import {
  type Options,
  type Selection,
  activities,
  taxes,
  discounts,
  inventory,
  selected,
  isHesba,
  productTenants,
} from "./studioModel";
import { RunOptions } from "./RunOptions";
import { RunExtras } from "./RunExtras";
import { SetupGuide } from "./SetupGuide";

const steps = [
  "نطاق التشغيل",
  "مكان التجربة",
  "قواعد الفرع",
  "طريقة التشغيل",
  "راجع وابدأ",
];
const guidance = [
  "اختار الحزمة، وحدد التشغيل على جهازك أو GitHub.",
  "حدد النسخة والحساب اللي هيتعمل عليهم الاختبار.",
  "اختار نفس الإعدادات اللي عايز تختبر البرنامج بيها.",
  "حدد عدد المتصفحات، وهل تحب تشوفها أثناء التجربة.",
  "بص على الاختيارات مرة أخيرة، وبعدها ابدأ.",
];
export function GuidedSetup({
  options,
  form,
  onChange,
  locked,
  offline,
  workspaceBusy,
  pending,
  onStart,
  api,
  checked,
  onChecked,
}: {
  options?: Options;
  form: Selection;
  onChange: (form: Selection) => void;
  locked: boolean;
  offline: boolean;
  workspaceBusy: boolean;
  pending: boolean;
  onStart: (event: FormEvent) => Promise<void>;
  api: StudioApi;
  checked: string;
  onChecked: (value: string) => void;
}) {
  const [step, setStep] = useState(form.rerunSource ? 3 : 0);
  const heading = useRef<HTMLHeadingElement>(null);
  const firstRender = useRef(true);
  useEffect(() => {
    if (firstRender.current) firstRender.current = false;
    else heading.current?.focus();
  }, [step]);
  const remote = form.mode === "github";
  const hesba = isHesba(form, options);
  const suites = (options?.suites || []).filter(
    (entry) => !hesba || !entry.total || (entry.hesbaHidden || 0) < entry.total,
  );
  function chooseProduct(next: boolean) {
    if (next === hesba) return;
    // Hesba starts on its test site; the cloud one is chosen explicitly.
    const environment = next && options?.hesba?.Test.length ? "Test" : form.environment;
    const tenants = productTenants(options, environment, next);
    const current = options?.suites.find((entry) => entry.path === form.suite);
    const emptied = next && current?.total && (current.hesbaHidden || 0) >= current.total;
    onChange({
      ...form,
      environment,
      tenant: ["Demo", "TestURL"].find((name) => tenants.includes(name)) || tenants[0] || "",
      loginUrl: "",
      directSales: next ? true : form.directSales,
      directPurchases: next ? true : form.directPurchases,
      suite: emptied ? "suites/levels/smoke-testng.xml" : form.suite,
    });
  }
  const suite = options && resolveSuite(options.suites, form.suite);
  const invoiceReview = form.suite === "additional/internal/reviews/modules/sales/sales-invoice-policy-review-testng.xml";
  const identity = form.repository.trim() + "\n" + form.branch.trim();
  const cannotContinue =
    locked ||
    !options ||
    !suite ||
    (step > 0 && (!form.tenant.trim() || (!remote && !form.loginUrl && !options?.[form.environment].includes(form.tenant)))) ||
    (remote && (!suite.remote || checked !== identity));
  const cannotStart = cannotContinue || offline || (!remote && workspaceBusy) || (!remote && form.sendMail && !options?.mail?.ready);
  const activity = selected(activities, form.activity);
  const summary = [
    ["النظام", hesba ? "حسبة" : "بلاجن"],
    ["مكان التشغيل", remote ? "GitHub" : "على جهازي"],
    ["حزمة الاختبارات", suite?.label || "—"],
    ...(remote
      ? [
          ["المستودع", form.repository],
          ["الفرع", form.branch],
          [
            "جهاز GitHub",
            form.runner === "hosted" ? "جهاز GitHub العادي" : "جهاز خاص",
          ],
        ]
      : []),
    ["بيئة التشغيل", form.environment],
    ["الحساب (التننت)", form.tenant || "لسه ما اخترتش"],
    ...(!remote && form.loginUrl ? [["رابط التشغيل", form.loginUrl]] : []),
    ["نوع النشاط", activity],
    ["سياسة الضريبة", invoiceReview ? "السياسات الثلاث" : selected(taxes, form.tax)],
    ["الخصم", invoiceReview ? "نوعا الخصم" : selected(discounts, form.discount)],
    ["الجرد", selected(inventory, form.stocktaking)],
    ["طريقة التكلفة", form.costPolicy === "LastPrice" ? "آخر سعر شراء" : "متوسط التكلفة"],
    ...(hesba
      ? []
      : [
          ["المبيعات", form.directSales ? "مباشر" : "غير مباشر"],
          ["المشتريات", form.directPurchases ? "مباشر" : "غير مباشر"],
        ]),
    ["إرسال Gmail", form.sendMail ? "نعم، بعد التشغيل" : "لا"],
    ...(form.sendMail ? [["المستلمون", remote ? "المضبوطون في أسرار GitHub" : options?.mail?.recipients || "إعدادات Gmail ناقصة"]] : []),
    ["فيديو المشاكل", form.recordVideo ? "تسجيل والاحتفاظ بالفاشل فقط" : "بدون فيديو"],
    ...(supportsRetention(form.suite)
      ? [["Clean up test data", form.cleanUpTestData ? "مفعّل" : "مقفول؛ البيانات هتتساب"]]
      : []),
    ["المتصفحات المطلوبة", String(form.workers)],
    ["ظهور المتصفحات", remote || form.headless ? "في الخلفية" : "ظاهرة قدامك"],
    [
      "حماية الموارد",
      remote
        ? "إعدادات مشغّل GitHub"
        : form.resourceProtection
          ? "مفعّلة"
          : "مقفولة",
    ],
    ...(form.activity === "RESTAURANT"
      ? [["الضريبة الإضافية", form.additionalTax ? "مفعّلة" : "مقفولة"]]
      : []),
  ];
  function submit(event: FormEvent) {
    event.preventDefault();
    if (step < 4) {
      if (!cannotContinue) setStep(step + 1);
    } else if (!cannotStart) void onStart(event);
  }
  return (
    <>
      <section className="hero welcome">
        <div>
          <span className="eyebrow">ERP STUDIO · تجربة بخطوات واضحة</span>
          <h1>من أول اختيار، لحد آخر نتيجة.</h1>
          <p>اختار أي حزمة، وشغّلها على جهازك أو GitHub في ٥ خطوات بسيطة.</p>
          <span className="hero-pill">
            {remote ? "GitHub · تشغيل عن بُعد" : "تشغيل محلي · على جهازك"}
          </span>
        </div>
        <div className="orbit" aria-hidden="true">
          <span>✓</span>
          <i />
          <b>01 → 05</b>
        </div>
      </section>
      <ol className="setup-steps" aria-label="خطوات إعداد التشغيل">
        {steps.map((name, index) => (
          <li key={name}>
            <button
              type="button"
              className={
                index === step ? "current" : index < step ? "complete" : ""
              }
              aria-current={index === step ? "step" : undefined}
              disabled={locked || index > step}
              onClick={() => setStep(index)}
            >
              <span>{index < step ? "✓" : index + 1}</span>
              <strong>{name}</strong>
            </button>
          </li>
        ))}
      </ol>
      <form onSubmit={submit} className="guided-layout">
        <div className="guided-main">
          {form.rerunSource && <p className="hint">لو الحالة لها بيانات اختبار متعددة، ممكن تتعاد بكل بياناتها.</p>}
          {form.rerunSource && <div className="inline-note" role="status">إعادة الحالات المتعثرة بنفس إعدادات التشغيل المحفوظ. تقدر تغيّر البريد والفيديو، والنتيجة الجديدة هتتسجل بشكل منفصل. <button type="button" className="secondary" disabled={locked} onClick={() => onChange({ ...form, rerunSource: "" })}>تجهيز تشغيل عادي</button></div>}
          <section className="card guided-card">
            <div className="step-title">
              <span className="step-number">0{step + 1}</span>
              <div>
                <span className="eyebrow">الخطوة {step + 1} من ٥</span>
                <h2 ref={heading} tabIndex={-1}>
                  {steps[step]}
                </h2>
                <p>{guidance[step]}</p>
              </div>
            </div>
            <fieldset disabled={locked || !options || Boolean(form.rerunSource && step < 3)}>
              <motion.div
                key={step}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                className="step-body"
              >
                {step === 0 && (
                  <>
                    <div
                      className="execution-modes"
                      role="group"
                      aria-label="مكان التشغيل"
                    >
                      <button
                        type="button"
                        aria-pressed={!remote}
                        onClick={() =>
                          onChange({
                            ...form,
                            mode: "local",
                            tenant: !remote || options?.[form.environment].includes(form.tenant)
                              ? form.tenant : options?.[form.environment][0] || "",
                          })
                        }
                      >
                        <strong>على جهازي</strong>
                        <span>التشغيل والمتصفحات على الكمبيوتر الحالي.</span>
                      </button>
                      <button
                        type="button"
                        aria-pressed={remote}
                        onClick={() =>
                          onChange({
                            ...form,
                            mode: "github",
                            loginUrl: "",
                            workers: Math.max(3, form.workers),
                          })
                        }
                      >
                        <strong>على GitHub</strong>
                        <span>التشغيل على جهاز GitHub ومتابعته من هنا.</span>
                      </button>
                    </div>
                    <div className="execution-modes" role="group" aria-label="النظام">
                      <button type="button" aria-pressed={!hesba} onClick={() => chooseProduct(false)}>
                        <strong>بلاجن</strong>
                        <span>كل الشاشات والحالات.</span>
                      </button>
                      <button type="button" aria-pressed={hesba} onClick={() => chooseProduct(true)}>
                        <strong>حسبة</strong>
                        <span>من غير حالات الشاشات المخفية عن حسبة.</span>
                      </button>
                    </div>
                    {hesba && (
                      <div className="inline-note" role="status">
                        حالات الشاشات دي مخفية ومش هتتنفذ: {options?.hesba?.screens.join("، ")}.
                        {suite?.total ? ` الحزمة المختارة: ${suite.total - (suite.hesbaHidden || 0)} من ${suite.total} حالة قبل فلترة النشاط والإعدادات.` : ""}
                      </div>
                    )}
                    <SuitePicker
                      suites={suites}
                      value={form.suite}
                      remote={remote}
                      onChange={(suite) =>
                        onChange({
                          ...form,
                          suite,
                          activity:
                            suite === "additional/internal/reviews/modules/sales/sales-invoice-policy-review-testng.xml"
                              ? "RESTAURANT"
                              : form.activity,
                        })
                      }
                    />
                    {remote && (
                      <GitHubSettings
                        form={form}
                        onChange={onChange}
                        checked={checked}
                        onChecked={onChecked}
                        api={api}
                      />
                    )}
                  </>
                )}
                <fieldset disabled={Boolean(form.rerunSource)}><RunOptions
                  step={step}
                  form={form}
                  options={options}
                  onChange={onChange}
                /></fieldset>
                {step === 3 && <RunExtras form={form} options={options} onChange={onChange} />}
                {step === 4 && (
                  <>
                    <div className="review-heading">
                      <span aria-hidden="true">✓</span>
                      <div>
                        <h3>دي التجربة اللي هتبدأ</h3>
                        <p>
                          {remote
                            ? "تشغيل على GitHub بالكود المرفوع والإعدادات دي."
                            : "تشغيل على جهازك بالإعدادات دي."}
                        </p>
                      </div>
                    </div>
                    <dl className="review-grid">
                      {summary.map(([label, value]) => (
                        <div key={label}>
                          <dt>{label}</dt>
                          <dd>
                            <bdi>{value}</bdi>
                          </dd>
                        </div>
                      ))}
                    </dl>
                    <div className="inline-note">
                      الاختبار هيضيف بيانات تجربة، وبعد الحالات يبدأ تنضيفها حسب
                      قواعد المشروع. سيب نافذة التشغيل مفتوحة لحد ما تظهر رسالة
                      النهاية.
                    </div>
                  </>
                )}
              </motion.div>
            </fieldset>
            <footer className="wizard-actions">
              <button
                className="secondary"
                type="button"
                disabled={step === 0 || locked}
                onClick={() => setStep(step - 1)}
              >
                رجوع
              </button>
              <span>{step + 1} / 5</span>
              <button
                className="primary"
                disabled={step === 4 ? cannotStart : cannotContinue}
                type="submit"
              >
                {step === 4
                  ? pending
                    ? "بنبدأ التشغيل…"
                    : remote
                      ? "ابدأ على GitHub"
                      : "ابدأ التشغيل"
                  : "التالي"}
                <span aria-hidden="true">←</span>
              </button>
            </footer>
            {!remote && workspaceBusy && !locked && (
              <p className="inline-note" role="status">
                فيه رن تاني شغال. تقدر تراجع اختياراتك، وتبدأ بعد ما يخلص
                التنضيف.
              </p>
            )}
          </section>
        </div>
        <SetupGuide form={form} suite={suite} />
      </form>
    </>
  );
}

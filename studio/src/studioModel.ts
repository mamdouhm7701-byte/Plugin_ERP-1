/* شرح الملف: يجمع أسماء الاختيارات ومعاني حالات التشغيل اللي بتستخدمها شاشات الاستوديو. */
import type { Suite } from "./SuitePicker";
export type Options = {
  Cloud: string[];
  Test: string[];
  environment: string;
  tenant: string;
  suites: Suite[];
  hesba?: { Cloud: string[]; Test: string[]; screens: string[] };
  repository: string;
  mail?: { ready: boolean; recipients: string };
};
export const initial = {
  mode: "local",
  suite: "suites/levels/smoke-testng.xml",
  repository: "",
  branch: "main",
  runner: "hosted",
  environment: "Cloud" as "Cloud" | "Test",
  tenant: "",
  loginUrl: "",
  activity: "PUBLIC",
  discount: "TRANSACTION",
  tax: "NET_BASED",
  stocktaking: "PERIODIC",
  workers: 3,
  headless: true,
  additionalTax: false,
  directSales: true,
  directPurchases: true,
  costPolicy: "PricesAverage",
  resourceProtection: true,
  sendMail: false,
  recordVideo: false,
  paginationScope: "case",
  shareSalesBrowseData: true,
  masterBrowseScope: "class",
  purchaseFilterScope: "case",
  parallelActivityMasters: false,
  cleanUpTestData: true,
  rerunSource: "",
  rerunMethods: [] as string[],
};
export type Selection = typeof initial;
export const mailMessages: Record<string, string> = {
  waiting: "إرسال Gmail مفعّل؛ التقرير هيتبعت بعد انتهاء التشغيل",
  pending: "التقرير في انتظار الإرسال", sending: "جاري إرسال التقرير على Gmail",
  sent: "تم قبول التقرير للإرسال على Gmail", partial: "تم قبول الإرسال بتقارير جزئية. راجع إعداد Google Drive",
  unconfirmed: "الإرسال غير مؤكد؛ راجع البريد قبل المحاولة تاني",
};
export const activities = [
  ["PUBLIC", "عام"],
  ["RESTAURANT", "مطاعم"],
  ["CONSTRUCTION", "مقاولات"],
  ["CONCRETE", "خرسانة"],
  ["CAR_SHOWROOM", "معرض سيارات"],
];
export const taxes = [
  ["NET_BASED", "على الصافي"],
  ["ITEM_BASED", "على الأصناف"],
  ["PRICE_INCLUDED", "السعر شامل الضريبة"],
];
export const discounts = [
  ["TRANSACTION", "على الحركة"],
  ["ITEMS", "على الأصناف"],
];
export const inventory = [
  ["PERIODIC", "دوري"],
  ["CONTINUOUS", "مستمر"],
];
export function isHesba(form: { environment: "Cloud" | "Test"; tenant: string; loginUrl: string }, options?: Options) {
  return Boolean(options?.hesba?.[form.environment].includes(form.tenant)) ||
    /^https?:\/\/([^/:]+\.)?hesbaksa\.com([:/]|$)/i.test(form.loginUrl.trim());
}
export function productTenants(options: Options | undefined, environment: "Cloud" | "Test", hesba: boolean) {
  return (options?.[environment] || []).filter(
    (tenant) => Boolean(options?.hesba?.[environment].includes(tenant)) === hesba,
  );
}
export function selected(options: string[][], value: string) {
  return options.find(([id]) => id === value)?.[1] || value;
}

export type Phase =
  | "idle"
  | "setup"
  | "running"
  | "cleanup"
  | "stopping"
  | "stopped"
  | "stopped-only"
  | "done"
  | "failed"
  | "blocked";
export type RunState = {
  phase: Phase;
  mode?: string;
  uncertain?: boolean;
  remoteError?: string;
  url?: string;
  updatedAt?: string;
  previewUpdatedAt?: string;
  previewPhase?: string;
  problem?: string;
  runId?: number;
  localId?: string;
  suitePath?: string;
  suiteName?: string;
  countsAvailable?: boolean;
  frames?: { worker: string; image: string; capturedAt: string }[];
  activeCases?: { thread: number; label: string }[];
  active?: boolean;
  stopRequested?: boolean;
  pauseRequested?: boolean;
  workspaceBusy?: boolean;
  current?: string;
  passed?: number;
  failed?: number;
  skipped?: number;
  reportReady?: boolean;
  allureRunId?: string;
  bugReportAvailable?: boolean;
  bugReportGeneratedAt?: string;
  bugReportEvidence?: boolean;
  bugReportStatus?: string;
  confirmedBugs?: number;
  suspectedBugs?: number;
  automationIssues?: number;
  recordedAt?: string;
  canRetry?: boolean;
  canMail?: boolean;
  issueCount?: number;
  canRetryIssues?: boolean;
  totalCases?: number;
  remainingCases?: number;
  mailStatus?: string;
  sendMail?: boolean;
  recordVideo?: boolean;
  historyWarning?: string;
  cleanupOpen?: boolean;
  branchLifecycle?: { status?: string; label?: string; hold?: boolean };
  cleanupEnabled?: boolean;
  retainedByUser?: boolean;
  cleanupMillis?: number;
  savedGitHubActive?: boolean;
  savedSnapshot?: boolean;
  seconds?: number;
  events?: string[];
  cases?: { title: string; reason: string; status: string }[];
};
export const phases: Record<Phase, string> = {
  idle: "جاهز للتشغيل",
  setup: "جاري التجهيز",
  running: "الحالات شغالة",
  cleanup: "جاري التنضيف",
  stopping: "جاري الإيقاف",
  stopped: "تم الإيقاف والتنضيف",
  "stopped-only": "تم الإيقاف فقط",
  done: "اكتمل التشغيل",
  failed: "اكتمل وفيه حالات فشلت",
  blocked: "التشغيل توقف",
};
export const phaseHelp: Record<Phase, string> = {
  idle: "لسه مفيش تشغيل بدأ من النافذة دي. ابدأ من إعداد التشغيل.",
  setup:
    "بنجهّز الفرع وبيانات الحالات. عدّاد النتائج هيبدأ يتغير مع تنفيذ الاختبارات.",
  running: "الحالات بتتنفّذ دلوقتي. الأرقام بتتحدّث مع كل حالة تخلص.",
  stopping: "طلب الإيقاف اتسجل. بنستنى الحالة الجارية تخلص، وبنمنع الحالات والجولات الجديدة، وبعدها ننضف بيانات التجربة. سيب الاستوديو مفتوح.",
  stopped: "التشغيل اتوقف بناءً على طلبك والتنضيف اكتمل. النتائج المنفّذة محفوظة في السجل والتقارير.",
  "stopped-only": "النتائج محفوظة. تقدر تراجع بقايا فرع التجربة وتنضفها وقت ما تحتاج.",
  cleanup:
    "الاختبارات خلصت، وبنزيل بيانات التجربة. سيب نافذة التشغيل مفتوحة لحد رسالة النهاية.",
  done: "التشغيل والتنضيف خلصوا بنجاح. تقدر تراجع التقرير أو تجهّز تجربة جديدة.",
  failed:
    "التشغيل انتهى وفيه حالات فشلت. افتح التقرير وشوف المتوقع واللي حصل قبل ما تقرر تعيدها.",
  blocked:
    "التشغيل توقف قبل تأكيد اكتمال التنضيف. راجع سجل الخطوات والتقرير لو متاح، وبقايا البيانات من أداة التنضيف الحالية.",
};

function combinableScreen(path: string) {
  return /^suites\/(?:business|modules)\/(?:[\w-]+\/)*[\w-]+-testng\.xml$/.test(path)
    && !path.includes("/reviews/");
}

export function resolveSuite(suites: Suite[], selection: string): Suite | undefined {
  if (!selection.includes("|")) return suites.find((suite) => suite.path === selection);
  const paths = [...new Set(selection.split("|").map((path) => path.trim()))];
  const byPath = new Map(suites.map((suite) => [suite.path, suite]));
  const screens: Suite[] = [];
  for (const path of paths) {
    const screen = byPath.get(path);
    if (!screen || !combinableScreen(path)) return undefined;
    screens.push(screen);
  }
  if (screens.length === 1) return screens[0];
  return {
    path: paths.join("|"),
    label: screens.map((screen) => screen.label).join("، "),
    module: "اختيار مجمّع",
    description: "تشغيل " + screens.length + " ملفات مع بعض من غير تكرار الحالات المشتركة.",
    remote: screens.every((screen) => screen.remote),
  };
}

export function supportsRetention(suite: string) {
  if (suite.includes("|")) return suite.split("|").every(combinableScreen);
  if (suite === "reports-regression-testng.xml" ||
      /^suites\/report-smoke\/[a-z]+-testng\.xml$/.test(suite)) return true;
  if (/^suites\/sprints\/[a-z0-9-]+-testng\.xml$/.test(suite)) return true;
  if (suite === "suites/features/cost-stock-v2-testng.xml" ||
      /^CostCalculationV2\/suites\/[a-z0-9-]+-testng\.xml$/.test(suite)) return true;
  return /^(?:suites\/(?:business|modules|hr)\/(?:[a-zA-Z0-9_-]+\/)*[a-zA-Z0-9_-]+|(?:suites\/levels\/)?(?:smoke|sanity|e2e|regression))-testng\.xml$/.test(suite);
}

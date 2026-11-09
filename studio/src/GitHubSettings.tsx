/* شرح الملف: يرشد المستخدم لتوصيل المستودع والفرع قبل إرسال التشغيل إلى GitHub. */
import { useState } from "react";
import type { initial } from "./studioModel";
export type StudioApi = <T>(path: string, body?: object) => Promise<T>;
export function GitHubSettings({
  form,
  onChange,
  checked,
  onChecked,
  api,
}: {
  form: typeof initial;
  onChange: (value: typeof initial) => void;
  checked: string;
  onChecked: (value: string) => void;
  api: StudioApi;
}) {
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [attempt, setAttempt] = useState("");
  const identity = form.repository.trim() + "\n" + form.branch.trim();
  async function check() {
    setAttempt(identity);
    setBusy(true);
    setMessage("");
    onChecked("");
    try {
      const result = await api<{ user: string }>("github/check", {
        repository: form.repository,
        branch: form.branch,
      });
      onChecked(identity);
      setMessage("متصل بحساب " + result.user + ". المستودع والفرع جاهزين.");
    } catch (error) {
      setMessage((error as Error).message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="github-settings">
      <div className="fields">
        <label className="field">
          <span>المستودع على GitHub</span>
          <input
            aria-label="المستودع على GitHub"
            dir="ltr"
            value={form.repository}
            placeholder="owner/repository"
            onChange={(event) =>
              onChange({ ...form, repository: event.target.value })
            }
          />
          <small>اسم صاحب المستودع وبعده اسم المشروع.</small>
        </label>
        <label className="field">
          <span>الفرع المرفوع</span>
          <input
            aria-label="الفرع المرفوع"
            dir="ltr"
            value={form.branch}
            placeholder="main"
            onChange={(event) =>
              onChange({ ...form, branch: event.target.value })
            }
          />
          <small>GitHub هيستخدم الكود المرفوع على الفرع ده.</small>
        </label>
        <label className="field">
          <span>جهاز GitHub</span>
          <select
            aria-label="جهاز GitHub"
            value={form.runner}
            onChange={(event) =>
              onChange({ ...form, runner: event.target.value })
            }
          >
            <option value="hosted">جهاز GitHub العادي</option>
            <option value="self-hosted">جهاز خاص متصل بـGitHub</option>
          </select>
          <small>
            الجهاز العادي حدّه ٦ ساعات. الجهاز الخاص لازم يكون متصل ومتجهّز
            مسبقًا.
          </small>
        </label>
      </div>
      <div className="inline-note">
        بيانات دخول البرنامج بتتاخد من أسرار بيئة Cloud أو Test على GitHub.
        الحساب المحفوظ على جهازك بيُستخدم لتوصيل GitHub.
      </div>
      <div className="github-verify">
        <button
          className="secondary"
          type="button"
          disabled={busy || !form.repository.trim() || !form.branch.trim()}
          onClick={check}
        >
          {busy ? "بنتحقق…" : "تحقق من اتصال GitHub"}
        </button>
        <p role="status">
          {checked === identity
            ? message || "الاتصال جاهز للفرع المختار."
            : attempt === identity && message
              ? message
              : "تحقق من المستودع والفرع المختارين قبل ما تكمل."}
        </p>
      </div>
    </div>
  );
}

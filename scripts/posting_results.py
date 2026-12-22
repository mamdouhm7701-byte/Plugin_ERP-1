"""Offline validation of owned document posting and reversal evidence."""
import argparse
import hashlib
import html
import json
from collections import defaultdict
from pathlib import Path

from ui_archive import ROOT, preserve, read

STATES = {"before-post", "post-success", "before-unpost", "confirm-unpost", "unpost-success"}
COMMON = set("Sales ReturnSales SalesOrder Purch ReturnPurch Collections Payments Expenses Incomes CustomerDiscounts SupplierDiscounts TransfersAndSettlements".split())
STOCK = set("ExchangeOrder AdditionOrder StorageTransfer DamageAdjustment ManufacturingOrder".split())
EXCLUDED = {"ShortageAdjustment", "OverflowAdjustment", "Salary"}


def evidence(session):
    folder = ROOT / session
    report = read(folder / "documents/results.json")
    environment = report.pop("environment", "Cloud Demo")
    completion = read(folder / "run/round-completion.json")
    captures = defaultdict(list)
    inventory = set()
    options = report.pop("screen")
    labels = [label for label in options["labels"] if label in options["options"].values()]
    selectors = {}
    checked = defaultdict(list)
    for path in folder.glob("*.json"):
        sample = read(path)
        inventory.add(sample["inventory"])
        kind = sample["screen"].partition("/")[2] or "Sales"
        captures[kind].append(sample["state"])
        if sample["state"] in ("before-post", "before-unpost"):
            boxes = [x for x in sample["elements"] if x.get("type") == "checkbox" and "form:" in x["css"]]
            if len(boxes) == len(labels) + 1 and len(labels) == len(options["options"]):
                by_label = dict(zip(labels, boxes[1:]))
                observed = {key: by_label[label] for key, label in options["options"].items()}
                checked[kind].append([k for k, v in observed.items() if v["checked"]] == [kind])
                if not selectors:
                    selectors = {k: {f: v[f] for f in ("css", "unique", "disabled", "strategy")}
                                 for k, v in observed.items()}
    if len(inventory) != 1:
        raise ValueError("Inventory evidence missing or mixed")
    method = inventory.pop()
    options["formOrderLocators"] = selectors
    expected = COMMON | (EXCLUDED - {"Salary"}) | (STOCK if method == "CONTINUOUS" else set())
    errors = sorted(expected - set(options["options"]))
    for kind in options["options"]:
        report.setdefault(kind, {"status": "not-run"})
    for kind, row in report.items():
        row["states"] = sorted(captures[kind])
        row["singleSelection"] = checked[kind] == [True, True]
        row["cycleObserved"] = (row["status"] == "reversed" or
                                (row.get("postedAfterReversal") is False and row.get("canceled") is True))
        row["verified"] = (row["status"] == "reversed" and row.get("voucherRemoved") is True
                           and row["singleSelection"] and not row.get("failure") and not row.get("unsafe")
                           and (kind == "Sales" or row.get("ownerClosed") is True)
                           and len(row["states"]) == 5 and set(row["states"]) == STATES
                           and not completion["stopped"])
        if kind in options["options"] and not row["verified"] and kind not in EXCLUDED and row["status"] != "not-selected":
            errors.append(kind)
    recovery = folder / "recovery/branch-cleanup.json"
    return dict(session=session, environment=environment, inventory=method, completion=completion, controls=options,
                recovery=read(recovery)["status"] if recovery.exists() else None,
                documents=report, incomplete=errors)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--verify", nargs=2)
    args = parser.parse_args()
    preserve()
    sessions = []
    for path in sorted(Path("target/ui/archive").glob("*/documents/results.json")):
        folder = path.parent.parent
        if not (folder / "run/round-completion.json").exists():
            continue
        target = ROOT / folder.name / "documents/results.json"
        recovery = folder / "recovery/branch-cleanup.json"
        if recovery.exists():
            copy = ROOT / folder.name / "recovery/branch-cleanup.json"
            copy.parent.mkdir(exist_ok=True, parents=True)
            if not copy.exists():
                copy.write_bytes(recovery.read_bytes())
        target.parent.mkdir(exist_ok=True, parents=True)
        if not target.exists():
            with target.open("xb") as stream:
                stream.write(path.read_bytes())
        elif target.read_bytes() != path.read_bytes():
            raise ValueError("Conflicting document evidence")
    for path in sorted(ROOT.glob("*/documents/results.json")):
        sessions.append(evidence(path.parent.parent.name))
    if not sessions:
        if args.verify:
            raise SystemExit("Missing document evidence")
        return
    body = json.dumps(sessions, ensure_ascii=False, indent=2)
    digest = hashlib.sha256(Path(__file__).read_bytes() + body.encode()).hexdigest()[:16]
    out = ROOT / "reports" / ("posting-" + digest)
    out.parent.mkdir(exist_ok=True)
    page = ['''<!doctype html><html lang="ar" dir="rtl"><meta charset=utf-8>
    <title>الترحيل إلى الحسابات</title><style>body{font:17px Tahoma;margin:4%;color:#153550}
    table{width:100%;border-collapse:collapse}td,th{padding:10px;text-align:right;border-bottom:1px solid #ccc}
    th{background:#193f56;color:white}.ok{color:#00674e}.warn{color:#a34120}small{color:#536376}
    </style><h1>الترحيل إلى الحسابات وإلغاء الترحيل</h1>
    <p>يشترط النجاح اكتمال خمس لقطات والتحقق من القيد وإلغائه وتنظيف بيانات الجلسة. فحص العجز والفائض والرواتب يقتصر على عناصر الشاشة.</p>''']
    for item in sessions:
        name = "المستمر" if item["inventory"] == "CONTINUOUS" else "الدوري"
        status = "اكتمل التنظيف" if item["completion"]["cleaned"] else (
            "توقف التشغيل ثم استُعيدت البيانات وحُذف الفرع" if item["recovery"] == "DELETED" else "التنظيف غير مؤكد")
        page.append(f'<h2>الجرد {name} · {html.escape(item["environment"])}</h2><p>{status}</p><small>{item["session"]}</small><table>'
                    '<tr><th>المستند<th>الحالة<th>اللقطات<th>التحقق')
        for kind, row in sorted(item["documents"].items()):
            if row["status"] == "not-observed":
                continue
            label = item["controls"]["options"].get(kind, kind)
            result = "تم الترحيل والإلغاء والتنظيف" if row["verified"] else (
                "فحص العنصر فقط" if kind in EXCLUDED else
                "تم الإلغاء وتعذر التنظيف التلقائي" if row["cycleObserved"] else
                "لم يُنفّذ" if row["status"] in ("not-run", "not-selected") else "لم يكتمل")
            if row.get("postedAfterReversal") is False and row.get("canceled"):
                row_status = "أُلغي الترحيل"
            else:
                row_status = row["status"]
            style = "ok" if row["verified"] else "warn"
            page.append(f'<tr><td>{html.escape(label)}<td>{html.escape(row_status)}'
                        f'<td>{len(row["states"])}<td class="{style}">{result}')
        page.append("</table>")
    out.with_suffix(".json").write_text(body, encoding="utf8")
    out.with_suffix(".html").write_text("".join(page), encoding="utf8")
    print(out)
    if args.verify:
        session, method = args.verify
        item = next(s for s in sessions if s["session"] == session)
        if item["inventory"] != method or item["incomplete"]:
            raise SystemExit("Check coverage " + str(item["incomplete"]))


if __name__ == "__main__":
    main()

"""Build a self-contained Arabic review from the canonical catalogue and sanitized run facts."""
from collections import Counter
from pathlib import Path
from argparse import ArgumentParser
import hashlib
import json
import re
from test_branch_review_manual import ACTIVITIES, ROOT, combinations

def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def verify_evidence(scope, references, matrix):
    destinations = {r["id"]: r["title"] for r in references}
    smoke = scope.get("smoke", [])
    if len({r["case"] for r in smoke}) != len(smoke):
        raise ValueError("Duplicate preview case")
    for item in smoke:
        if (destinations.get(item["case"]) != item["title"]
                or item["status"] not in {"passed", "failed", "broken", "skipped"}):
            raise ValueError("Unmatched preview evidence for " + item["case"])
    seen = set()
    for run in scope["runs"]:
        key = run["id"]
        if key in seen or tuple(run["config"]) not in matrix:
            raise ValueError("Duplicate or invalid run " + key)
        seen.add(key)
        if run["complete"] and not (run["retained"] and run.get("branch")):
            raise ValueError("Unverified retention for " + key)
        if len(set(run["selected"])) != len(run["selected"]) or set(run["selected"]) - destinations.keys():
            raise ValueError("Unmatched report selection for " + key)
        counts = Counter(row[1] for row in run["results"])
        expected = (counts["نجح"], counts["فشل"] + counts["خطأ تقني"], counts["لم يُنفذ"])
        if sum(expected) != len(run["results"]) or expected != (run["passed"], run["failed"], run["skipped"]):
            raise ValueError("Inconsistent execution totals for " + key)


def for_ordinary_test(case):
    if case["group"] == "شؤون الموظفين":
        return case
    revised = dict(case)
    source = case["pre"]
    pre = re.sub(r"كلاود ديمو|Cloud\s*/\s*Demo", "بيئة الاختبار العادية", source, flags=re.I)
    if pre != source:
        revised["pre"] = pre.replace("وتنظيف محروس", "مع الاحتفاظ بالبيانات")
        revised["reviewNote"] = "نُقل شرط البيئة إلى الاختبار العادي. تحقّق من توفر النشاط والصلاحيات قبل التنفيذ."
    revised["cleanup"] = "احتفظ بفرع التجربة وبياناته. استعد قيم الإعدادات المؤقتة فقط عند الحاجة."
    return revised


def render(catalog, evidence, output, manual_output=None):
    cases=read(catalog)["cases"]
    fields=read(ROOT/"docs/testing/test-branch-fields.json")
    references=read(ROOT/"docs/testing/report-tab-reference.json")["reports"]
    scope=read(evidence) if evidence else {"runs":[]}
    references.extend(scope.get("activityReports", []))
    if len({r["id"] for r in references}) != len(references):
        raise ValueError("Duplicate activity report")
    matrix=list(combinations())
    ids={c["id"] for c in cases}
    assert len(ids)==len(cases) and len(set(matrix))==576
    assert all(f["case"] in ids for f in fields) and all(r["id"] in ids for r in references)
    verify_evidence(scope, references, set(matrix))
    digest = hashlib.sha256(catalog.read_bytes()).hexdigest()
    if scope.get("catalogSha256", digest) != digest:
        raise ValueError("Evidence refers to a different catalogue revision")
    reviewed = [for_ordinary_test(c) for c in cases]
    data=dict(cases=reviewed, fields=fields, reports=references, matrix=matrix, activities=ACTIVITIES,
              evidence=scope, digest=digest)
    page=(ROOT/"scripts/test_branch_review.html").read_text(encoding="utf8")
    output.parent.mkdir(exist_ok=True,parents=True)
    if manual_output:
        if manual_output.resolve() in (catalog.resolve(), output.resolve()):
            raise ValueError("Choose a separate file for the Test presentation copy")
        manual_output.parent.mkdir(exist_ok=True, parents=True)
        manual = dict(sourceSha256=digest, environment="Test", retain=True,
                      cases=[c for c in reviewed if c["group"] != "شؤون الموظفين"])
        manual_output.write_text(json.dumps(manual, ensure_ascii=False, indent=2)+"\n", encoding="utf8")
    output.write_text(page.replace("__REVIEW__",json.dumps(data,ensure_ascii=False,separators=(",",":")).replace("<","\\u003c")),encoding="utf8")
    print(len(ids),Counter(c["status"] for c in cases),len(fields),len(references),len(scope["runs"]))

if __name__=="__main__":
    parser=ArgumentParser()
    parser.add_argument("catalog",type=Path)
    parser.add_argument("output",type=Path)
    parser.add_argument("--evidence",type=Path)
    parser.add_argument("--manual-output",type=Path)
    args=parser.parse_args()
    render(args.catalog,args.evidence,args.output,args.manual_output)

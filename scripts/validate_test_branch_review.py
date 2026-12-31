"""Validate current manual catalogue links against the selected TestNG methods and public IDs."""
from pathlib import Path
import json
import sys
import xml.etree.ElementTree as ET
from test_branch_review_manual import ROOT, combinations, merge_test_review, smoke_sources, report_cases


def require(condition, message):
    if not condition:
        raise ValueError(message)


def load(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def verify(folder):
    cases = load(folder / "cases.json")["cases"]
    ids = load(folder / "case-ids.json")
    indexed = {c["id"]: c for c in cases}
    require(len(cases) == len(indexed), "Duplicate manual IDs")
    for c in cases:
        require(ids[c['source']] == c['id'], c['id'] + " source conflict")
        for field in ("title", "steps", "pre", "data", "expected", "status"):
            require(bool(c.get(field)), f"{c['id']} missing {field}")

    resources = ROOT / "src/test/resources"
    active = {c.get("name")+"#"+m.get("name") for c in
              ET.parse(resources/"regression-testng.xml").iter("class") for m in c.iter("include")}
    links = set()
    for c in cases:
        if c["auto"].startswith("مرجع سابق"):
            continue
        for field in ("source", "reference", "auto"):
            name = c.get(field, "")
            if name in active:
                links.add(name)
        if c["source"].startswith("Manual.Posting#"):
            for name in active:
                if name.startswith("Invoice.AccountPostingTest#") and name.split("#")[1] in c["auto"]:
                    links.add(name)
    require(not active-links, "Missing selected method links: "+str(sorted(active-links)))

    rel = load(ROOT/"docs/testing/manual-review-links.json")
    for number, ref in rel.items():
        cls, method = ref["method"].split("#")
        found = list(resources.rglob(ref["suite"]))
        require(len(found)==1, number+" suite ambiguous")
        entries = [e for e in ET.parse(found[0]).iter("class") if e.get("name")==cls]
        require(any(not list(e.iter("include")) or method in {m.get("name") for m in e.iter("include")}
                    for e in entries), f"{number} not selected by {ref['suite']}")
        require(indexed[number]["reference"]==ref["method"], number+" wrong reference")
    require(len(set(combinations())) == 576, "Incomplete matrix")
    require(len(smoke_sources())==71, "Check report smoke changes")
    reports=list(report_cases())
    require(len(reports)==78 and sum("ReportSmoke." in r["reference"] for r in reports)==71,
            "Review report catalogue and explicit historical references")
    new=[]
    merge_test_review(new,{})
    require(len(new)==121,"Unexpected branch/report review scope")
    for r in new:
        require(indexed[r["id"]]["source"]==r["source"],r["id"]+" source changed")
    new[0]["status"]="قيد التنفيذ"
    merge_test_review(new,{})
    require(len(new)==121 and new[0]["status"]=="قيد التنفيذ","Manual progress lost")
    try:
        merge_test_review([],{"another#case":"ERP-1811"})
    except ValueError:
        pass
    else:
        raise AssertionError("Duplicate slot accepted")
    print(f"Catalogue {len(cases)} IDs, regression {len(active)} links, restored {len(rel)} links, 576 configurations")

if __name__=="__main__":
    verify(Path(sys.argv[1]))

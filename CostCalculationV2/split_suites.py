"""Partition canonical test contexts exactly once; preserve every parameter and method filter."""
import copy
import json
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent
GROUPS = {
    "01-purchases": "01 — الشراء والتكلفة الأساسية والوحدات",
    "02-sales-returns": "02 — البيع والمرتجعات والرصيد السالب",
    "03-manufacturing": "03 — التصنيع والخامات",
    "04-transfers": "04 — التحويلات والاستلام وسلاسل المخزون",
    "05-opening": "05 — الأرصدة الافتتاحية",
    "06-tax-discount": "06 — الضرائب والخصومات والمصاريف",
    "07-reports-history": "07 — التقارير والتاريخ",
    "08-stocktaking": "08 — الجرد والتسويات",
    "09-controls": "09 — الإعدادات والصلاحيات وسلامة الحفظ",
}

def group(test):
    names = " ".join(c.get("name", "") for c in test.findall(".//class")).lower()
    methods = " ".join(m.get("name", "") for m in test.findall(".//include")).lower()
    if "manufactur" in names or "multicomponent" in names: return "03-manufacturing"
    if "opening" in names or "branchlockprobe" in names: return "05-opening"
    if "transfer" in names or "supplychain" in names or "transfer" in methods: return "04-transfers"
    if "stocktaking" in names or "count" in names or "inventorylifecycle" in names: return "08-stocktaking"
    if any(w in names for w in ["tax", "discount", "expenses"]): return "06-tax-discount"
    if "report" in names or "historicalcostread" in names: return "07-reports-history"
    if any(w in names for w in ["branch", "closedperiod", "restricted", "interrupted", "duplicate", "quantitylimits", "nativereopen"]): return "09-controls"
    if any(w in names for w in ["negative", "outward", "sales", "datebehavior", "confirmeddeletion"]): return "02-sales-returns"
    return "01-purchases"

def build():
    original = ET.parse(ROOT / "cost-stock-v2-testng.xml").getroot()
    groups = {key: [] for key in GROUPS}
    for test in original.findall("test"): groups[group(test)].append(test)
    catalog = json.loads((ROOT / "catalog.json").read_text(encoding="utf-8-sig"))
    full = catalog["entries"][0]
    full["studioHidden"] = True
    entries = [full]
    (ROOT / "suites").mkdir(exist_ok=True)
    for key, tests in groups.items():
        if not tests: raise AssertionError("Empty cost group: " + key)
        suite = ET.Element("suite", {**original.attrib, "name": GROUPS[key]})
        for child in original:
            if child.tag != "test": suite.append(copy.deepcopy(child))
        for test in tests: suite.append(copy.deepcopy(test))
        ET.indent(suite, space="  ")
        path = "CostCalculationV2/suites/" + key + "-testng.xml"
        (ROOT.parent / path).write_text('<?xml version="1.0" encoding="UTF-8"?>\n<!DOCTYPE suite SYSTEM "https://testng.org/testng-1.0.dtd">\n' + ET.tostring(suite, encoding="unicode") + "\n", encoding="utf-8")
        methods = sorted({c.get("name")+"#"+m.get("name") for t in tests for c in t.findall(".//class") for m in c.findall("methods/include")})
        entries.append(dict(path=path,label=GROUPS[key],module="التكلفة والمخزون",kind="حزمة تكلفة",activities=[],count=len(methods),methods=methods,
                            examples=[f"{len(tests)} سياق اختبار؛ تشغيل متسلسل في مساحة مستقلة."]))
    flat = [t.get("name") for ts in groups.values() for t in ts]
    if len(flat) != len(set(flat)) or set(flat) != {t.get("name") for t in original.findall("test")}:
        raise AssertionError("Missing or repeated cost contexts")
    catalog["entries"] = entries
    (ROOT / "catalog.json").write_text(json.dumps(catalog,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(dict(files=len(groups),contexts=len(flat),preserved=True)))

if __name__ == "__main__": build()

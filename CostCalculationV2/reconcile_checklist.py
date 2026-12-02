"""Update the existing results register from the approved checklist and saved business evidence."""
from collections import Counter
from hashlib import sha256
import json
from pathlib import Path
import re
import sys
import subprocess
from xml.etree import ElementTree

from pypdf import PdfReader

ROOT = Path(__file__).resolve().parent
EVIDENCE = ROOT / "evidence"


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def checklist(pdf):
    reader = PdfReader(pdf)
    rows = {}
    for page_number, page in enumerate(reader.pages, 1):
        chunks = []
        page.extract_text(visitor_text=lambda text, *_: chunks.append(text.strip()) if text.strip() else None)
        for index, case_id in enumerate(chunks):
            if not re.fullmatch(r"CV2-\d{3}", case_id):
                continue
            end = next(i for i in range(index + 1, len(chunks)) if re.fullmatch(r"P[0-3]", chunks[i]))
            title = " ".join(chunks[index + 1:end - 2])
            section, category, priority = chunks[end - 2:end + 1]
            assert title and case_id not in rows
            rows[case_id] = dict(id=case_id, title=title, section=section, category=category,
                                 priority=priority, page=page_number, status="Not Executed")
    expected = {f"CV2-{i:03}" for i in range(1, 249)}
    assert set(rows) == expected == set(reader.get_fields())
    return rows


def reconcile(pdf):
    data = read(ROOT / "results.json")
    rows = checklist(pdf)
    def bind(method, ids):
        for number in ids:
            case = rows[f"CV2-{number:03}"]
            case.setdefault("suiteMethods", [])
            if method not in case["suiteMethods"]:
                case["suiteMethods"].append(method)

    def record(number, path, status="Partial"):
        row = rows[f"CV2-{number:03}"]
        if not path.is_file():
            return
        sources = row.setdefault("evidence", [])
        ref = path.relative_to(ROOT).as_posix()
        if ref not in sources:
            sources.append(ref)
        if row["status"] != "Failed":
            row["status"] = status

    purchase_method = "Purches.CostV2PurchaseLifecycle.createEditItemsDatesAndDelete"
    inventory_method = "StoreTest.CostV2InventoryLifecycle.costAndStockLifecycle"
    count_method = "StoreTest.CostV2InventoryLifecycle.countAndReconcile"
    opening_method = "Purches.CostV2OpeningBalanceLifecycle.itemMasterOpeningThenTransactions"
    bind(purchase_method,[1,2,5,6,7,8,9,10,69,70,79,80,82,149,160,162,165,167,170,172])
    bind(inventory_method,[12,13,14,15,17,20,21,31,48,106,107])
    bind(count_method,[24,25,26,27,119])
    bind("StoreTest.CostV2InventoryLifecycle.transferToDifferentCostWarehouse",[32])
    bind("Purches.CostV2SupplyChainTest.purchaseTransferAndSale",[54])
    bind("StoreTest.CostV2InventoryLifecycle.manufactureFromDistinctComponentCosts",[18])
    bind("Purches.CostV2RemainingCasesTest.editSaleQuantityPriceDatesAndDelete",[38,39,40,41,89,90])
    bind("Purches.CostV2RemainingCasesTest.latestPurchaseQuantityPriceAndLines",[3,4,68,71,72,73])
    bind("Purches.CostV2RemainingCasesTest.chainedTransfersReturnAndReverse",[35,58])
    bind("Purches.CostV2RemainingCasesTest.rejectedPurchaseInputsPreserveCostAndStock",[205,206,207,218,220,64,193])
    bind("Purches.CostV2RemainingCasesTest.returnQuantityCumulativeFullAndDeletion",[45,46,98,99])
    bind("Purches.CostV2RemainingCasesTest.fractionalAndFreePurchase",[75,208])
    bind(opening_method,[11,37,63,66,152,153,202,*range(234,249)])
    bind("Purches.CostV2PurchaseSmoke.purchaseThenSaleHasExpectedCostAndBalance",[37])
    bind("Purches.CostV2PurchaseSmoke.purchaseSaleAndReturnUseTodayCost",[43,44])
    bind("CostCalculationV2.BranchLockProbe.lockedFieldsSurviveNativeListReturn",[154])
    files = set()
    compared = set()
    for path in EVIDENCE.glob("remaining-*/result.json"):
        result=read(path)
        files.add(path)
        for step in result.get("steps",[]):
            ids=step.get("caseIds",[])
            if not ids:continue
            compared.add(path)
            for case_id in ids:
                record(int(case_id.removeprefix("CV2-")),path,"Blocked" if step.get("status")=="Blocked"
                       else "Failed" if step.get("numericalStatus")=="Mismatch" else "Partial")

    for path in EVIDENCE.glob("purchase-lifecycle-*/result.json"):
        result = read(path)
        if result.get("caseId") != "COST-V2-PUR-LIFECYCLE-001":
            continue
        files.add(path)
        steps = result.get("steps", [])
        direct = result.get("direct")
        transactions = result.get("transactions", [])
        if transactions and any(s.get("phase") == "create-first" for s in steps):
            compared.add(path)
        for step in steps:
            phase = step.get("phase")
            ids = {"create-first":[1] if direct else [80], "create-second":[2] if direct else [80],
                   "edit-older-price":[69], "replace-items-removed":[10], "replace-items-added-b":[10,70],
                   "replace-items-added-c":[10,70], "date-old-to-today":[7],
                   "delete-older-a":[6,79], "delete-older-b":[6],
                   "delete-latest-a":[5,79], "delete-latest-b":[5,79],
                   "after-partial-receipt":[8,9,82], "after-indirect-purchase":[80]}.get(phase, [])
            # A direct cost-history case cannot be qualified by a non-stock-affecting invoice.
            if not direct and phase not in {"create-first","create-second","replace-items-removed",
                                            "replace-items-added-b","replace-items-added-c",
                                            "after-indirect-purchase","after-partial-receipt"}:
                ids = []
            mismatch = bool(step.get("costDifference") or step.get("quantityDifference"))
            for number in ids:
                record(number,path,"Failed" if mismatch else "Partial")
        if transactions and steps and steps[0].get("phase")=="before":
            record(149,path)
        for txn_index, case_phase in [(1,"create-second"),(-1,"delete-latest-b")]:
            if not transactions or (txn_index==1 and len(transactions)<2):
                continue
            txn=transactions[txn_index].get("stored",{})
            if not txn.get("totalTaxes",0) or not direct:
                continue
            step=next((s for s in steps if s.get("phase")==case_phase),None)
            if step is not None:
                ids={"NetBased":(160,162),"ItemBased":(165,167),"PriceIncluded":(170,172)}
                number=ids[result["taxPolicy"]][0 if txn_index==1 else 1]
                record(number,path,"Failed" if step.get("costDifference") or step.get("quantityDifference") else "Partial")

    for path in EVIDENCE.glob("inventory-lifecycle-*/*/result.json"):
        result=read(path)
        files.add(path)
        for step in result.get("steps",[]):
            phase=step.get("phase")
            if phase in ("before", None): continue
            compared.add(path)
            ids={"ADDITION":{"create":[12],"update-price":[13],"update-quantity":[14],"delete":[15]},
                 "MANUFACTURING":{"create":[17,106],"update-quantity":[20,107],"delete":[21]},
                 "TRANSFER":{"create-destination":[31]},
                 "EXCHANGE":{"delete":[48]}}.get(result.get("movement"),{}).get(phase,[])
            for number in ids:
                record(number,path,"Failed" if step.get("costDifference") or step.get("quantityDifference") else "Partial")

    for path in EVIDENCE.glob("inventory-lifecycle-*/multi-component-manufacturing/result.json"):
        result=read(path)
        files.add(path)
        if any(s.get("phase")=="create-product" for s in result.get("steps",[])):
            compared.add(path)
            record(18,path,"Failed" if result.get("differences") else "Partial")

    for path in EVIDENCE.glob("inventory-lifecycle-*/stocktaking-*/stocktaking-result.json"):
        result=read(path)
        files.add(path)
        if result.get("failureType") and any(s.get("phase")=="after-draft" for s in result.get("steps",[])):
            record({"SURPLUS":24,"SHORTAGE":25,"MATCH":26,"MIXED":27}[result["count"]],path,"Blocked")
        if any(s.get("phase")=="after-close" for s in result.get("steps",[])):
            compared.add(path)
            for number in [{"SURPLUS":24,"SHORTAGE":25,"MATCH":26,"MIXED":27}[result["count"]],119]:
                record(number,path,"Failed" if result.get("differences") else "Partial")

    for path in EVIDENCE.glob("inventory-lifecycle-*/transfer-*/transfer-result.json"):
        result=read(path)
        files.add(path)
        steps=result.get("steps",[])
        after=[s for s in steps if s.get("phase")=="after-decision"]
        if len(after)==2:
            compared.add(path)
            number=32 if result.get("decision")=="Accepted" else 33
            record(number,path,
                   "Failed" if result.get("differences") else "Partial")
            rows[f"CV2-{number:03}"].setdefault("configurations",[]).append(dict(
                costPolicy=result.get("costPolicy"),
                numericalStatus="Failed" if result.get("differences") else "Matched scoped checkpoints",
                cleanup=result.get("cleanup","Pending"),evidence=path.relative_to(ROOT).as_posix()))
            if result.get("requiresDecision") and result.get("decision")=="Accepted" and "decisionQuantity" in result:
                from decimal import Decimal
                record(34,path,"Failed" if Decimal(str(result["decisionQuantity"]))!=Decimal(100) else "Partial")
        if len([s for s in steps if s.get("phase")=="repeat-acceptance"])==2:
            record(36,path,"Failed" if result.get("differences") else "Partial")

    for path in EVIDENCE.glob("supply-chain-*/result.json"):
        result=read(path)
        files.add(path)
        if any(s.get("phase")=="chain-after-transfer-destination" for s in result.get("steps",[])):
            compared.add(path)
            record(54,path,"Failed" if result.get("differences") else "Partial")
            rows["CV2-054"].setdefault("configurations",[]).append(dict(
                costPolicy=result.get("costPolicy"),
                numericalStatus="Failed" if result.get("differences") else "Partial checkpoints",
                compoundSale=result.get("compoundSale"),cleanup=result.get("cleanup","Pending"),
                evidence=path.relative_to(ROOT).as_posix()))

    for case in data["cases"]:
        if case.get("group") != "Opening Balance & Cost Initialization":continue
        n=int(case["id"].split("-")[-1])
        refs=[case.get("evidence")]+[e.get("evidence") for e in case.get("executions",[])]
        for ref in refs:
            if not isinstance(ref,str):continue
            path=ROOT / ref.removeprefix("CostCalculationV2/")
            if path.is_file():
                record(233+n,path,"Failed" if case["status"]=="Failed – Product Bug" else "Partial")

    for path in EVIDENCE.glob("opening-master-*/result.json"):
        result=read(path)
        files.add(path)
        steps=result.get("steps",[])
        if any(s.get("phase","").startswith("after-") for s in steps): compared.add(path)
        for s in steps:
            phase=s.get("phase")
            if phase=="after-opening":
                if result.get("openingVoucher"):record(11,path,"Failed" if s.get("actualUnitCost")!=s.get("expectedUnitCost") and "actualUnitCost" in s and "expectedUnitCost" in s else "Partial")
                if result.get("openingSaves"):record(153,path)
        if result.get("actualCOGS") is not None and result.get("expectedCOGS") is not None:
            record(37,path,"Failed" if result["actualCOGS"]!=result["expectedCOGS"] else "Partial")
        if result.get("scenario")=="uom" and (path.parent/"opening-unit-normalization.json").is_file():record(66,path,"Failed" if result.get("differences") else "Partial")
        if result.get("scenario")=="master" and result.get("valuationRequestedFilters") and "صف" in result.get("failureDetail",""):record(63,path,"Failed")
        if result.get("secondaryValuation") or (path.parent/"secondary-valuation/valuation-report-cells.json").is_file():record(202,path,"Failed" if any("valuation" in x.lower() for x in result.get("differences",[])) else "Partial")
        if any(g.get("caseId")=="COST-V2-OPEN-04" and g.get("unchanged") for g in result.get("masterGuardOperations",[])):record(152,path)

    smoke=set(EVIDENCE.glob("attempt-*/result.json"))|set(EVIDENCE.glob("e2e*/result.json"))
    smoke.update(p for p in (EVIDENCE/"purchase-smoke/result.json",) if p.is_file())
    for path in smoke:
        result=read(path)
        files.add(path)
        if result.get("actualBalance") is not None:compared.add(path)
        if result.get("actualReturnUnitCost") is not None and result.get("expectedReturnUnitCost") is not None:
            number=44 if "FREE" in result.get("caseId","") else 43
            record(number,path,"Failed" if result["actualReturnUnitCost"]!=result["expectedReturnUnitCost"] else "Partial")
    for path in EVIDENCE.glob("branch-lock*/result.json"):
        files.add(path)
        result=read(path)
        if "NATIVE" in result.get("caseId","") and result.get("observations"):record(154,path)

    summary=dict(baseCases=len(rows),sections=len(set(r["section"] for r in rows.values())),
                 withIdentifiedSuiteMethod=sum("suiteMethods" in r for r in rows.values()),
                 byStatus=dict(Counter(r["status"] for r in rows.values())),
                 distinctSavedResultFiles=len(files),withPostMovementNumericalEvidence=len(compared))
    data["baseChecklist"]=dict(source=pdf.name,sha256=sha256(pdf.read_bytes()).hexdigest(),
        counts=summary,rule="Each approved PDF ID counted once. Partial denotes observed checkpoints with remaining criteria or configurations. Saved result files include setup failures and retries; they are not distinct base cases or passes.",
        cases=sorted(rows.values(),key=lambda r:r["id"]))
    totals=data["executionTotals"]
    if "historicalAtFirstCheckpoint" not in totals:
        data["executionTotals"]={"historicalAtFirstCheckpoint":totals}
    data["executionTotals"].update(summary)
    studio_dirs=[p for p in (ROOT.parent/"target/react-studio-runs",
                            ROOT.parent/"target/cost-v2-workspace/runs") if p.is_dir()]
    found=subprocess.run(["rg","-l","--fixed-strings","--glob","request.json",
                          "suites/features/cost-stock-v2-testng.xml",*[str(p) for p in studio_dirs]],
                         capture_output=True,text=True,check=False) if studio_dirs else subprocess.CompletedProcess([],1,stdout="")
    if found.returncode not in (0,1):raise RuntimeError("Unable to enumerate local Cost V2 runs")
    completed={}
    for request in found.stdout.splitlines():
        run=Path(request).parent
        xml=run/"testng/testng-results.xml"
        if not xml.is_file():continue
        root=ElementTree.parse(xml).getroot()
        outcomes=Counter(m.get("status") for m in root.findall(".//test-method") if m.get("is-config")!="true")
        completed[run.name]=dict(outcomes)
    totals=Counter()
    for outcome in completed.values():totals.update(outcome)
    data["executionTotals"]["studioRawByRun"]=completed
    data["executionTotals"]["studioRawInvocationTotals"]=dict(totals)
    data.setdefault("localContractsTotal",dict(latestScopedUnion=60,failed=0,skipped=0,evidence="evidence/stocktaking-opening-local-checks.log"))
    if current:=data.get("continuation20261202",{}).get("currentLocalVerification"):
        data["localContractsTotal"]["currentContinuation"]=current
    (ROOT/"results.json").write_text(json.dumps(data,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
    print(json.dumps(summary))


if __name__ == "__main__":
    reconcile(Path(sys.argv[1]))

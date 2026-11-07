"""Read cleanup timing evidence without accessing ERP or modifying recovery files."""
import argparse
import collections
import datetime as dt
import json
from pathlib import Path


def summarize(rows):
    groups = collections.defaultdict(lambda: {"records": 0, "milliseconds": 0, "failed": 0})
    phases = collections.Counter()
    calls = collections.Counter()
    intervals = []
    detailed = 0
    for row in rows:
        group = groups[row["endpoint"]]
        group["records"] += 1
        group["milliseconds"] += row["milliseconds"]
        group["failed"] += not row["removed"]
        phases.update(row.get("phaseMilliseconds", {}))
        calls.update(row.get("calls", {}))
        detailed += "phaseMilliseconds" in row
        if row.get("startedAt") and row.get("finishedAt"):
            intervals.append(tuple(dt.datetime.fromisoformat(row[key].replace("Z", "+00:00"))
                                   for key in ("startedAt", "finishedAt")))
    occupied = 0.0
    end = None
    for start, finish in sorted(intervals):
        occupied += max(0.0, (finish - max(start, end or start)).total_seconds())
        end = max(end or finish, finish)
    return {
        "records": len(rows), "detailedRecords": detailed,
        "legacyRecordsWithoutPhaseBreakdown": len(rows) - detailed,
        "summedRecordSeconds": round(sum(r["milliseconds"] for r in rows) / 1000, 3),
        "measuredCleanupOccupiedSeconds": round(occupied, 3) if intervals else None,
        "phaseSeconds": {k: round(v / 1000, 3) for k, v in phases.items()},
        "calls": dict(calls),
        "groups": [{"endpoint": key, **value} for key, value in
                   sorted(groups.items(), key=lambda entry: entry[1]["milliseconds"], reverse=True)],
        "limits": ["Dispatch timing includes application client, network and server; it is not server-only time.",
                   "Dispatch and WebDriver overhead are subsets of API phases; do not add them twice.",
                   "Occupied seconds cover timestamped record intervals only, not final branch cleanup or gaps.",
                   "Legacy records cannot separate request, guard and journal time retrospectively."],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("journal", type=Path, help="cleanup-record-times.jsonl evidence file")
    args = parser.parse_args()
    rows = [json.loads(line) for line in args.journal.read_text(encoding="utf-8").splitlines() if line.strip()]
    print(json.dumps(summarize(rows), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()

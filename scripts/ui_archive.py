"""Offline Selenium checkpoint comparison. No browser or network access."""
import argparse
import hashlib
import html
import itertools
import json
from collections import defaultdict
from pathlib import Path

ROOT = Path(".ui-archive")
AXES = "environment activity branch inventory discount tax permissions version".split()
IDENTITY = "tag type name role testId ariaLabel placeholder controlLabel label scope dialog field column widget periodOption listPage".split()
FLAGS = "visible disabled readonly required expanded checked rowCount keyedRows".split()


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def preserve():
    for path in Path("target/ui/archive").glob("*/*.json"):
        if path.parent.name == "reports":
            continue
        dest = ROOT / path.parent.name / path.name
        dest.parent.mkdir(parents=True, exist_ok=True)
        status = path.parent / "run/round-completion.json"
        for src, target in [(path, dest), (status, dest.parent / "run" / status.name)]:
            if not src.exists():
                continue
            if target.exists():
                if target.read_bytes() != src.read_bytes():
                    raise ValueError(f"Conflicting archived evidence: {target}")
                continue
            target.parent.mkdir(parents=True, exist_ok=True)
            read(src)
            with target.open("xb") as stream:
                stream.write(src.read_bytes())


def signature(element, keys):
    return tuple(element.get(k) for k in keys)


def index(snapshot):
    return {e["css"]: e for e in snapshot["elements"] if e["unique"] and e["count"] == 1}


def buttons(data):
    result = defaultdict(list)
    for e in data["elements"]:
        if e["tag"] == "button" and e["visible"] and e.get("label"):
            result[e["label"]].append(e)
    return {label: dict(css=items[0]["css"], strategy=items[0]["strategy"],
                        unique=items[0]["unique"], disabled=items[0]["disabled"])
            for label, items in result.items() if len(items) == 1}


def compare(a, b):
    left, right = index(a), index(b)
    both = left.keys() & right.keys()
    same = {k for k in both if signature(left[k], IDENTITY) == signature(right[k], IDENTITY)}
    anchored = {k for k in same if all(d[k]["strategy"] != "position" for d in (left, right))}
    enabled = {k for k in anchored if left[k]["tag"] in {"input", "button", "textarea", "select", "a"}
               and all(e.get("visible") and not e.get("disabled") and not e.get("readonly")
                       for e in (left[k], right[k]))}
    return dict(screen=a["screen"], state=a["state"], otherState=b["state"],
                sessions=[a["session"], b["session"]],
                axes={k: [a[k], b[k]] for k in AXES if a[k] != b[k]},
                removed=sorted(left.keys() - right.keys()), added=sorted(right.keys() - left.keys()),
                changedIdentity=sorted(both - same), stableAnchored=sorted(anchored),
                enabledInBoth=sorted(enabled),
                positionalMatches=sorted(same - anchored),
                changedState=sorted(k for k in same if signature(left[k], FLAGS) != signature(right[k], FLAGS)))


def lifecycle(group):
    by_state = [index(d) for d in group]
    all_css = set.union(*(set(items) for items in by_state))
    constant = set.intersection(*(set(items) for items in by_state))
    unchanged = {k for k in constant if len({
        signature(items[k], IDENTITY + FLAGS) for items in by_state
    }) == 1}
    return dict(session=group[0]["session"], screen=group[0]["screen"],
                states=[d["state"] for d in group],
                unchanged=sorted(unchanged), dynamic=sorted(all_css - unchanged))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("sessions", nargs="*")
    args = parser.parse_args()
    preserve()
    files = sorted(p for p in ROOT.glob("*/*.json") if p.parent.name != "reports"
                   and (not args.sessions or p.parent.name in args.sessions))
    digest = hashlib.sha256(Path(__file__).read_bytes())
    summaries, pairs = [], []
    states, runs = defaultdict(list), defaultdict(list)
    for path in files:
        digest.update(path.read_bytes())
        data = read(path)
        data.setdefault("environment", "Cloud" if data["screen"].startswith("posting") else "unknown")
        completion = path.parent / "run/round-completion.json"
        status = read(completion) if completion.exists() else {}
        digest.update(json.dumps(status).encode())
        elements = data["elements"]
        summaries.append({**{k: v for k, v in data.items() if k != "elements"},
                          "total": len(elements), "unique": len(index(data)), "buttons": buttons(data),
                          "dynamicHints": sum(e["dynamicHint"] for e in elements),
                          "cleaned": status.get("cleaned"), "exit": status.get("exitCode"),
                          "raw": "../" + path.parent.name + "/" + path.name})
        states[data["screen"], data["state"]].append(data)
        runs[data["screen"], data["session"]].append(data)
    if not summaries:
        raise SystemExit("No archived checkpoints")
    out = ROOT / "reports" / digest.hexdigest()[:16]
    if all(out.with_suffix(ext).exists() for ext in [".html", ".json"]):
        print("Reused", out)
        return
    for group in states.values():
        for a, b in itertools.combinations(sorted(group, key=lambda d: d["time"]), 2):
            if a["session"] != b["session"]:
                pairs.append(compare(a, b))
    for group in runs.values():
        ordered = sorted(group, key=lambda d: d["time"])
        for a, b in itertools.pairwise(ordered):
            pairs.append(compare(a, b))
    out.parent.mkdir(exist_ok=True)
    report = dict(captures=sorted(summaries, key=lambda d: d["time"]), comparisons=pairs,
                  lifecycle=[lifecycle(sorted(g, key=lambda d: d["time"]))
                             for g in runs.values() if len(g) > 1])
    out.with_suffix(".json").write_text(json.dumps(report, ensure_ascii=False), encoding="utf8")
    page = ['''<!doctype html><meta charset=utf-8><title>Selenium UI archive</title>
    <style>body{font:15px system-ui;margin:3%;color:#193449}td,th{padding:8px;text-align:left;border-bottom:1px solid #ddd}
    th{background:#def}pre{white-space:pre-wrap;overflow-wrap:anywhere}summary{cursor:pointer;padding:6px}</style>
    <h1>Selenium UI archive</h1><p>Role and version are operator labels. Dynamic hints are heuristic.
    Compare transitions below for observed changes. Positional matches require review.</p><table>
    <tr><th>Session / raw JSON<th>Screen · state<th>Context<th>Total<th>Unique<th>Dynamic hints<th>Exit<th>Cleaned''']
    esc = lambda x: html.escape(str(x))
    for s in report["captures"]:
        context = " · ".join(f"{k}={s[k]}" for k in AXES)
        page.append(f'<tr><td><a href="{esc(s["raw"])}">{esc(s["session"][:8])}</a>'
                    f'<td>{esc(s["screen"])} · {esc(s["state"])}<td>{esc(context)}'
                    + "".join("<td>" + esc(s[k]) for k in ("total","unique","dynamicHints","exit","cleaned")))
    page.append("</table><h2>Visible buttons with distinct labels</h2>")
    for s in report["captures"]:
        page.append(f'<details><summary>{esc(s["session"][:8])} · {esc(s["state"])} · '
                    + esc(" / ".join(s["buttons"])) + "</summary><pre>"
                    + esc(json.dumps(s["buttons"], ensure_ascii=False, indent=2)) + "</pre></details>")
    page.append("<h2>Observed across states</h2><p>Presence, identity and control flags by CSS. "
                "Text outside captured labels and field values are excluded.</p>")
    for item in report["lifecycle"]:
        page.append(f'<details><summary>{esc(item["screen"])} · {esc(item["session"][:8])} · '
                    f'{len(item["unchanged"])} unchanged · {len(item["dynamic"])} dynamic</summary>'
                    + "<pre>" + esc(json.dumps(item, ensure_ascii=False, indent=2)) + "</pre></details>")
    page.append("<h2>Session comparisons and transitions</h2>")
    for p in pairs:
        title = " → ".join(f"{sid[:8]} {state}" for sid, state in zip(p["sessions"], [p["state"], p["otherState"]]))
        counts = " · ".join(f"{k} {len(v)}" for k,v in p.items() if isinstance(v,list) and k != "sessions")
        page.append(f"<details><summary>{esc(title)} | {counts}</summary><pre>"
                    + esc(json.dumps(p, ensure_ascii=False, indent=2)) + "</pre></details>")
    out.with_suffix(".html").write_text("\n".join(page), encoding="utf8")
    print(out, len(summaries), len(pairs))


if __name__ == "__main__":
    main()

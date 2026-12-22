"""Re-evaluate locator identity across three or more independent UI scan folders."""
from collections import Counter
import json
from pathlib import Path
import sys


def fingerprint(e):
    fields = ("tag", "role", "type", "name", "placeholder", "label",
              "controlLabel", "testId", "ariaLabel", "field", "column", "widget", "scope", "dialog", "periodOption")
    return tuple(e.get(k) for k in fields)


def states(screen):
    for name in ("settled", "dialog", "afterEscape", "dashboardLate"):
        if name in screen:
            yield name, screen[name]
    for probe in screen["probes"]:
        for phase in ("opened", "escaped"):
            if phase in probe:
                yield f"box-{probe['index']}-{phase}", probe[phase]


def index_session(folder):
    items = {}
    events = {}
    for path in sorted(folder.glob("*.json")):
        screen = json.loads(path.read_text(encoding="utf8"))
        route = screen["route"]
        if route in events:
            raise ValueError("Duplicate route")
        events[route] = screen["utc"]
        for state, rows in states(screen):
            descriptions = Counter(map(fingerprint, rows))
            for e in rows:
                key = route, state, e["css"]
                if key in items or not e["unique"] or e["count"] != 1:
                    raise ValueError(f"Invalid locator at {route} {state}")
                sig = fingerprint(e)
                items[key] = (sig, descriptions[sig], e["visible"], e["strategy"],
                              not e.get("disabled") and not e.get("readonly"))
    if len(events) != 10:
        raise ValueError("Incomplete sales scan")
    return items, events


def compare(folders):
    if len(set(d.resolve() for d in folders)) != len(folders) or len(folders) < 3:
        raise ValueError("Supply at least three distinct sessions")
    sessions, events = zip(*(index_session(d) for d in folders))
    routes = set(events[0])
    if any(set(e) != routes for e in events):
        raise ValueError("Route sets differ")
    for route in routes:
        if len({e[route] for e in events}) != len(events):
            raise ValueError("Duplicate capture")
    counts = {r: Counter() for r in sorted(routes)}
    controls = []
    for key in sorted(set().union(*sessions)):
        route, state, css = key
        rows = [s.get(key) for s in sessions]
        if None in rows:
            status = "absent"
        elif len({r[0] for r in rows}) > 1:
            status = "changed"
        elif not any(rows[0][0][3:11]) or any(r[1] != 1 for r in rows):
            status = "ambiguous"
        elif not all(r[2] for r in rows):
            status = "notAlwaysVisible"
        elif not all(r[4] for r in rows):
            status = "disabledOrReadonly"
        elif any(r[3] == "position" for r in rows):
            status = "positional"
        elif rows[0][0][0] not in ("input", "textarea", "button", "select", "a"):
            status = "other"
        else:
            status = "verified"
            controls.append(dict(route=route, state=state, css=css, strategy=rows[0][3],
                                 signature=rows[0][0], sessions=[p.name for p in folders]))
        counts[route][status] += 1
    return dict(summary=counts, controls=controls, captures=events)


if __name__ == "__main__":
    data = compare([Path(p) for p in sys.argv[1:]])
    out = Path("outputs/ui-sales")
    out.mkdir(parents=True, exist_ok=True)
    (out/"locator-audit.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf8")
    print(len(data["controls"]), len({(e["route"], e["css"]) for e in data["controls"]}))

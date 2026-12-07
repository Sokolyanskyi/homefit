import sqlite3, json

c = sqlite3.connect(r"screens/homefit-check.db")
c.row_factory = sqlite3.Row
pid = c.execute("select max(id) from programs").fetchone()[0]
out = {}
out["programs"] = [dict(r) for r in c.execute("select * from programs where id = ?", (pid,))]
out["program_days"] = [dict(r) for r in c.execute("select * from program_days where programId = ?", (pid,))]
day_ids = [r["id"] for r in out["program_days"]]
out["program_exercises"] = []
for did in day_ids:
    for r in c.execute("select pe.*, e.name from program_exercises pe join exercises e on e.id = pe.exerciseId where pe.dayId = ?", (did,)):
        out["program_exercises"].append(dict(r))
with open(r"screens/dbcheck.json", "w", encoding="utf-8") as f:
    json.dump(out, f, ensure_ascii=False, indent=2)
print("written", pid, len(out["program_days"]), len(out["program_exercises"]))

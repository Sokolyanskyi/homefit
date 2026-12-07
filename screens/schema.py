import sqlite3

c = sqlite3.connect(r"screens/homefit-check.db")
for t in ("programs", "program_days", "program_exercises"):
    print(t, c.execute(f"select count(*), max(id) from {t}").fetchone())
for r in c.execute("select id, name, createdAt from programs order by id desc limit 5"):
    print(r)

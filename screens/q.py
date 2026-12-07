import sqlite3
c = sqlite3.connect(r"screens\dev3.db")
performed = c.execute("select distinct e.name from workout_sets s join exercises e on e.id=s.exerciseId where s.done=1 order by e.name").fetchall()
allids = c.execute("select count(*) from exercises").fetchone()[0]
print("всего упражнений в базе:", allids)
print("выполненных уникальных:", len(performed))
for (n,) in performed: print(" -", n)


import sys, re
x = open(sys.argv[1], encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*>', x):
    n = m.group(0)
    t = re.search(r'text="([^"]*)"', n)
    b = re.search(r'bounds="([^"]*)"', n)
    if t and t.group(1) and any(k in t.group(1) for k in ("Отмена", "Завершить", "Подход", "Добавить")):
        print(t.group(1), "|", b.group(1) if b else "-")

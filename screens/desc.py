import sys, re
x = open(sys.argv[1], encoding='utf-8').read()
for m in re.finditer(r'content-desc="([^"]+)"[^>]*bounds="([^"]+)"', x):
    print(m.group(1), "|", m.group(2))

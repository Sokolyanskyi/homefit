import sys, re
p = sys.argv[1]
x = open(p, encoding='utf-8').read()
print("dialog_open:", "тренировку?" in x)
names = re.findall(r'text="([^"]*)"', x)
print([n for n in names if "аверш" in n])

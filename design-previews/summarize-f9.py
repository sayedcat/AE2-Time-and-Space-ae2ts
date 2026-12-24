import ast
from pathlib import Path
bs=[ast.literal_eval(x) for x in Path('build/f9-world-inspection.txt').read_text(encoding='utf-8').splitlines()]
for b in bs:
 text=str(b)
 if any(k in text for k in ('Ae2tsInternal','crafting_system_l9','TimeArray','time_array','crafting_system_19')):
  print(b.get('id'),b.get('x'),b.get('y'),b.get('z'))
  print(text[:18000])

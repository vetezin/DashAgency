import csv
with open('docs/validacao/2026-11-11/matriz-api.csv', encoding='utf-8-sig') as f:
    r = csv.DictReader(f)
    rows = list(r)
    for i, row in enumerate(rows[:30]):
        print(f"{i}: caso={row['caso'][:40]} | modulo={row['modulo']} | metodo={row['metodo_rota'][:60]} | esperado={row['esperado'][:30]} | resultado={row['resultado'][:20]}")
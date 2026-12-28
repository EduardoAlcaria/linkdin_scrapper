import sqlite3, json, sys
sys.stdout.reconfigure(encoding="utf-8")

TARGET_COMPANIES = [
    "Estapar", "INDI Staffing", "UNICRED", "SoftDesign", "Meta", "B3",
    "4DF Connect", "Onnitech", "TOTVS", "SAP", "Dell Technologies",
    "CI&T", "Compass UOL", "TownSq", "Startaideia", "BuscarVagas",
    "Softplan", "Adyen", "BEES", "Bees Brasil", "idwall", "PagBank",
    "Banco PAN", "BTG", "Inter", "Finaya", "MJV", "SYDLE", "SysMap"
]

EXCLUDE = ["SOUTH SYSTEM", "Eldorado", "BairesDev", "INSTITUTO DE PESQUISAS ELDORADO"]

conn = sqlite3.connect("jobs.db")
conn.row_factory = sqlite3.Row
rows = conn.execute(
    "SELECT id, title, company, location, url, posted_date, seniority, description FROM jobs ORDER BY scraped_at DESC"
).fetchall()

results = []
seen_ids = set()

for r in rows:
    d = dict(r)
    loc = d["location"] or ""
    company = d["company"] or ""

    # must be Brazil
    br = any(x in loc for x in ["Brasil", "Brazil", "Porto Alegre", "São Paulo", "Rio Grande do Sul",
                                  "Leopoldo", "Belo Horizonte", "Curitiba", "Florianópolis",
                                  "Blumenau", "Joinville", "Recife", "Brasília", "Campinas",
                                  "Maringá", "Salvador", "Fortaleza", "Maceió", "Assis",
                                  "Barueri", "Osasco", "Taboão", "São José dos Campos",
                                  "Indaiatuba", "Agudos", "Vitória", "Aracaju"])
    if not br:
        continue

    # exclude blacklist
    if any(x.lower() in company.lower() for x in EXCLUDE):
        continue

    # de-dup
    if d["id"] in seen_ids:
        continue
    seen_ids.add(d["id"])

    results.append(d)

print(f"Found {len(results)} BR jobs (no blacklist)")
print()
for r in results:
    print(f"ID: {r['id']}")
    print(f"Title: {r['title']}")
    print(f"Company: {r['company']}")
    print(f"Location: {r['location']}")
    print(f"URL: {r['url']}")
    print(f"Seniority: {r['seniority']}")
    print(f"Posted: {r['posted_date']}")
    print(f"Description (first 800): {(r['description'] or '')[:800]}")
    print("---")

conn.close()

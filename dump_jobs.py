import sqlite3, json, sys
sys.stdout.reconfigure(encoding="utf-8")
conn = sqlite3.connect("jobs.db")
conn.row_factory = sqlite3.Row
rows = conn.execute("SELECT id, title, company, location, url, posted_date, seniority, description FROM jobs ORDER BY scraped_at DESC").fetchall()
data = [dict(r) for r in rows]
print("Total jobs: " + str(len(data)))
for r in data:
    loc = r["location"] or ""
    br_keywords = ["Brasil", "Brazil", "Porto Alegre", "São Paulo", "Sao Paulo", "Curitiba", "Florianópolis", "Belo Horizonte", "Leopoldo", "Eldorado"]
    flag = "[BR]" if any(x in loc for x in br_keywords) else "    "
    print(flag + " | " + r["company"] + " | " + r["title"] + " | " + loc + " | " + str(r["seniority"]))
conn.close()

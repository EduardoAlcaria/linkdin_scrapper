"""Update Fiverr (SixEyes) description in Gupy"""
import json, sys, urllib.request, urllib.error
sys.stdout.reconfigure(encoding="utf-8")

CANDIDATE_ID = 58473316
BASE = "https://private-api.gupy.io"
TOKEN = (
    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"
    ".eyJpZCI6NTg0NzMzMTYsImVtYWlsIjoiZWR1YXJkb2FsY2FyaWFsb3Blc0BnbWFpbC5jb20iLCJjYW5kaWRhdGVBdXRoS2V5Ijp7InRva2VuIjoiY2RpZDo1ODQ3MzMxNjo0ZjkwM2VlNC0wOWJkLTQzNDgtYjk1Mi02N2Y4MmViYTYyNDQifSwiY29tcGFueSI6eyJpZCI6NjY3MH0sImlhdCI6MTc4MTg1NDEzNiwiZXhwIjoxNzgzMTUwMTM2fQ"
    ".FtW02kscwKxoAXw6D25TmeLLXnB5wVoVfObn0yAxizw"
)
EXP_FIVERR = 163631833

def hdrs():
    c = f"gupy_locale=en; last_candidate_auth_subdomain=unicredbr; candidate_secure_token={TOKEN}; candidate_logged_in=true"
    return {"Content-Type": "application/json", "Accept": "application/json", "Cookie": c,
            "Origin": "https://unicredbr.gupy.io", "Referer": "https://unicredbr.gupy.io/",
            "User-Agent": "Mozilla/5.0"}

def api(method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    r = urllib.request.Request(BASE + path, data=data, headers=hdrs(), method=method)
    try:
        with urllib.request.urlopen(r, timeout=15) as resp:
            return json.loads(resp.read())
    except urllib.error.HTTPError as e:
        print(f"FAIL {e.code}: {e.read().decode(errors='replace')[:300]}")
        return None

# GET current experiences
current = api("GET", f"/curriculums/{CANDIDATE_ID}/professional-experiences")
exps = current["professionalExperiences"]

for e in exps:
    print(f"id={e['id']} | {e['companyName']} | {e['role']}")

NEW_DESC_FIVERR = (
    "SixEyes: plataforma de orquestracao e catalogo de conteudo digital com arquitetura multi-servico. "
    "Controller Spring Boot 3.5 coordena agente Python para automacao de pipelines de instalacao async. "
    "Integracao com IGDB API para enriquecimento automatico de metadados. "
    "Cobertura JUnit 5 + Mockito. Deploy GCP Cloud Run via GitHub Actions. "
    "Stack: Java 21, Python, Spring Boot 3.5, PostgreSQL, Docker, GitHub Actions.\n\n"
    "Arise: plataforma de automacao de deploy em Hexagonal Architecture (Ports & Adapters). "
    "Pipelines async via RabbitMQ desacoplam HTTP da execucao, Redis para invalidacao de JWT e cache, "
    "SSE para streaming de logs em tempo real. "
    "Stack: Java 21, Kotlin, Spring Boot 3, PostgreSQL, Docker Compose, Kubernetes, nginx."
)

# Update only Fiverr description, keep everything else as-is
updated = []
for e in exps:
    if e["id"] == EXP_FIVERR:
        e["activitiesPerformed"] = NEW_DESC_FIVERR
        print(f"\nUpdating Fiverr desc...")
    updated.append(e)

result = api("PATCH", f"/curriculums/{CANDIDATE_ID}/professional-experiences",
             {"professionalExperiences": updated})

if result:
    print("OK")
    for e in result["professionalExperiences"]:
        if e["id"] == EXP_FIVERR:
            print(e["activitiesPerformed"][:200])

"""gupy_patch_skills.py — add 12 new skills using UUIDs captured via Playwright"""
import json, sys, urllib.request, urllib.error
sys.stdout.reconfigure(encoding="utf-8")

CANDIDATE_ID = 58473316
BASE = "https://private-api.gupy.io"
TOKEN = (
    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"
    ".eyJpZCI6NTg0NzMzMTYsImVtYWlsIjoiZWR1YXJkb2FsY2FyaWFsb3Blc0BnbWFpbC5jb20iLCJjYW5kaWRhdGVBdXRoS2V5Ijp7InRva2VuIjoiY2RpZDo1ODQ3MzMxNjo0ZjkwM2VlNC0wOWJkLTQzNDgtYjk1Mi02N2Y4MmViYTYyNDQifSwiY29tcGFueSI6eyJpZCI6NjY3MH0sImlhdCI6MTc4MTg1NDEzNiwiZXhwIjoxNzgzMTUwMTM2fQ"
    ".FtW02kscwKxoAXw6D25TmeLLXnB5wVoVfObn0yAxizw"
)

def hdrs():
    c = f"gupy_locale=en; last_candidate_auth_subdomain=unicredbr; candidate_secure_token={TOKEN}; candidate_logged_in=true"
    return {"Content-Type": "application/json", "Accept": "application/json", "Cookie": c,
            "Origin": "https://unicredbr.gupy.io", "Referer": "https://unicredbr.gupy.io/",
            "User-Agent": "Mozilla/5.0"}

NEW_SKILLS = [
    {"externalSkillId": "9de0fc0e-aaf0-48ee-adf9-ab4ce9b2095c", "name": "Docker",          "hasHighlight": True},
    {"externalSkillId": "b80b1ee3-ae3e-4c48-a07b-ff17047e90f9", "name": "Kubernetes",      "hasHighlight": False},
    {"externalSkillId": "00eefa53-bb16-46fc-ad8e-f949232d9dd5", "name": "Terraform",        "hasHighlight": False},
    {"externalSkillId": "e3758677-62a6-4c1c-9a7a-3ef49200bbc0", "name": "Kafka",            "hasHighlight": False},
    {"externalSkillId": "e4178b71-224a-4f2d-85c3-620747e384aa", "name": "PostgreSQL",       "hasHighlight": True},
    {"externalSkillId": "e7569246-7815-4cc0-b0a6-5ceb010c57ec", "name": "MongoDB",          "hasHighlight": False},
    {"externalSkillId": "64059c03-2b63-4f8c-9758-d162ee9da740", "name": "Redis (software)", "hasHighlight": False},
    {"externalSkillId": "e2f1d752-acc2-425b-9e93-f55a8e00dd36", "name": "Kotlin",           "hasHighlight": True},
    {"externalSkillId": "a5be549a-a914-4143-9fc0-e41c3e9b158c", "name": "RabbitMQ",         "hasHighlight": False},
    {"externalSkillId": "d3589bc9-5df8-4a2d-bdd6-7ccf6589034f", "name": "AWS",              "hasHighlight": True},
    {"externalSkillId": "792be348-b816-475d-b2e8-94fcd9f090d4", "name": "JUnit",            "hasHighlight": False},
    {"externalSkillId": "534162e8-4698-4c08-98aa-664f2fccf8fa", "name": "Mockito",          "hasHighlight": False},
]

# GET current
r = urllib.request.Request(f"{BASE}/curriculums/{CANDIDATE_ID}/skills", headers=hdrs())
with urllib.request.urlopen(r, timeout=10) as resp:
    current = json.loads(resp.read())

current_uuids = {s["externalSkillId"] for s in current}
current_names = {s["name"] for s in current}
print(f"Current: {len(current)} skills")

all_skills = list(current)
for s in NEW_SKILLS:
    if s["externalSkillId"] not in current_uuids and s["name"] not in current_names:
        all_skills.append(s)
        print(f"  + {s['name']}")
    else:
        print(f"  skip (exists): {s['name']}")

print(f"Total: {len(all_skills)}")

body = json.dumps({"skills": all_skills}).encode()
req = urllib.request.Request(f"{BASE}/curriculums/{CANDIDATE_ID}/skills",
                              data=body, headers=hdrs(), method="PATCH")
try:
    with urllib.request.urlopen(req, timeout=15) as resp:
        result = json.loads(resp.read())
        print(f"\nOK — {len(result)} skills saved:")
        for s in result:
            print(f"  {s['name']}")
except urllib.error.HTTPError as e:
    print(f"FAIL {e.code}: {e.read().decode(errors='replace')[:500]}")

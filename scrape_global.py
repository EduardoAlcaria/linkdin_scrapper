"""
scrape_global.py — pulls Java remote jobs from multiple sources into jobs.db

Sources:
  - Greenhouse ATS (public API)
  - Ashby ATS (public API)
  - RemoteOK API (free, no auth)
  - We Work Remotely RSS
  - HN Hiring (hnhiring.com API)

Run: python scrape_global.py
"""
import sqlite3, json, re, sys, time, urllib.request, urllib.error, hashlib
import defusedxml.ElementTree as ET
from datetime import datetime, timezone

sys.stdout.reconfigure(encoding="utf-8")

DB_PATH = "jobs.db"

# ── Java/backend filters ────────────────────────────────────────────────────
JAVA_TITLE_RE   = re.compile(r'\bjava\b', re.IGNORECASE)
JAVA_RE         = re.compile(r'\bjava\b', re.IGNORECASE)
BACKEND_RE      = re.compile(r'\b(backend|back-end|spring|microservic\w*|engineer|developer|software)\b', re.IGNORECASE)
NEGATIVE_TITLE  = re.compile(r'\b(javascript|\.net|c#|php|python|golang|ruby|rust|swift|android|ios|fullstack|full.stack|data scientist|machine learning|devops|sre|qa|test)\b', re.IGNORECASE)
REMOTE_RE       = re.compile(r'\b(remote|worldwide|anywhere|global|latam|latin america)\b', re.IGNORECASE)

def strip_html(text):
    return re.sub(r'<[^>]+>', ' ', text or '')

def is_java_backend(title, desc=""):
    if NEGATIVE_TITLE.search(title) and not JAVA_TITLE_RE.search(title):
        return False
    blob = title + "\n" + desc
    return JAVA_RE.search(blob) and BACKEND_RE.search(blob)

def is_remote(location, extra=""):
    return bool(REMOTE_RE.search(location or "")) or bool(REMOTE_RE.search(extra[:300] or ""))

def fetch(url, timeout=12):
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 jobscraper/1.0"})
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return r.read().decode("utf-8", errors="replace")
    except Exception as e:
        print(f"  FETCH ERR {url[:70]}: {e}")
        return None

def fetch_json(url, timeout=12):
    raw = fetch(url, timeout)
    if not raw:
        return None
    try:
        return json.loads(raw)
    except Exception as e:
        print(f"  JSON ERR {url[:70]}: {e}")
        return None

def stable_id(source, raw_id):
    return hashlib.md5(f"{source}:{raw_id}".encode()).hexdigest()[:16]

def today():
    return datetime.now().strftime("%Y-%m-%d")

def upsert(conn, job):
    conn.execute("""
        INSERT INTO jobs (id, title, company, location, url, posted_date,
                          seniority, employment_type, description, keyword_hit, scraped_at)
        VALUES (?,?,?,?,?,?,?,?,?,?,?)
        ON CONFLICT(id) DO UPDATE SET
            title=excluded.title, company=excluded.company, location=excluded.location,
            url=excluded.url, posted_date=excluded.posted_date,
            description=excluded.description, scraped_at=excluded.scraped_at
    """, (
        job["id"], job["title"], job["company"], job["location"], job["url"],
        job.get("posted_date", today()), job.get("seniority", ""),
        job.get("employment_type", "Full-time"), job.get("description", "")[:4000],
        job.get("source", "global-scrape"),
        datetime.now(timezone.utc).isoformat()
    ))

# ── Greenhouse ──────────────────────────────────────────────────────────────
GREENHOUSE_SLUGS = [
    # Known working slugs
    ("Stripe",           "stripe"),
    ("Twilio",           "twilio"),
    ("MongoDB",          "mongodb"),
    ("Datadog",          "datadoghq"),
    ("HubSpot",          "hubspot"),
    ("New Relic",        "newrelic"),
    ("Elastic",          "elastic"),
    ("Amplitude",        "amplitude"),
    ("Intercom",         "intercom"),
    ("Brex",             "brex"),
    # LATAM-friendly known names
    ("Clara",            "clara"),         # LATAM fintech, Java/Spring
    ("Teravision",       "teravision"),     # LATAM dev shop, Kotlin/Java
    ("Encora",           "encora10"),       # global software firm
    ("Instabase",        "instabase"),
    ("Navan",            "navan"),
    ("Camunda",          "camunda"),        # Java BPM — well-known enterprise
    ("Celonis",          "celonis"),        # process mining, Java
    ("Personio",         "personio"),
    ("Contentful",       "contentful"),
    ("Typeform",         "typeform"),
    ("Lovelytics",       "lovelytics"),
    ("Deliveroo",        "deliveroo"),
    ("Tide",             "tide"),
    ("Paysend",          "paysend"),
    ("BankingCircle",    "bankingcircle"),
    ("Nava PBC",         "navapbc"),
]

def scrape_greenhouse(conn):
    saved = 0
    for display, slug in GREENHOUSE_SLUGS:
        url = f"https://boards-api.greenhouse.io/v1/boards/{slug}/jobs?content=true"
        data = fetch_json(url)
        if not data or "jobs" not in data:
            continue
        for j in data.get("jobs", []):
            title = j.get("title", "")
            desc  = strip_html(j.get("content", ""))
            loc   = j.get("location", {}).get("name", "")
            if not is_java_backend(title, desc):
                continue
            if not is_remote(loc, desc):
                continue
            job_id  = stable_id("greenhouse", str(j["id"]))
            updated = j.get("updated_at", "")[:10] or today()
            upsert(conn, {
                "id": job_id, "title": title, "company": display,
                "location": loc or "Remote", "url": j.get("absolute_url", ""),
                "posted_date": updated, "description": desc, "source": "greenhouse",
            })
            saved += 1
            print(f"  + {display} | {title} | {loc or 'Remote'}")
        time.sleep(0.25)
    return saved

# ── Ashby (Linear, Vercel, Notion, Supabase, Grafana etc.) ─────────────────
ASHBY_SLUGS = [
    ("Grafana Labs",     "grafanalabs"),
    ("Vercel",           "vercel"),
    ("Linear",           "linear"),
    ("Notion",           "notion"),
    ("Supabase",         "supabase"),
    ("1Password",        "1password"),
    ("Miro",             "miro"),
    ("Deel",             "deel"),
    ("Mercury",          "mercury"),
    ("Weights & Biases", "wandb"),
    ("Cerbos",           "cerbos"),
    ("Stytch",           "stytch"),
    ("Duffel",           "duffel"),
    ("Oscilar",          "oscilar"),   # mentioned in HN hiring for Java Brazil/NA
]

def scrape_ashby(conn):
    saved = 0
    for display, slug in ASHBY_SLUGS:
        url = f"https://jobs.ashbyhq.com/api/non-user-graphql?op=ApiJobBoardWithTeams"
        payload = json.dumps({
            "operationName": "ApiJobBoardWithTeams",
            "variables": {"organizationHostedJobsPageName": slug},
            "query": "query ApiJobBoardWithTeams($organizationHostedJobsPageName: String!) { jobBoard: jobBoardWithTeams(organizationHostedJobsPageName: $organizationHostedJobsPageName) { jobPostings { id title locationName isRemote employmentType descriptionHtml publishedDate } } }"
        }).encode()
        try:
            req = urllib.request.Request(
                url, data=payload,
                headers={"Content-Type": "application/json", "User-Agent": "Mozilla/5.0"}
            )
            with urllib.request.urlopen(req, timeout=12) as r:
                data = json.loads(r.read())
        except Exception as e:
            print(f"  ASHBY ERR {display}: {e}")
            continue
        postings = (data.get("data") or {}).get("jobBoard") or {}
        for j in (postings.get("jobPostings") or []):
            title   = j.get("title", "")
            desc    = strip_html(j.get("descriptionHtml", ""))
            loc     = j.get("locationName", "")
            remote  = j.get("isRemote", False)
            if not is_java_backend(title, desc):
                continue
            if not remote and not is_remote(loc, desc):
                continue
            job_id  = stable_id("ashby", j["id"])
            posted  = (j.get("publishedDate") or today())[:10]
            upsert(conn, {
                "id": job_id, "title": title, "company": display,
                "location": ("Remote" if remote else loc), "url": f"https://jobs.ashbyhq.com/{slug}/{j['id']}",
                "posted_date": posted, "description": desc,
                "employment_type": j.get("employmentType", ""), "source": "ashby",
            })
            saved += 1
            print(f"  + {display} | {title} | {loc or 'Remote'}")
        time.sleep(0.25)
    return saved

# ── RemoteOK API ─────────────────────────────────────────────────────────────
REMOTEOK_TAGS = ["java", "java+backend", "java+spring", "java+junior"]

def scrape_remoteok(conn):
    saved = 0
    seen_ids = set()
    for tag in REMOTEOK_TAGS:
        url  = f"https://remoteok.com/api?tag={tag}"
        raw  = fetch(url)
        if not raw:
            continue
        try:
            data = json.loads(raw)
        except Exception:
            continue
        # first element is legal disclaimer dict, skip it
        for j in data[1:] if isinstance(data, list) else []:
            if not isinstance(j, dict):
                continue
            jid = str(j.get("id", ""))
            if jid in seen_ids:
                continue
            seen_ids.add(jid)
            title   = j.get("position", "")
            company = j.get("company", "")
            loc     = j.get("location", "Worldwide")
            desc    = strip_html(j.get("description", ""))
            tags    = " ".join(j.get("tags", []))
            if not is_java_backend(title, desc + " " + tags):
                continue
            job_id  = stable_id("remoteok", jid)
            posted  = j.get("date", today())[:10]
            url_job = j.get("url", "")
            upsert(conn, {
                "id": job_id, "title": title, "company": company,
                "location": loc or "Worldwide", "url": url_job,
                "posted_date": posted, "description": desc, "source": "remoteok",
            })
            saved += 1
            print(f"  + {company} | {title} | {loc or 'Worldwide'}")
        time.sleep(0.5)
    return saved

# ── We Work Remotely RSS ─────────────────────────────────────────────────────
WWR_FEEDS = [
    "https://weworkremotely.com/categories/remote-back-end-programming-jobs.rss",
    "https://weworkremotely.com/categories/remote-full-stack-programming-jobs.rss",
]

def scrape_wwr(conn):
    saved = 0
    seen_ids = set()
    for feed_url in WWR_FEEDS:
        raw = fetch(feed_url)
        if not raw:
            continue
        try:
            root = ET.fromstring(raw)
        except Exception as e:
            print(f"  WWR XML ERR: {e}")
            continue
        ns = {"content": "http://purl.org/rss/1.0/modules/content/"}
        for item in root.findall(".//item"):
            title_el  = item.find("title")
            link_el   = item.find("link")
            desc_el   = item.find("description")
            content_el= item.find("content:encoded", ns)
            pub_el    = item.find("pubDate")
            guid_el   = item.find("guid")
            title   = title_el.text if title_el is not None else ""
            link    = link_el.text if link_el is not None else ""
            content = strip_html((content_el.text if content_el is not None else "") or
                                  (desc_el.text if desc_el is not None else ""))
            guid    = guid_el.text if guid_el is not None else link
            # WWR title format: "Company: Role"
            if ":" in title:
                company, role = title.split(":", 1)
                company, role = company.strip(), role.strip()
            else:
                company, role = "", title
            if guid in seen_ids:
                continue
            seen_ids.add(guid)
            if not is_java_backend(role, content):
                continue
            pub = ""
            if pub_el is not None:
                try:
                    from email.utils import parsedate_to_datetime
                    pub = parsedate_to_datetime(pub_el.text).strftime("%Y-%m-%d")
                except Exception:
                    pub = today()
            job_id = stable_id("wwr", guid)
            upsert(conn, {
                "id": job_id, "title": role, "company": company,
                "location": "Remote", "url": link,
                "posted_date": pub or today(), "description": content, "source": "weworkremotely",
            })
            saved += 1
            print(f"  + {company} | {role}")
    return saved

# ── main ─────────────────────────────────────────────────────────────────────
def main():
    conn = sqlite3.connect(DB_PATH)
    conn.execute("PRAGMA journal_mode=WAL")

    before = conn.execute("SELECT COUNT(*) FROM jobs").fetchone()[0]

    print("=== Greenhouse ===")
    gh = scrape_greenhouse(conn)

    print("\n=== Ashby ===")
    ash = scrape_ashby(conn)

    print("\n=== RemoteOK ===")
    rok = scrape_remoteok(conn)

    print("\n=== We Work Remotely ===")
    wwr = scrape_wwr(conn)

    conn.commit()
    after = conn.execute("SELECT COUNT(*) FROM jobs").fetchone()[0]
    conn.close()

    print(f"\n── Done ──")
    print(f"Greenhouse:{gh}  Ashby:{ash}  RemoteOK:{rok}  WWR:{wwr}")
    print(f"DB: {before} → {after} jobs (+{after-before} new)")

if __name__ == "__main__":
    main()

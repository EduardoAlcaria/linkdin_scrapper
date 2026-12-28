"""
LinkedIn Job Scraper — IBM + Oracle, Porto Alegre + Remote Brazil
Strategy:
  1. PRIMARY: LinkedIn guest API (public, no login needed) via requests
  2. FALLBACK: Playwright headed browser with manual login if guest API blocked

Usage:
  python linkedin_jobs_scraper.py            # guest API mode (default)
  python linkedin_jobs_scraper.py --browser  # Playwright mode (manual login)
"""

import json, time, sys, random
import requests
from bs4 import BeautifulSoup
from urllib.parse import urlencode, quote_plus

# ── CONFIG ───────────────────────────────────────────────────────────────────

COMPANIES = {
    "IBM":    "1009",
    "Oracle": "1737",
}

SEARCHES = [
    {"label": "IBM — Porto Alegre (remote+hybrid)",  "company": "IBM",    "location": "Porto Alegre, Rio Grande do Sul, Brasil", "wt": "2,3"},
    {"label": "IBM — Brasil Remote",                 "company": "IBM",    "location": "Brasil",                                  "wt": "2"},
    {"label": "Oracle — Porto Alegre (remote+hybrid)","company": "Oracle", "location": "Porto Alegre, Rio Grande do Sul, Brasil", "wt": "2,3"},
    {"label": "Oracle — Brasil Remote",              "company": "Oracle", "location": "Brasil",                                  "wt": "2"},
]

HEADERS = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36",
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language": "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7",
    "Accept-Encoding": "gzip, deflate, br",
    "Referer": "https://www.linkedin.com/",
    "Connection": "keep-alive",
}

# ── GUEST API MODE (no login) ─────────────────────────────────────────────────

GUEST_API = "https://www.linkedin.com/jobs-guest/jobs/api/seeMoreJobPostings/search"
GUEST_SEARCH = "https://www.linkedin.com/jobs/search"

def build_params(company_id, location, wt, start=0):
    return {
        "f_C": company_id,
        "location": location,
        "f_WT": wt,
        "f_TPR": "r2592000",  # last 30 days
        "start": start,
    }

def parse_job_cards(html):
    soup = BeautifulSoup(html, "lxml")
    jobs = []

    cards = soup.select("li")
    for card in cards:
        title_el    = card.select_one("h3.base-search-card__title, a span")
        company_el  = card.select_one("h4.base-search-card__subtitle a, .job-result-card__subtitle-link")
        location_el = card.select_one("span.job-search-card__location, .job-result-card__location")
        time_el     = card.select_one("time")
        link_el     = card.select_one("a.base-card__full-link, a.result-card__full-card-link")

        title    = title_el.get_text(strip=True)    if title_el    else None
        company  = company_el.get_text(strip=True)  if company_el  else None
        location = location_el.get_text(strip=True) if location_el else None
        posted   = time_el.get("datetime")          if time_el     else None
        url      = link_el.get("href", "").split("?")[0] if link_el else None

        if title:
            jobs.append({
                "title":    title,
                "company":  company,
                "location": location,
                "posted":   posted,
                "url":      url,
            })
    return jobs

def scrape_guest(search):
    company_id = COMPANIES[search["company"]]
    all_jobs   = []
    session    = requests.Session()
    session.headers.update(HEADERS)

    # first page via main search to get total
    params = build_params(company_id, search["location"], search["wt"], start=0)
    r = session.get(GUEST_SEARCH, params=params, timeout=15)
    if r.status_code != 200:
        print(f"  [WARN] Status {r.status_code} on first page")
        return all_jobs

    jobs = parse_job_cards(r.text)
    all_jobs.extend(jobs)
    print(f"  Página 1: {len(jobs)} vagas")

    # paginate via guest API
    for start in range(25, 200, 25):
        time.sleep(random.uniform(1.5, 3.5))
        params = build_params(company_id, search["location"], search["wt"], start=start)
        r = session.get(GUEST_API, params=params, timeout=15)
        if r.status_code != 200 or not r.text.strip():
            break
        jobs = parse_job_cards(r.text)
        if not jobs:
            break
        all_jobs.extend(jobs)
        print(f"  Página {start//25 + 1}: {len(jobs)} vagas")

    return all_jobs

# ── PLAYWRIGHT FALLBACK (manual login) ────────────────────────────────────────

def scrape_playwright():
    from undetected_playwright.sync_api import sync_playwright

    BROWSER_SEARCHES = [
        {"label": s["label"],
         "url": f"https://www.linkedin.com/jobs/search?f_C={COMPANIES[s['company']]}&location={quote_plus(s['location'])}&f_WT={s['wt']}&f_TPR=r2592000"}
        for s in SEARCHES
    ]

    results = {}
    with sync_playwright() as p:
        browser = p.chromium.launch(
            headless=False,
            args=["--disable-blink-features=AutomationControlled"],
            slow_mo=80,
        )
        ctx  = browser.new_context(
            viewport={"width": 1366, "height": 768},
            user_agent=HEADERS["User-Agent"],
            locale="pt-BR",
        )
        page = ctx.new_page()
        page.goto("https://www.linkedin.com/login")
        print("\n>>> Faz login no LinkedIn. Aguardando feed...")
        page.wait_for_url("**/feed/**", timeout=120000)
        print(">>> Login ok. Scraping...\n")
        time.sleep(2)

        for s in BROWSER_SEARCHES:
            print(f"Scraping: {s['label']}")
            page.goto(s["url"])
            time.sleep(3)
            try:
                page.wait_for_selector(".jobs-search-results__list, .jobs-search__results-list", timeout=10000)
            except Exception:
                results[s["label"]] = []
                continue

            for _ in range(5):
                page.keyboard.press("End")
                time.sleep(1.5)

            html  = page.content()
            jobs  = parse_job_cards(html)

            # also try logged-in selectors
            if not jobs:
                cards = page.query_selector_all(".job-card-container")
                for card in cards:
                    try:
                        title = card.query_selector(".job-card-list__title")
                        co    = card.query_selector(".job-card-container__company-name")
                        loc   = card.query_selector(".job-card-container__metadata-item")
                        link  = card.query_selector("a.job-card-list__title")
                        jobs.append({
                            "title":   title.inner_text().strip() if title else None,
                            "company": co.inner_text().strip()    if co    else None,
                            "location":loc.inner_text().strip()   if loc   else None,
                            "posted":  None,
                            "url":     link.get_attribute("href").split("?")[0] if link else None,
                        })
                    except Exception:
                        continue

            results[s["label"]] = jobs
            print(f"  {len(jobs)} vagas\n")
            time.sleep(random.uniform(2, 4))

        browser.close()
    return results

# ── MAIN ─────────────────────────────────────────────────────────────────────

def print_results(all_results):
    for label, jobs in all_results.items():
        print(f"\n{'='*62}")
        print(f"  {label}  ({len(jobs)} vagas)")
        print(f"{'='*62}")
        for j in jobs:
            print(f"  {j['title']}")
            print(f"  {j.get('company','?')} | {j.get('location','?')} | {j.get('posted','?')}")
            print(f"  {j.get('url','')}")
            print()

def main():
    use_browser = "--browser" in sys.argv

    if use_browser:
        print("Modo Playwright (login manual)...")
        all_results = scrape_playwright()
    else:
        print("Modo guest API (sem login)...\n")
        all_results = {}
        for s in SEARCHES:
            print(f"[{s['label']}]")
            jobs = scrape_guest(s)
            all_results[s["label"]] = jobs
            print(f"  Total: {len(jobs)} vagas\n")
            time.sleep(random.uniform(2, 4))

    out = "linkedin_jobs_results.json"
    with open(out, "w", encoding="utf-8") as f:
        json.dump(all_results, f, ensure_ascii=False, indent=2)
    print(f"\nSalvo em: {out}")
    print_results(all_results)

if __name__ == "__main__":
    main()

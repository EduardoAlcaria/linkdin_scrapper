import httpx

BASE = "http://localhost:8080/api"


def scrape() -> int:
    r = httpx.post(f"{BASE}/scrape", timeout=300)
    r.raise_for_status()
    return r.json()["scraped"]


def rank() -> int:
    r = httpx.post(f"{BASE}/rank", timeout=300)
    r.raise_for_status()
    return r.json()["ranked"]


def jobs() -> list[dict]:
    r = httpx.get(f"{BASE}/jobs", timeout=30)
    r.raise_for_status()
    return r.json()


def ranked_jobs() -> list[dict]:
    r = httpx.get(f"{BASE}/jobs/ranked", timeout=30)
    r.raise_for_status()
    return r.json()


def job_by_id(job_id: str) -> dict:
    r = httpx.get(f"{BASE}/jobs/{job_id}", timeout=30)
    r.raise_for_status()
    return r.json()

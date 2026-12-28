"""
gupy_monitor.py — intercept all Gupy API calls during job application
Run, apply manually in browser, Ctrl+C to stop. Logs to gupy_apply_log.jsonl
"""
import asyncio, sys, json, datetime
from pathlib import Path
sys.stdout.reconfigure(encoding="utf-8")
from playwright.async_api import async_playwright

TOKEN = (
    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"
    ".eyJpZCI6NTg0NzMzMTYsImVtYWlsIjoiZWR1YXJkb2FsY2FyaWFsb3Blc0BnbWFpbC5jb20iLCJjYW5kaWRhdGVBdXRoS2V5Ijp7InRva2VuIjoiY2RpZDo1ODQ3MzMxNjo0ZjkwM2VlNC0wOWJkLTQzNDgtYjk1Mi02N2Y4MmViYTYyNDQifSwiY29tcGFueSI6eyJpZCI6NjY3MH0sImlhdCI6MTc4MTg1NDEzNiwiZXhwIjoxNzgzMTUwMTM2fQ"
    ".FtW02kscwKxoAXw6D25TmeLLXnB5wVoVfObn0yAxizw"
)

LOG = Path("gupy_apply_log.jsonl")

def log(entry: dict):
    entry["ts"] = datetime.datetime.now().isoformat()
    with open(LOG, "a", encoding="utf-8") as f:
        f.write(json.dumps(entry, ensure_ascii=False) + "\n")


async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(headless=False, slow_mo=0)
        ctx = await browser.new_context(
            viewport={"width": 1400, "height": 900},
            locale="pt-BR",
        )
        page = await ctx.new_page()

        # Inject session cookies
        await page.goto("https://unicredbr.gupy.io/", wait_until="domcontentloaded")
        await ctx.add_cookies([
            {"name": "gupy_locale",                   "value": "en",        "domain": "unicredbr.gupy.io", "path": "/", "secure": True, "sameSite": "Lax"},
            {"name": "last_candidate_auth_subdomain", "value": "unicredbr", "domain": "unicredbr.gupy.io", "path": "/", "secure": True, "sameSite": "Lax"},
            {"name": "candidate_secure_token",        "value": TOKEN,       "domain": "unicredbr.gupy.io", "path": "/", "secure": True, "httpOnly": False, "sameSite": "Lax"},
            {"name": "candidate_logged_in",           "value": "true",      "domain": "unicredbr.gupy.io", "path": "/", "secure": True, "sameSite": "Lax"},
            {"name": "candidate_secure_token",        "value": TOKEN,       "domain": ".gupy.io",          "path": "/", "secure": True, "httpOnly": False, "sameSite": "Lax"},
        ])

        async def on_request(req):
            if "gupy.io" not in req.url:
                return
            entry = {
                "type": "request",
                "method": req.method,
                "url": req.url,
                "headers": dict(req.headers),
                "body": req.post_data,
            }
            log(entry)
            print(f"  >> {req.method:6} {req.url[:100]}")

        async def on_response(res):
            if "gupy.io" not in res.url:
                return
            try:
                body = await res.json()
            except Exception:
                body = None
            entry = {
                "type": "response",
                "status": res.status,
                "url": res.url,
                "body": body,
            }
            log(entry)
            if res.status >= 400 or "application" in res.url or "candidature" in res.url:
                print(f"  << {res.status} {res.url[:100]}")

        page.on("request", on_request)
        page.on("response", on_response)

        print(f"Logging to: {LOG.resolve()}")
        print("Navegando pra Gupy...")
        await page.goto("https://unicredbr.gupy.io/", wait_until="networkidle")

        print("\nBrowser aberto. Aplica as vagas normalmente.")
        print("Tudo sendo logado. Ctrl+C pra parar.\n")

        try:
            # Keep alive — check every 5s if browser still open
            while True:
                await asyncio.sleep(5)
                if not browser.is_connected():
                    break
        except (KeyboardInterrupt, asyncio.CancelledError):
            pass

        print(f"\nParando. Log salvo em {LOG.resolve()}")
        try:
            await browser.close()
        except Exception:
            pass


if __name__ == "__main__":
    asyncio.run(main())

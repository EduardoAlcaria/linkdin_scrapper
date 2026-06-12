from textual.app import ComposeResult
from textual.screen import Screen
from textual.widgets import DataTable, Footer, Header, Label
from textual.binding import Binding
from textual.worker import work

from .. import api
from .detail import DetailScreen


class DashboardScreen(Screen):
    BINDINGS = [
        Binding("s", "scrape", "Scrape"),
        Binding("r", "rank", "Rank"),
        Binding("enter", "open_detail", "Detail"),
        Binding("q", "quit", "Quit"),
    ]

    def compose(self) -> ComposeResult:
        yield Header()
        yield Label("", id="status")
        yield DataTable(id="jobs-table")
        yield Footer()

    def on_mount(self) -> None:
        table = self.query_one(DataTable)
        table.add_columns("Score", "Title", "Company", "Location", "Verdict")
        self._load_ranked()

    @work(thread=True)
    def _load_ranked(self) -> None:
        try:
            rows = api.ranked_jobs()
        except Exception as exc:
            self.call_from_thread(self._set_status, f"[red]Error: {exc}[/red]")
            return
        self.call_from_thread(self._populate, rows)

    def _populate(self, rows: list[dict]) -> None:
        table = self.query_one(DataTable)
        table.clear()
        for job in rows:
            table.add_row(
                str(job.get("score", "")),
                job.get("job", {}).get("title", ""),
                job.get("job", {}).get("company", ""),
                job.get("job", {}).get("location", ""),
                job.get("verdict", ""),
                key=job.get("job", {}).get("id", ""),
            )
        self._set_status(f"{len(rows)} ranked jobs loaded")

    def _set_status(self, msg: str) -> None:
        self.query_one("#status", Label).update(msg)

    @work(thread=True)
    def action_scrape(self) -> None:
        self.call_from_thread(self._set_status, "Scraping…")
        try:
            n = api.scrape()
            self.call_from_thread(self._set_status, f"Scraped {n} new jobs")
            self._load_ranked()
        except Exception as exc:
            self.call_from_thread(self._set_status, f"[red]Scrape error: {exc}[/red]")

    @work(thread=True)
    def action_rank(self) -> None:
        self.call_from_thread(self._set_status, "Ranking…")
        try:
            n = api.rank()
            self.call_from_thread(self._set_status, f"Ranked {n} jobs")
            self._load_ranked()
        except Exception as exc:
            self.call_from_thread(self._set_status, f"[red]Rank error: {exc}[/red]")

    def action_open_detail(self) -> None:
        table = self.query_one(DataTable)
        if not table.row_count:
            return
        cell_key = table.coordinate_to_cell_key(table.cursor_coordinate)
        job_id = cell_key.row_key.value if cell_key.row_key else None
        if job_id:
            self.app.push_screen(DetailScreen(job_id))

import webbrowser

from textual.app import ComposeResult
from textual.screen import Screen
from textual.widgets import Footer, Header, Label, Static
from textual.binding import Binding
from textual.worker import work

from .. import api


class DetailScreen(Screen):
    BINDINGS = [
        Binding("escape", "pop_screen", "Back"),
        Binding("o", "open_url", "Open URL"),
    ]

    def __init__(self, job_id: str) -> None:
        super().__init__()
        self._job_id = job_id
        self._url: str | None = None

    def compose(self) -> ComposeResult:
        yield Header()
        yield Static("Loading…", id="detail-body")
        yield Footer()

    def on_mount(self) -> None:
        self._load()

    @work(thread=True)
    def _load(self) -> None:
        try:
            ranked = api.ranked_jobs()
            entry = next(
                (r for r in ranked if r.get("job", {}).get("id") == self._job_id), None
            )
            if entry is None:
                entry = {"job": api.job_by_id(self._job_id)}
            self.call_from_thread(self._render, entry)
        except Exception as exc:
            self.call_from_thread(
                self.query_one("#detail-body", Static).update,
                f"[red]Error: {exc}[/red]",
            )

    def _render(self, entry: dict) -> None:
        job = entry.get("job", {})
        self._url = job.get("url")
        score = entry.get("score", "—")
        reason = entry.get("reason", "")
        verdict = entry.get("verdict", "")
        lines = [
            f"[bold]{job.get('title', '')}[/bold]",
            f"{job.get('company', '')}  |  {job.get('location', '')}",
            f"Seniority: {job.get('seniority', '')}  |  {job.get('employmentType', '')}",
            f"Posted: {job.get('postedDate', '')}",
            "",
            f"[bold yellow]Score:[/bold yellow] {score}  [bold yellow]Verdict:[/bold yellow] {verdict}",
            f"[italic]{reason}[/italic]",
            "",
            "[bold]Description:[/bold]",
            job.get("description", ""),
        ]
        self.query_one("#detail-body", Static).update("\n".join(lines))

    def action_open_url(self) -> None:
        if self._url:
            webbrowser.open(self._url)

from textual.app import App

from .screens.dashboard import DashboardScreen


class LinkedInScraperApp(App):
    CSS = """
    #status {
        height: 1;
        padding: 0 1;
        color: $text-muted;
    }
    #detail-body {
        padding: 1 2;
        overflow-y: scroll;
    }
    """

    def on_mount(self) -> None:
        self.push_screen(DashboardScreen())


def main() -> None:
    LinkedInScraperApp().run()


if __name__ == "__main__":
    main()

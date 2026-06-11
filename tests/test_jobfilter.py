import pytest
from linkedin_scraper.jobfilter import is_java_backend


@pytest.mark.parametrize("title,expected", [
    ("Java Backend Engineer", True),
    ("Desenvolvedor Java (Spring Boot)", True),
    ("Backend Developer - Java/Microservices", True),
    ("Senior Java Software Engineer", True),
    ("Frontend Developer (React)", False),
    ("Python Backend Engineer", False),
    ("JavaScript Node.js Developer", False),
    (".NET Backend Developer", False),
    ("Product Manager", False),
])
def test_is_java_backend_by_title(title, expected):
    assert is_java_backend(title) is expected


def test_description_fallback_when_title_ambiguous():
    # Title alone lacks "java" but description confirms it.
    assert is_java_backend("Backend Engineer",
                           description="Strong Spring Boot and Java 17 required") is True

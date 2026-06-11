from pathlib import Path
from linkedin_scraper.cv_parser import parse_cv

SAMPLE = r"""
\section{Technical Skills}
\textbf{Backend:} & Java 8--21, Spring Boot 3.5+, RESTful APIs \\
\textbf{Messaging:} & Kafka, RabbitMQ, Redis \\
"""


def test_parse_cv_returns_java_keywords(tmp_path):
    f = tmp_path / "cv.tex"
    f.write_text(SAMPLE, encoding="utf-8")
    result = parse_cv(str(f))
    assert "Java Backend" in result.keywords
    assert "Spring Boot" in result.keywords
    assert any("java" in t for t in result.filter_terms)


def test_parse_cv_rejects_non_java_resume(tmp_path):
    f = tmp_path / "cv.tex"
    f.write_text(r"\section{Skills} Python, Django, React", encoding="utf-8")
    try:
        parse_cv(str(f))
        assert False, "expected ValueError"
    except ValueError as e:
        assert "java" in str(e).lower()

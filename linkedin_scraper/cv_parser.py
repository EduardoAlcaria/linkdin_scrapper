from dataclasses import dataclass
from pathlib import Path
import re


@dataclass
class CvProfile:
    keywords: list[str]
    filter_terms: list[str]


# Curated Java-backend search keywords. The .tex confirms the domain;
# these are the terms fed to LinkedIn's guest search.
_KEYWORDS = [
    "Java Backend",
    "Java Developer",
    "Backend Engineer",
    "Spring Boot",
]

# Lowercase signal terms used by the job filter.
_FILTER_TERMS = [
    "java",
    "spring",
    "backend",
    "microservices",
]


def parse_cv(path: str) -> CvProfile:
    text = Path(path).read_text(encoding="utf-8", errors="ignore")
    # Strip the most common LaTeX noise so we can scan the raw words.
    plain = re.sub(r"\\[a-zA-Z]+\*?", " ", text)
    plain = re.sub(r"[{}\\&%$#~^_]", " ", plain).lower()
    if "java" not in plain:
        raise ValueError("Resume is not Java-centric: 'java' not found in .tex")
    return CvProfile(keywords=list(_KEYWORDS), filter_terms=list(_FILTER_TERMS))

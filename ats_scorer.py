"""
Local ATS Scorer — simulates how a real tech ATS parses and ranks a CV against a job description.
Pipeline:
  1. Parse CV (.docx) and job description (text/DB)
  2. Keyword extraction (hard skills taxonomy)
  3. Multilingual semantic similarity (EN CV vs PT JD, offline)
  4. Section detection (experience, education, skills)
  5. Seniority signal detection
  6. Scoring breakdown like a real ATS (Taleo/Workday/Greenhouse style)
"""

import sys, re, math, sqlite3
from collections import Counter
from docx import Document
from sentence_transformers import SentenceTransformer, util

sys.stdout.reconfigure(encoding='utf-8')

# ── TECH SKILLS TAXONOMY ────────────────────────────────────────────────────
TECH_SKILLS = {
    "languages":      ["java", "python", "kotlin", "scala", "go", "typescript", "javascript", "c#", "ruby", "rust"],
    "frameworks":     ["spring boot", "springboot", "spring", "hibernate", "quarkus", "micronaut", "fastapi", "django", "flask", "node.js", "express"],
    "messaging":      ["kafka", "rabbitmq", "sqs", "sns", "activemq", "nats", "pubsub", "event-driven", "messaging"],
    "cloud":          ["aws", "gcp", "azure", "ecs", "ebs", "lambda", "fargate", "s3", "ec2", "eks", "cloud run", "eventbridge"],
    "databases":      ["postgresql", "mysql", "mongodb", "redis", "dynamodb", "oracle", "elasticsearch", "cassandra", "sqlite"],
    "devops":         ["docker", "kubernetes", "k8s", "terraform", "ci/cd", "github actions", "jenkins", "gitlab", "helm", "ansible"],
    "testing":        ["junit", "mockito", "testcontainers", "integration test", "unit test", "tdd"],
    "architecture":   ["microservices", "rest api", "restful", "soap", "graphql", "grpc", "event-driven", "hexagonal", "clean architecture", "solid", "design patterns"],
    "observability":  ["prometheus", "grafana", "datadog", "newrelic", "opentelemetry", "splunk"],
    "soft":           ["agile", "scrum", "kanban", "waterfall", "english", "fast-paced"],
}

ALL_SKILLS = {skill: cat for cat, skills in TECH_SKILLS.items() for skill in skills}

SENIORITY_JUNIOR  = ["júnior", "junior", "jr", "trainee", "estagiário", "entry level", "iniciante"]
SENIORITY_PLENO   = ["pleno", "mid", "mid-level", "intermediário"]
SENIORITY_SENIOR  = ["sênior", "senior", "sr", "lead", "staff", "principal", "arquiteto"]

# ── PARSERS ─────────────────────────────────────────────────────────────────
def extract_docx(path):
    doc = Document(path)
    return " ".join(p.text for p in doc.paragraphs)

def extract_skills(text):
    # normalize common variants before matching
    text_lower = text.lower()
    text_lower = text_lower.replace("spring boot", "springboot").replace("spring-boot", "springboot")
    found = {}
    for skill, cat in ALL_SKILLS.items():
        # word-boundary match to avoid "go" matching "going", "ago", etc.
        pattern = r'(?<![a-z])' + re.escape(skill) + r'(?![a-z])'
        if re.search(pattern, text_lower):
            found[skill] = cat
    return found

def detect_seniority(text):
    t = text.lower()
    # check title/first 200 chars first — primary seniority signal
    head = t[:300]
    if any(s in head for s in SENIORITY_JUNIOR): return "Junior"
    if any(s in head for s in SENIORITY_PLENO):  return "Pleno/Mid"
    if any(s in head for s in SENIORITY_SENIOR): return "Senior"
    # fallback: full text
    if any(s in t for s in SENIORITY_JUNIOR): return "Junior"
    if any(s in t for s in SENIORITY_PLENO):  return "Pleno/Mid"
    if any(s in t for s in SENIORITY_SENIOR): return "Senior"
    return "Unspecified"

def detect_sections(text):
    sections = {}
    markers = {
        "summary":    r"(summary|sobre|about|objective|perfil)",
        "experience": r"(experience|experiência|professional|trabalho)",
        "education":  r"(education|formação|academic)",
        "skills":     r"(skills|competências|technical|tecnologias)",
    }
    for sec, pat in markers.items():
        sections[sec] = bool(re.search(pat, text, re.IGNORECASE))
    return sections

_sem_model = None
def _get_model():
    global _sem_model
    if _sem_model is None:
        _sem_model = SentenceTransformer('paraphrase-multilingual-MiniLM-L12-v2')
    return _sem_model

def semantic_similarity(cv_text, jd_text):
    model = _get_model()
    emb_cv = model.encode(cv_text[:3000], convert_to_tensor=True)
    emb_jd = model.encode(jd_text[:3000], convert_to_tensor=True)
    return float(util.cos_sim(emb_cv, emb_jd))

def keyword_match_score(cv_skills, jd_skills):
    if not jd_skills: return 0.0
    matched = set(cv_skills.keys()) & set(jd_skills.keys())
    return len(matched) / len(jd_skills)

# ── SECTION SCORING (Greenhouse/Workday style weights) ──────────────────────
WEIGHTS = {
    "keyword_match":    0.45,   # primary signal — most reliable bilingual
    "tfidf_similarity": 0.10,   # reduced: CV=EN, JD=PT hurts cosine even with tech tokens
    "section_structure": 0.15,
    "seniority_fit":    0.20,
    "experience_signals": 0.10,
}

def score_sections(text):
    sections = detect_sections(text)
    return sum(1 for v in sections.values() if v) / len(sections)

def score_experience_signals(cv_text):
    signals = [
        r"\d+\+?\s*(years?|anos?)",
        r"\d+\s*%",
        r"400\s*gb",
        r"20\+",
        r"97\s*%",
        r"reduced|improved|built|designed|led|migrated",
    ]
    hits = sum(1 for s in signals if re.search(s, cv_text, re.IGNORECASE))
    return min(hits / len(signals), 1.0)

def score_seniority_fit(jd_text, cv_text):
    jd_level  = detect_seniority(jd_text)
    cv_level  = detect_seniority(cv_text)
    if jd_level == cv_level: return 1.0
    if jd_level == "Junior"  and cv_level in ("Pleno/Mid", "Senior", "Unspecified"): return 1.0
    if jd_level == "Pleno/Mid" and cv_level == "Junior":  return 0.65
    if jd_level == "Senior"  and cv_level != "Senior":    return 0.40
    return 0.75

# ── MAIN ────────────────────────────────────────────────────────────────────
def run(cv_path, job_id=None, jd_text=None):
    # Load CV
    cv_text = extract_docx(cv_path)

    # Load JD
    if job_id:
        conn = sqlite3.connect("jobs.db")
        c = conn.cursor()
        c.execute("SELECT title, company, description FROM jobs WHERE id=?", (job_id,))
        row = c.fetchone()
        conn.close()
        jd_title, jd_company = row[0], row[1]
        jd_text = row[2]
    else:
        jd_title, jd_company = "Custom", "Custom"

    cv_skills = extract_skills(cv_text)
    jd_skills = extract_skills(jd_text)

    km   = keyword_match_score(cv_skills, jd_skills)
    tf   = semantic_similarity(cv_text, jd_text)
    sec  = score_sections(cv_text)
    sen  = score_seniority_fit(jd_text, cv_text)
    exp  = score_experience_signals(cv_text)

    total = (
        km  * WEIGHTS["keyword_match"] +
        tf  * WEIGHTS["tfidf_similarity"] +
        sec * WEIGHTS["section_structure"] +
        sen * WEIGHTS["seniority_fit"] +
        exp * WEIGHTS["experience_signals"]
    )

    pct = round(total * 100, 1)

    # Tier
    if pct >= 80:   tier, verdict = "HIGH FIT",   "Passes ATS — likely reaches recruiter screen"
    elif pct >= 60: tier, verdict = "MEDIUM FIT", "Passes ATS — may be deprioritized"
    else:           tier, verdict = "LOW FIT",    "High risk of ATS rejection"

    # Matched vs missing skills
    matched_skills  = sorted(set(cv_skills.keys()) & set(jd_skills.keys()))
    missing_skills  = sorted(set(jd_skills.keys()) - set(cv_skills.keys()))
    bonus_skills    = sorted(set(cv_skills.keys()) - set(jd_skills.keys()))

    # ── OUTPUT ──
    print(f"\n{'='*58}")
    print(f"  ATS SCORE REPORT")
    print(f"  Job:  {jd_title}")
    print(f"  Co:   {jd_company}")
    print(f"  CV:   {cv_path}")
    print(f"{'='*58}")
    print(f"\n  OVERALL SCORE:  {pct}%  [{tier}]")
    print(f"  VERDICT:        {verdict}")
    print(f"\n  SCORE BREAKDOWN")
    print(f"  {'Keyword match':<24} {round(km*100,1):>5}%   (weight 45%)")
    print(f"  {'Semantic similarity':<24} {round(tf*100,1):>5}%   (weight 10%)")
    print(f"  {'Document structure':<24} {round(sec*100,1):>5}%   (weight 15%)")
    print(f"  {'Seniority fit':<24} {round(sen*100,1):>5}%   (weight 20%)")
    print(f"  {'Experience signals':<24} {round(exp*100,1):>5}%   (weight 10%)")

    print(f"\n  JD SENIORITY:   {detect_seniority(jd_text)}")
    print(f"  CV SENIORITY:   {detect_seniority(cv_text)}")

    print(f"\n  MATCHED SKILLS ({len(matched_skills)}/{len(jd_skills)})")
    for s in matched_skills:
        print(f"    + {s:<30} [{jd_skills[s]}]")

    if missing_skills:
        print(f"\n  MISSING SKILLS ({len(missing_skills)})")
        for s in missing_skills:
            print(f"    - {s:<30} [{jd_skills[s]}]")

    if bonus_skills:
        print(f"\n  BONUS SKILLS IN CV (not in JD) — {len(bonus_skills)} extra signals")
        for s in bonus_skills[:12]:
            print(f"    ~ {s}")

    print(f"\n{'='*58}\n")
    return pct

if __name__ == "__main__":
    run("Eduardo_Alcaria_CV_TownSq_v4.docx", job_id="4426157942")

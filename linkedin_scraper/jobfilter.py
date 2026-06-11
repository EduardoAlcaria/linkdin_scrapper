import re

# Disqualifiers: if present and "java" is absent, reject.
_NEGATIVE = re.compile(
    r"\b(javascript|js|react|node|angular|vue|python|django|\.net|c#|php|golang|ruby)\b",
    re.IGNORECASE,
)
_JAVA = re.compile(r"\bjava\b", re.IGNORECASE)
_BACKEND_SIGNAL = re.compile(
    r"\b(backend|back-end|spring|microservic\w*|engineer|developer|desenvolvedor)\b",
    re.IGNORECASE,
)


def is_java_backend(title: str, description: str = "") -> bool:
    blob = f"{title}\n{description}"
    has_java = bool(_JAVA.search(blob))
    if not has_java:
        return False
    # "java" present but it's really javascript / a non-java stack -> reject
    # only when the title itself screams the other stack.
    if _NEGATIVE.search(title) and not _JAVA.search(title) and not _JAVA.search(description):
        return False
    return bool(_BACKEND_SIGNAL.search(blob))

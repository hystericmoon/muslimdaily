"""Typography clean-up of the dua texts for display, used by build_content.py (owner, 17 Dec 2026).

Only marks and spaces change, never a letter or a digit: `same_words` states that rule, and
build_content.py stops the build when a text breaks it. The CSV keeps the entry as the source
prints it. Marks that carry a meaning stay: "[...]" (other narrations, the translator's added
words), explanations in "(...)", Qur'anic ﴿...﴾, and an ellipsis (" ..").
"""

from __future__ import annotations

import re
import unicodedata

TATWEEL = "\u0640"
# The article of Arabic names in the Indonesian texts: "At- Tirmidzi".
_ARTICLE = re.compile(r"\b(Al|At|An|As|Asy|Ash|Ar|Ad|Adz|Az|Ath|al|at|an|as|asy|ar|ad|adz|az|ath)- (?=[A-Z])")
_REPEATED = re.compile(r"(\w{3,})- (?=\1)", re.IGNORECASE)
# The capital pronoun for Allah, split from its word: "kepada- Nya".
_PRONOUN = re.compile(r"(?<=\w)- (?=(?:Nya|Mu|Ku)\b)")


def same_words(a: str, b: str) -> bool:
    """True when a and b hold the same letters, vowel signs and digits in the same order."""
    def core(text: str) -> str:
        return "".join(c for c in text if c != TATWEEL and unicodedata.category(c)[0] in "LMN")
    return core(a) == core(b)


def drop_outer(text: str, opening: str, closing: str) -> str:
    """Drops one pair of marks that encloses the whole text; a full stop after the pair moves inside."""
    t = text.strip()
    stop = t.endswith(closing + ".")
    body = t[:-1] if stop else t
    if len(body) <= 2 or not (body.startswith(opening) and body.endswith(closing)):
        return text
    depth = 0
    for i, c in enumerate(body):
        depth += 1 if c == opening else -1 if c == closing else 0
        if depth < 0 or (depth == 0 and i < len(body) - 1):
            return text  # the first mark closes before the end: not a wrapper
    if depth:
        return text
    inner = body[1:-1].strip()
    return inner + "." if stop and inner[-1:] not in ".!?…" else inner


def quote_pairs(text: str, opening: str = "", closing: str = "") -> str:
    """Replaces the book's "((...))" quotation marks with other marks, or drops them (owner, 17 Dec
    2026). One without its partner is dropped; a ")" that closes a single "(" is not touched."""
    out, stack, i = [], [], 0
    while i < len(text):
        c = text[i]
        if text.startswith("((", i):
            stack.append(len(out))
            out.append("")
            i += 2
            continue
        if c == "(":
            stack.append(None)
        elif c == ")":
            if stack and stack[-1] is None:
                stack.pop()
            elif text.startswith("))", i):
                if stack:
                    out[stack.pop()] = opening
                    out.append(closing)
                i += 2
                continue
        out.append(c)
        i += 1
    return "".join(out)


def _spaces(text: str) -> str:
    text = re.sub(r"[ \t]{2,}", " ", text)
    text = re.sub(r"\( (\d+) \)", r"(\1)", text)
    text = re.sub(r"(?<=\S) +(?=[,;:،؛](?:\s|$))", "", text)
    text = re.sub(r"(?<=[^\s.]) +(?=\.(?:\s+[^\sa-z]|\s*$))", "", text)
    # ".." as a doubled full stop; " .." is an ellipsis and stays.
    return re.sub(r"(?<=[^\s.])\.\.(?=[\s)\]]|$)", ".", text).strip()


def clean_arabic(text: str) -> str:
    text = re.sub(TATWEEL + "{2,}", "", text)
    text = re.sub(r"،(?=[^\s،])", "، ", text)
    return _spaces(text)


def clean_arabic_full(text: str) -> str:
    """The book's whole entry: its "((...))" become the Arabic quotation marks, so what is recited
    still stands out from the narration."""
    return clean_arabic(quote_pairs(re.sub(r"(?<=\)\))\.(?=\w)", ". ", text), "«", "»"))


def clean_indonesian(text: str) -> str:
    text = _PRONOUN.sub("-", _REPEATED.sub(r"\1-", _ARTICLE.sub(r"\1-", text)))
    text = re.sub("[\ue000-\uf8ff]\\s*", "", text)  # bullets of the PDF's own font: empty boxes
    return drop_outer(_spaces(text), "“", "”")


def clean_english(text: str) -> str:
    text = text.replace("()", "").replace("<<", "")
    text = re.sub(r"(?<=[a-z)\]])([.!?;,:])(?=[A-Z(\[])", r"\1 ", text)
    text = drop_outer(_spaces(text), "(", ")")
    if text.startswith("‘") and text.endswith("’") and text.count("‘") == 1:
        text = text[1:-1].strip()
    return text

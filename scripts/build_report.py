#!/usr/bin/env python3
"""
Stitch the three component documents into one assignment report.

Inputs:
    docs/design.md                    - ADD output for the 4 iterations
    docs/cost-report.md               - interaction cost analysis
    docs/individual-reflection.md     - individual reflection appendix

Output:
    docs/report.md                    - full assignment report (English),
                                        formatted to match the appendix template
                                        in the assignment brief.

The script is idempotent — re-run it after regenerating any of the
component files.
"""
import argparse
import re
from pathlib import Path


COVER = """# Software Architecture (2026) — Assignment 2

## Hotel Pricing System: ADD 3.0 Architecture Design via a Single Agent

| Field | Value |
|---|---|
| AI paradigm | **Single agent** (sequential reasoning + self-reflection) |
| Base LLM | `anthropic--claude-4.6-sonnet` (accessed via LiteLLM proxy) |
| Framework | Spring AI Alibaba Agent Framework (`ReactAgent` + `ModelInterceptor`) |
| Source code | `src/` — Spring Boot project (`com.seda.hps`) |
| Conversation log | `logs/conversation-final.jsonl` — 12 ISO-8601-timestamped turns |
| Group members | _TODO 姓名 1, 姓名 2, 姓名 3_ |

---

## Table of contents

1. [Introduction](#introduction)
2. [Part I — ADD Output Results](#part-i--add-output-results)
   - ADD Step 1 — Inputs review
   - Iteration 1 — Establishing the overall system structure
   - Iteration 2 — Identifying structures to support primary functionality
   - Iteration 3 — Addressing reliability and availability quality attributes
   - Iteration 4 — Addressing development and operations
3. [Part II — Interaction Cost Analysis](#part-ii--interaction-cost-analysis)
4. [Part III — Individual Reflection](#part-iii--individual-reflection)

---

## Introduction

This report presents the architecture design of the Hotel Pricing System
produced by a single LLM-driven agent that follows the ADD 3.0 method.
The agent is one Spring AI Alibaba `ReactAgent` reused across all four
iterations; per-iteration state is kept by `MemorySaver`, and the
system message is rewritten on every model call by an
`IterationConfigInterceptor` so that the agent operates in a
**draft → reflect → revise** cycle within each iteration. A second
interceptor (`ContinueOnLengthInterceptor`) lets a single revise
output exceed the LiteLLM 4096-token completion ceiling without
breaking the 12-turn structure visible to the conversation log.

Inputs supplied to the agent through its prior-knowledge bundle were
(i) the ADD 3.0 method, (ii) the Hotel Pricing System case study, and
(iii) the iteration plan — exactly as specified in the assignment
brief. No external knowledge, few-shot examples or hand-crafted
demonstrations were added to the prompt. Every design decision in the
output below is therefore traceable to a driver (HPS-_n_, QA-_n_,
CRN-_n_ or CON-_n_) listed in the brief.

---

"""

REFLECTION_HEADER = """# Part III — Individual Reflection

"""


def demote_top_heading_to(md: str, target_level: int) -> str:
    """Demote the leading H1 (if any) to the requested level and shift the rest."""
    lines = md.splitlines()
    if not lines:
        return md
    first_h = next((i for i, ln in enumerate(lines) if re.match(r"^#{1,6}\s", ln)), None)
    if first_h is None:
        return md
    m = re.match(r"^(#{1,6})(\s.*)$", lines[first_h])
    if not m:
        return md
    delta = target_level - len(m.group(1))
    if delta == 0:
        return md
    out = []
    for ln in lines:
        m2 = re.match(r"^(#{1,6})(\s.*)$", ln)
        if m2:
            new_level = max(1, min(6, len(m2.group(1)) + delta))
            out.append("#" * new_level + m2.group(2))
        else:
            out.append(ln)
    return "\n".join(out)


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("--design", default="docs/design.md")
    p.add_argument("--cost", default="docs/cost-report.md")
    p.add_argument("--reflection", default="docs/individual-reflection.md")
    p.add_argument("-o", "--out", default="docs/report.md")
    args = p.parse_args()

    design = Path(args.design).read_text(encoding="utf-8")
    cost = Path(args.cost).read_text(encoding="utf-8")
    reflection = Path(args.reflection).read_text(encoding="utf-8")

    # design.md already has '# Hotel Pricing System ...' as H1; drop it and the
    # short preamble paragraph so the report's own intro stays unique.
    design = re.sub(
        r"^# Hotel Pricing System.*?\n+(?:[^#].*\n+)*",
        "", design, count=1, flags=re.MULTILINE)

    # Rebrand cost-report H1 -> Part II H1; drop its existing top heading.
    cost = re.sub(r"^# Interaction Cost Analysis.*\n+", "", cost, count=1, flags=re.MULTILINE)
    cost = "# Part II — Interaction Cost Analysis\n\n" + cost

    # Strip the H1 in reflection (we provide our own).
    reflection = re.sub(
        r"^# Individual Reflection.*\n+(?:_.*\n+)*",
        "", reflection, count=1, flags=re.MULTILINE)
    reflection_section = REFLECTION_HEADER + reflection

    body = (
        COVER
        + "# Part I — ADD Output Results\n\n"
        + design.lstrip()
        + "\n---\n\n"
        + cost.lstrip()
        + "\n---\n\n"
        + reflection_section.lstrip()
    )

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(body, encoding="utf-8")
    word_count = len(body.split())
    print(f"Wrote {out} ({out.stat().st_size:,} bytes, ~{word_count:,} words)")


if __name__ == "__main__":
    main()

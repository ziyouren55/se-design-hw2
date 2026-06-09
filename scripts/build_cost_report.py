#!/usr/bin/env python3
"""
Build the interaction-cost-analysis report from the final JSONL conversation log.

Produces a markdown table of (iteration, phase) -> turns / input tokens /
output tokens / wall-clock-seconds, plus per-iteration subtotals and a grand
total. Continuation calls (transparently merged into one logical turn by
ContinueOnLengthInterceptor) are not separately visible here — they are
already accounted for in the input/output token counts.

Usage:
    python3 build_cost_report.py CONVERSATION.jsonl -o docs/cost-report.md
"""
import argparse
import json
from datetime import datetime
from pathlib import Path

ITERATIONS = ["iter1", "iter2", "iter3", "iter4"]
PHASES = ["draft", "reflect", "revise"]


def parse_iso(s: str) -> datetime:
    return datetime.fromisoformat(s.replace("Z", "+00:00"))


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("log", help="merged JSONL conversation log")
    p.add_argument("-o", "--out", required=True, help="output markdown path")
    args = p.parse_args()

    records = [json.loads(line) for line in Path(args.log).read_text(
        encoding="utf-8").splitlines() if line.strip()]

    by_key: dict[tuple[str, str], dict] = {}
    for r in records:
        by_key[(r["iteration"], r["phase"])] = r

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    rows: list[tuple] = []
    grand = {"turns": 0, "in": 0, "out": 0, "secs": 0.0}
    iter_totals: dict[str, dict] = {}

    for it in ITERATIONS:
        sub = {"turns": 0, "in": 0, "out": 0, "secs": 0.0}
        for ph in PHASES:
            r = by_key.get((it, ph))
            if not r:
                continue
            req_at = parse_iso(r["requestAt"])
            resp_at = parse_iso(r["respondedAt"])
            secs = (resp_at - req_at).total_seconds()
            in_tok = int(r["promptTokens"]) if r["promptTokens"] not in (None, "None") else 0
            out_tok = int(r["completionTokens"]) if r["completionTokens"] not in (None, "None") else 0
            rows.append((it, ph, 1, in_tok, out_tok, secs))
            sub["turns"] += 1
            sub["in"] += in_tok
            sub["out"] += out_tok
            sub["secs"] += secs
        iter_totals[it] = sub
        grand["turns"] += sub["turns"]
        grand["in"] += sub["in"]
        grand["out"] += sub["out"]
        grand["secs"] += sub["secs"]

    first_at = parse_iso(records[0]["requestAt"])
    last_at = parse_iso(records[-1]["respondedAt"])
    wall_clock_min = (last_at - first_at).total_seconds() / 60.0

    with out.open("w", encoding="utf-8") as f:
        f.write("# Interaction Cost Analysis\n\n")
        f.write(f"_Source: `{Path(args.log).name}` — {len(records)} model "
                "interactions captured._\n\n")
        f.write(f"_Run window: {first_at.isoformat(timespec='seconds')} → "
                f"{last_at.isoformat(timespec='seconds')} "
                f"(wall-clock {wall_clock_min:.2f} min)._\n\n")

        f.write("## Summary\n\n")
        f.write("| Item | Value |\n|---|---|\n")
        f.write("| The way of completing the assignment | Single agent (sequential reasoning + self-reflection) |\n")
        f.write("| The LLM used | `anthropic--claude-4.6-sonnet` (via LiteLLM proxy) |\n")
        f.write(f"| Number of human interactions (turns) | **{grand['turns']}** "
                "(4 iterations × 3 phases) |\n")
        f.write(f"| Token consumption | **{(grand['in']+grand['out'])/1000:.1f} K tokens** "
                f"(prompt {grand['in']/1000:.1f}K + completion {grand['out']/1000:.1f}K) |\n")
        f.write(f"| Time cost | **{wall_clock_min:.2f} min** end-to-end |\n\n")

        f.write("## Per-iteration / per-phase breakdown\n\n")
        f.write("Each row is one logical turn driven by `AddIterationsRunner`. "
                "If the model was cut off by the LiteLLM 4096-token completion "
                "ceiling, `ContinueOnLengthInterceptor` transparently issued "
                "continue-prompts and concatenated the fragments — those extra "
                "calls are already rolled into the prompt/completion counts of "
                "the row they belong to.\n\n")
        f.write("| Iteration | Phase | Turns | Prompt tok | Completion tok | "
                "Total tok | Phase secs |\n")
        f.write("|-----------|-------|-----:|-----------:|---------------:|"
                "----------:|----------:|\n")
        for it in ITERATIONS:
            for ph in PHASES:
                r = by_key.get((it, ph))
                if not r:
                    continue
                req_at = parse_iso(r["requestAt"])
                resp_at = parse_iso(r["respondedAt"])
                secs = (resp_at - req_at).total_seconds()
                in_tok = int(r["promptTokens"]) if r["promptTokens"] not in (None, "None") else 0
                out_tok = int(r["completionTokens"]) if r["completionTokens"] not in (None, "None") else 0
                f.write(f"| {it} | {ph} | 1 | {in_tok:,} | {out_tok:,} | "
                        f"{in_tok+out_tok:,} | {secs:.1f} |\n")
            sub = iter_totals[it]
            f.write(f"| **{it} subtotal** |  | **{sub['turns']}** | "
                    f"**{sub['in']:,}** | **{sub['out']:,}** | "
                    f"**{sub['in']+sub['out']:,}** | **{sub['secs']:.1f}** |\n")
        f.write(f"| **Grand total** |  | **{grand['turns']}** | "
                f"**{grand['in']:,}** | **{grand['out']:,}** | "
                f"**{grand['in']+grand['out']:,}** | **{grand['secs']:.1f}** |\n\n")

        f.write("## Notes on cost characteristics\n\n")
        f.write("- **Prompt token re-billing dominates input cost.** The agent "
                "reuses the full prior-knowledge bundle (≈ 11 KB of ADD 3.0 + "
                "case study + iteration plan) as the system message on every "
                "call, and the per-iteration `MemorySaver` thread also forwards "
                "all earlier assistant outputs to the next phase. Continuation "
                "calls re-bill the system prompt as well. This is the main "
                "reason the per-iteration prompt-token totals dwarf the "
                "completion totals.\n")
        f.write("- **Completion tokens are bounded.** LiteLLM enforces a hard "
                "4096 completion-token cap on the anthropic route; the "
                "continue-on-length interceptor lets a single revise output "
                "exceed that limit by issuing additional model calls behind "
                "the scenes. Per iteration we typically see one or two "
                "continuations on the draft and revise phases.\n")
        f.write("- **Reflect phases are noticeably cheaper.** They inspect the "
                "preceding draft and emit a verdict table; ≈ 2–3 K completion "
                "tokens, no continuations triggered.\n")

    print(f"Wrote {out} ({out.stat().st_size:,} bytes)")


if __name__ == "__main__":
    main()

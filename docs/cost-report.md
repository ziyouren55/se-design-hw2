# Interaction Cost Analysis

_Source: `conversation-final.jsonl` — 12 model interactions captured._

_Run window: 2026-06-09T04:23:15+00:00 → 2026-06-09T04:42:35+00:00 (wall-clock 19.33 min)._

## Summary

| Item | Value |
|---|---|
| The way of completing the assignment | Single agent (sequential reasoning + self-reflection) |
| The LLM used | `anthropic--claude-4.6-sonnet` (via LiteLLM proxy) |
| Number of human interactions (turns) | **12** (4 iterations × 3 phases) |
| Token consumption | **289.0 K tokens** (prompt 224.3K + completion 64.7K) |
| Time cost | **19.33 min** end-to-end |

## Per-iteration / per-phase breakdown

Each row is one logical turn driven by `AddIterationsRunner`. If the model was cut off by the LiteLLM 4096-token completion ceiling, `ContinueOnLengthInterceptor` transparently issued continue-prompts and concatenated the fragments — those extra calls are already rolled into the prompt/completion counts of the row they belong to.

| Iteration | Phase | Turns | Prompt tok | Completion tok | Total tok | Phase secs |
|-----------|-------|-----:|-----------:|---------------:|----------:|----------:|
| iter1 | draft | 1 | 9,537 | 4,611 | 14,148 | 77.1 |
| iter1 | reflect | 1 | 7,322 | 2,351 | 9,673 | 46.2 |
| iter1 | revise | 1 | 23,386 | 7,120 | 30,506 | 121.1 |
| **iter1 subtotal** |  | **3** | **40,245** | **14,082** | **54,327** | **244.4** |
| iter2 | draft | 1 | 9,520 | 5,012 | 14,532 | 82.8 |
| iter2 | reflect | 1 | 7,715 | 2,292 | 10,007 | 44.0 |
| iter2 | revise | 1 | 42,261 | 8,439 | 50,700 | 149.1 |
| **iter2 subtotal** |  | **3** | **59,496** | **15,743** | **75,239** | **275.9** |
| iter3 | draft | 1 | 9,552 | 5,295 | 14,847 | 97.8 |
| iter3 | reflect | 1 | 8,014 | 2,900 | 10,914 | 57.0 |
| iter3 | revise | 1 | 44,985 | 9,300 | 54,285 | 169.3 |
| **iter3 subtotal** |  | **3** | **62,551** | **17,495** | **80,046** | **324.0** |
| iter4 | draft | 1 | 9,606 | 5,268 | 14,874 | 92.0 |
| iter4 | reflect | 1 | 8,014 | 2,694 | 10,708 | 56.3 |
| iter4 | revise | 1 | 44,364 | 9,466 | 53,830 | 166.9 |
| **iter4 subtotal** |  | **3** | **61,984** | **17,428** | **79,412** | **315.2** |
| **Grand total** |  | **12** | **224,276** | **64,748** | **289,024** | **1159.5** |

## Notes on cost characteristics

- **Prompt token re-billing dominates input cost.** The agent reuses the full prior-knowledge bundle (≈ 11 KB of ADD 3.0 + case study + iteration plan) as the system message on every call, and the per-iteration `MemorySaver` thread also forwards all earlier assistant outputs to the next phase. Continuation calls re-bill the system prompt as well. This is the main reason the per-iteration prompt-token totals dwarf the completion totals.
- **Completion tokens are bounded.** LiteLLM enforces a hard 4096 completion-token cap on the anthropic route; the continue-on-length interceptor lets a single revise output exceed that limit by issuing additional model calls behind the scenes. Per iteration we typically see one or two continuations on the draft and revise phases.
- **Reflect phases are noticeably cheaper.** They inspect the preceding draft and emit a verdict table; ≈ 2–3 K completion tokens, no continuations triggered.

#!/usr/bin/env python3
"""
Merge two ADD 3.0 conversation JSONL logs into one continuous log.

Use case: the first run of iter4/revise was truncated by max_tokens=4096.
We re-ran ONLY iter4 with max_tokens=8192. This script keeps iter1..iter3
from the first log and replaces iter4 with the second log.

Turn numbers are re-assigned 1..12 in the merged output.
"""
import argparse
import json
from pathlib import Path


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("--primary", required=True,
                   help="JSONL of the original full run (iter1..iter4 truncated)")
    p.add_argument("--override", required=True,
                   help="JSONL of the iter4-only re-run (replaces iter4 entries)")
    p.add_argument("--out", required=True, help="merged JSONL output path")
    args = p.parse_args()

    primary = [json.loads(line) for line in Path(args.primary).read_text(
        encoding="utf-8").splitlines() if line.strip()]
    override = [json.loads(line) for line in Path(args.override).read_text(
        encoding="utf-8").splitlines() if line.strip()]

    kept = [o for o in primary if o.get("iteration") != "iter4"]
    new4 = [o for o in override if o.get("iteration") == "iter4"]

    merged = kept + new4
    for i, obj in enumerate(merged, start=1):
        obj["turn"] = i

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8") as f:
        for obj in merged:
            f.write(json.dumps(obj, ensure_ascii=False) + "\n")

    print(f"Wrote {out} ({out.stat().st_size:,} bytes, {len(merged)} turns)")
    print("Iteration breakdown:")
    from collections import Counter
    c = Counter((o["iteration"], o["phase"]) for o in merged)
    for (it, ph), n in sorted(c.items()):
        print(f"  {it} / {ph:<8} : {n}")


if __name__ == "__main__":
    main()

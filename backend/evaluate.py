"""
ScamShield Stage 1 – Evaluation, Logging, Comparison & Rollback Script

Usage examples:
  python evaluate.py --note "baseline"
  python evaluate.py --dataset tuning --repeats 3 --note "Round 1: fix KYC rule"
  python evaluate.py --compare 1 2
  python evaluate.py --history
  python evaluate.py --rollback 1
  python evaluate.py --mark 2 --decision KEEP --reason "Accuracy +4.8%, zero regressions"
  python evaluate.py --dataset holdout --note "final honest test"
  python evaluate.py --dataset holdout --skip-clean-llm --note "final test skip-LLM"
"""

from __future__ import annotations
import argparse
import csv
import json
import shutil
import subprocess
import sys
from datetime import datetime
from pathlib import Path

from pipeline.combiner import analyze_message

# Ensure Hindi/UTF-8 text prints cleanly on Windows terminals
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "test_data"
PIPELINE_DIR = BASE_DIR / "pipeline"
RUNS_DIR = BASE_DIR / "runs"
SNAPSHOTS_DIR = RUNS_DIR / "snapshots"
LOG_JSON = RUNS_DIR / "eval_log.json"
LOG_CSV = RUNS_DIR / "eval_log.csv"

PIPELINE_FILES = ["rules.py", "url_checks.py", "llm_analysis.py", "combiner.py"]


def _load_dataset(dataset_name: str) -> list[dict]:
    csv_path = DATA_DIR / f"{dataset_name}.csv"
    if not csv_path.exists():
        raise FileNotFoundError(f"Dataset not found: {csv_path}")

    rows: list[dict] = []
    with csv_path.open("r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        for idx, row in enumerate(reader, start=1):
            label = row["label"].strip().lower()
            if label not in ("scam", "safe"):
                raise ValueError(f"Row {idx} in {csv_path.name} has invalid label: {label!r}")
            rows.append({
                "id": idx,
                "message": row["message"].strip(),
                "label": label,
            })
    return rows


def _load_log() -> list[dict]:
    if not LOG_JSON.exists():
        return []
    with LOG_JSON.open("r", encoding="utf-8") as f:
        return json.load(f)


def _save_log(runs: list[dict]) -> None:
    RUNS_DIR.mkdir(parents=True, exist_ok=True)
    with LOG_JSON.open("w", encoding="utf-8") as f:
        json.dump(runs, f, ensure_ascii=False, indent=2)

    fieldnames = [
        "run_number", "timestamp", "dataset", "note", "repeats",
        "skip_clean_llm", "total", "accuracy", "recall",
        "false_alarm_rate", "avg_seconds", "wrong_count",
        "decision", "decision_reason", "git_commit", "snapshot_dir",
    ]
    with LOG_CSV.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for r in runs:
            m = r["metrics"]
            writer.writerow({
                "run_number": r["run_number"],
                "timestamp": r["timestamp"],
                "dataset": r["dataset"],
                "note": r["note"],
                "repeats": r["repeats"],
                "skip_clean_llm": r["skip_clean_llm"],
                "total": m["total"],
                "accuracy": f"{m['accuracy']:.2f}%",
                "recall": f"{m['recall']:.2f}%",
                "false_alarm_rate": f"{m['false_alarm_rate']:.2f}%",
                "avg_seconds": f"{m['avg_seconds']:.3f}",
                "wrong_count": len(r["wrong_messages"]),
                "decision": r.get("decision", ""),
                "decision_reason": r.get("decision_reason", ""),
                "git_commit": r.get("git_commit") or "",
                "snapshot_dir": r["snapshot_dir"],
            })


def _get_git_commit() -> str | None:
    try:
        res = subprocess.run(
            ["git", "-C", str(BASE_DIR.parent), "rev-parse", "--short", "HEAD"],
            capture_output=True, text=True, timeout=3,
        )
        if res.returncode == 0:
            return res.stdout.strip()
    except Exception:
        pass
    return None


def _snapshot_pipeline(run_number: int) -> str:
    snap_dir = SNAPSHOTS_DIR / f"run_{run_number:03d}"
    snap_dir.mkdir(parents=True, exist_ok=True)
    for fname in PIPELINE_FILES:
        src = PIPELINE_DIR / fname
        if src.exists():
            shutil.copy2(src, snap_dir / fname)
    return str(snap_dir.relative_to(BASE_DIR))


def _is_warning_raised(verdict: str) -> bool:
    """Both 'suspicious' and 'scam' count as a warning raised."""
    return verdict in ("suspicious", "scam")


def _compute_metrics(outcomes: list[dict]) -> dict:
    total = len(outcomes)
    scams = [o for o in outcomes if o["label"] == "scam"]
    safes = [o for o in outcomes if o["label"] == "safe"]

    correct = sum(1 for o in outcomes if o["is_correct"])
    scams_caught = sum(1 for o in scams if o["is_correct"])
    false_alarms = sum(1 for o in safes if not o["is_correct"])
    avg_sec = sum(o["elapsed_seconds"] for o in outcomes) / total if total else 0.0

    return {
        "total": total,
        "scam_total": len(scams),
        "safe_total": len(safes),
        "correct": correct,
        "scams_caught": scams_caught,
        "false_alarms": false_alarms,
        "accuracy": (correct / total * 100) if total else 0.0,
        "recall": (scams_caught / len(scams) * 100) if scams else 0.0,
        "false_alarm_rate": (false_alarms / len(safes) * 100) if safes else 0.0,
        "avg_seconds": avg_sec,
    }


def _evaluate_once(rows: list[dict], skip_clean_llm: bool) -> tuple[dict, list[dict]]:
    outcomes: list[dict] = []
    for row in rows:
        res = analyze_message(row["message"], skip_clean_llm=skip_clean_llm)
        verdict = res["verdict"]
        warning = _is_warning_raised(verdict)
        is_correct = (warning and row["label"] == "scam") or (not warning and row["label"] == "safe")

        outcomes.append({
            "id": row["id"],
            "message": row["message"],
            "label": row["label"],
            "verdict": verdict,
            "confidence": res.get("confidence", 0),
            "scam_type": res.get("scam_type"),
            "red_flags": res.get("red_flags", []),
            "tier1_score": res.get("tier1_score", 0),
            "tier2_score": res.get("tier2_score", 0),
            "llm_skipped": res.get("llm_skipped", False),
            "elapsed_seconds": res.get("elapsed_seconds", 0.0),
            "is_correct": is_correct,
        })
    return _compute_metrics(outcomes), outcomes


def cmd_run(args: argparse.Namespace) -> None:
    rows = _load_dataset(args.dataset)
    runs = _load_log()
    run_number = (runs[-1]["run_number"] + 1) if runs else 1

    print(
        f"\nRunning evaluation #{run_number} on '{args.dataset}' "
        f"({len(rows)} messages, repeats={args.repeats}, skip_clean_llm={args.skip_clean_llm})..."
    )

    repeat_metrics: list[dict] = []
    all_repeat_outcomes: list[list[dict]] = []

    for rep in range(1, args.repeats + 1):
        if args.repeats > 1:
            print(f"  -- Repeat {rep}/{args.repeats} --")
        m, outcomes = _evaluate_once(rows, args.skip_clean_llm)
        repeat_metrics.append(m)
        all_repeat_outcomes.append(outcomes)
        if args.repeats > 1:
            print(
                f"     Accuracy: {m['accuracy']:.1f}% | Recall: {m['recall']:.1f}% | "
                f"False Alarm: {m['false_alarm_rate']:.1f}% | Avg Time: {m['avg_seconds']:.2f}s"
            )

    # Average metrics across repeats
    n = len(repeat_metrics)
    avg_metrics = {
        "total": repeat_metrics[0]["total"],
        "scam_total": repeat_metrics[0]["scam_total"],
        "safe_total": repeat_metrics[0]["safe_total"],
        "accuracy": sum(m["accuracy"] for m in repeat_metrics) / n,
        "recall": sum(m["recall"] for m in repeat_metrics) / n,
        "false_alarm_rate": sum(m["false_alarm_rate"] for m in repeat_metrics) / n,
        "avg_seconds": sum(m["avg_seconds"] for m in repeat_metrics) / n,
    }

    # Aggregate per-message correctness (majority pass across repeats)
    per_message: list[dict] = []
    for idx in range(len(rows)):
        samples = [all_repeat_outcomes[r][idx] for r in range(n)]
        pass_count = sum(1 for s in samples if s["is_correct"])
        majority_correct = pass_count > (n / 2)
        # Pick a representative failing sample if majority failed, else last sample
        rep_sample = next((s for s in samples if not s["is_correct"]), samples[-1]) if not majority_correct else samples[-1]
        per_message.append({
            "id": rep_sample["id"],
            "message": rep_sample["message"],
            "label": rep_sample["label"],
            "verdict": rep_sample["verdict"],
            "confidence": rep_sample["confidence"],
            "red_flags": rep_sample["red_flags"],
            "tier1_score": rep_sample["tier1_score"],
            "tier2_score": rep_sample["tier2_score"],
            "pass_count": pass_count,
            "repeats": n,
            "is_correct": majority_correct,
            "verdicts_across_repeats": [s["verdict"] for s in samples],
        })

    wrong_messages = [p for p in per_message if not p["is_correct"]]
    flaky_messages = [p for p in per_message if 0 < p["pass_count"] < n]

    # Save per-run detailed results CSV
    results_csv = BASE_DIR / f"results_run_{run_number:03d}.csv"
    with results_csv.open("w", encoding="utf-8", newline="") as f:
        fieldnames = [
            "id", "label", "verdict", "is_correct", "pass_count", "repeats",
            "confidence", "tier1_score", "tier2_score", "red_flags", "message",
        ]
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for p in per_message:
            writer.writerow({
                "id": p["id"],
                "label": p["label"],
                "verdict": p["verdict"],
                "is_correct": p["is_correct"],
                "pass_count": p["pass_count"],
                "repeats": p["repeats"],
                "confidence": p["confidence"],
                "tier1_score": p["tier1_score"],
                "tier2_score": p["tier2_score"],
                "red_flags": " | ".join(p["red_flags"]),
                "message": p["message"],
            })

    # Snapshot pipeline files and save log
    snap_dir = _snapshot_pipeline(run_number)
    run_entry = {
        "run_number": run_number,
        "timestamp": datetime.now().isoformat(timespec="seconds"),
        "dataset": args.dataset,
        "note": args.note,
        "repeats": args.repeats,
        "skip_clean_llm": args.skip_clean_llm,
        "git_commit": _get_git_commit(),
        "snapshot_dir": snap_dir,
        "results_csv": results_csv.name,
        "metrics": avg_metrics,
        "wrong_messages": wrong_messages,
        "per_message": per_message,
        "decision": "",
        "decision_reason": "",
    }
    runs.append(run_entry)
    _save_log(runs)

    # Print summary
    print("\n" + "=" * 64)
    print(f"RUN #{run_number} SUMMARY ({args.dataset} | note: {args.note})")
    print("=" * 64)
    print(f"Total tested      : {avg_metrics['total']} ({avg_metrics['scam_total']} scam, {avg_metrics['safe_total']} safe)")
    print(f"Accuracy          : {avg_metrics['accuracy']:.2f}%")
    print(f"Scams caught (Rec): {avg_metrics['recall']:.2f}%")
    print(f"False-alarm rate  : {avg_metrics['false_alarm_rate']:.2f}%")
    print(f"Avg time / msg    : {avg_metrics['avg_seconds']:.3f}s")
    print(f"Snapshot saved    : {snap_dir}")
    print(f"Results CSV       : {results_csv.name}")

    if flaky_messages:
        print(f"\nFlaky across {n} repeats ({len(flaky_messages)}):")
        for f_msg in flaky_messages:
            print(f"  [#{f_msg['id']} {f_msg['label']}] passed {f_msg['pass_count']}/{n} -> {f_msg['verdicts_across_repeats']} | {f_msg['message'][:70]}...")

    if wrong_messages:
        missed = [w for w in wrong_messages if w["label"] == "scam"]
        false_al = [w for w in wrong_messages if w["label"] == "safe"]
        print(f"\nWRONG RESULTS ({len(wrong_messages)}: {len(missed)} missed scams, {len(false_al)} false alarms)")
        print("-" * 64)
        for w in wrong_messages:
            kind = "MISSED SCAM" if w["label"] == "scam" else "FALSE ALARM"
            print(f"[#{w['id']} {kind}] verdict={w['verdict']} (conf={w['confidence']}%, T1={w['tier1_score']}, T2={w['tier2_score']})")
            print(f"  Msg  : {w['message']}")
            print(f"  Flags: {w['red_flags']}")
    else:
        print("\nZero wrong results!")
    print("=" * 64 + "\n")


def cmd_compare(run_a_num: int, run_b_num: int) -> None:
    runs = _load_log()
    by_num = {r["run_number"]: r for r in runs}
    if run_a_num not in by_num or run_b_num not in by_num:
        print(f"Error: Run #{run_a_num} or #{run_b_num} not found in log.")
        sys.exit(1)

    ra, rb = by_num[run_a_num], by_num[run_b_num]
    if ra["dataset"] != rb["dataset"]:
        print(f"Warning: Comparing different datasets ({ra['dataset']} vs {rb['dataset']}).")

    ma, mb = ra["metrics"], rb["metrics"]

    def _delta(val_b: float, val_a: float, unit: str = "%") -> str:
        d = val_b - val_a
        sign = "+" if d >= 0 else ""
        return f"{sign}{d:.2f}{unit}"

    print("\n" + "=" * 68)
    print(f"COMPARE: Run #{run_a_num} ({ra['note']})  vs  Run #{run_b_num} ({rb['note']})")
    print("=" * 68)
    print(f"{'Metric':<22} {'Run #' + str(run_a_num):>14} {'Run #' + str(run_b_num):>14} {'Delta':>14}")
    print("-" * 68)
    print(f"{'Accuracy':<22} {ma['accuracy']:>13.2f}% {mb['accuracy']:>13.2f}% {_delta(mb['accuracy'], ma['accuracy']):>14}")
    print(f"{'Scams caught (Recall)':<22} {ma['recall']:>13.2f}% {mb['recall']:>13.2f}% {_delta(mb['recall'], ma['recall']):>14}")
    print(f"{'False-alarm rate':<22} {ma['false_alarm_rate']:>13.2f}% {mb['false_alarm_rate']:>13.2f}% {_delta(mb['false_alarm_rate'], ma['false_alarm_rate']):>14}")
    print(f"{'Avg seconds / msg':<22} {ma['avg_seconds']:>13.3f}s {mb['avg_seconds']:>13.3f}s {_delta(mb['avg_seconds'], ma['avg_seconds'], 's'):>14}")

    map_a = {p["id"]: p for p in ra["per_message"]}
    map_b = {p["id"]: p for p in rb["per_message"]}

    fixed = [map_b[i] for i in map_b if i in map_a and not map_a[i]["is_correct"] and map_b[i]["is_correct"]]
    regressed = [map_b[i] for i in map_b if i in map_a and map_a[i]["is_correct"] and not map_b[i]["is_correct"]]
    still_wrong = [map_b[i] for i in map_b if i in map_a and not map_a[i]["is_correct"] and not map_b[i]["is_correct"]]

    print(f"\nFIXED ({len(fixed)}):")
    for item in fixed:
        print(f"  + [#{item['id']} {item['label']}] {map_a[item['id']]['verdict']} -> {item['verdict']} | {item['message'][:80]}")

    print(f"\nREGRESSIONS / NEWLY BROKEN ({len(regressed)}):")
    for item in regressed:
        print(f"  ! [#{item['id']} {item['label']}] {map_a[item['id']]['verdict']} -> {item['verdict']} | {item['message'][:80]}")

    print(f"\nStill wrong in both: {len(still_wrong)}")
    print("=" * 68 + "\n")


def cmd_history() -> None:
    runs = _load_log()
    if not runs:
        print("No evaluation runs logged yet.")
        return

    print("\n" + "=" * 96)
    print(f"{'Run':<5} {'Dataset':<9} {'Acc':>7} {'Recall':>8} {'FA Rate':>8} {'Time':>7} {'Wrong':>6} {'Decision':<10} {'Note'}")
    print("-" * 96)
    for r in runs:
        m = r["metrics"]
        print(
            f"#{r['run_number']:<4} {r['dataset']:<9} "
            f"{m['accuracy']:>6.1f}% {m['recall']:>7.1f}% {m['false_alarm_rate']:>7.1f}% "
            f"{m['avg_seconds']:>6.2f}s {len(r['wrong_messages']):>6} "
            f"{(r.get('decision') or '-'):<10} {r['note']}"
        )
    print("=" * 96 + "\n")


def cmd_rollback(run_number: int) -> None:
    runs = _load_log()
    target = next((r for r in runs if r["run_number"] == run_number), None)
    if not target:
        print(f"Error: Run #{run_number} not found.")
        sys.exit(1)

    snap_dir = BASE_DIR / target["snapshot_dir"]
    if not snap_dir.exists():
        print(f"Error: Snapshot folder not found: {snap_dir}")
        sys.exit(1)

    for fname in PIPELINE_FILES:
        src = snap_dir / fname
        if src.exists():
            shutil.copy2(src, PIPELINE_DIR / fname)
    print(f"Rolled back pipeline files to Run #{run_number} snapshot ({target['snapshot_dir']}).")


def cmd_mark_decision(run_number: int, decision: str, reason: str) -> None:
    runs = _load_log()
    target = next((r for r in runs if r["run_number"] == run_number), None)
    if not target:
        print(f"Error: Run #{run_number} not found.")
        sys.exit(1)
    target["decision"] = decision
    target["decision_reason"] = reason
    _save_log(runs)
    print(f"Recorded decision for Run #{run_number}: {decision} ({reason})")


def main() -> None:
    parser = argparse.ArgumentParser(description="ScamShield evaluation and improvement loop tool")
    parser.add_argument("--dataset", choices=["tuning", "holdout"], default="tuning",
                        help="Which dataset to evaluate (default: tuning)")
    parser.add_argument("--note", default="run", help="Short description of the change for this run")
    parser.add_argument("--repeats", type=int, default=1, help="Number of times to run and average (e.g. 3)")
    parser.add_argument("--skip-clean-llm", action="store_true",
                        help="Skip LLM when Tier 1 finds no flags and no URLs")
    parser.add_argument("--compare", nargs=2, type=int, metavar=("RUN_A", "RUN_B"),
                        help="Compare two logged runs side by side")
    parser.add_argument("--history", action="store_true", help="List all logged runs")
    parser.add_argument("--rollback", type=int, metavar="RUN_NUM",
                        help="Restore pipeline code from a saved run snapshot")
    parser.add_argument("--mark", type=int, metavar="RUN_NUM", help="Record KEEP/ROLLBACK decision on a run")
    parser.add_argument("--decision", choices=["KEEP", "ROLLBACK", "BASELINE"], help="Decision for --mark")
    parser.add_argument("--reason", default="", help="Reason for --mark decision")

    args = parser.parse_args()

    if args.compare:
        cmd_compare(args.compare[0], args.compare[1])
    elif args.history:
        cmd_history()
    elif args.rollback is not None:
        cmd_rollback(args.rollback)
    elif args.mark is not None:
        if not args.decision:
            parser.error("--mark requires --decision")
        cmd_mark_decision(args.mark, args.decision, args.reason)
    else:
        cmd_run(args)


if __name__ == "__main__":
    main()

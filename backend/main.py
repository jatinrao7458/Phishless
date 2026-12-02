"""
ScamShield Stage 1 – Interactive Terminal Tester
Paste any SMS or WhatsApp message to get a verdict, reasons, advice, and timing.
"""

from __future__ import annotations
from pipeline.combiner import analyze_message

_VERDICT_LABELS = {
    "safe": "✅ SAFE",
    "suspicious": "⚠️ SUSPICIOUS",
    "scam": "🚨 SCAM",
}


def _print_result(result: dict) -> None:
    verdict = result["verdict"]
    label = _VERDICT_LABELS.get(verdict, verdict.upper())

    print("\n" + "-" * 60)
    print(f"VERDICT    : {label} (confidence: {result['confidence']}%)")
    if result.get("scam_type"):
        print(f"SCAM TYPE  : {result['scam_type']}")

    flags = result.get("red_flags") or []
    if flags:
        print("REASONS    :")
        for flag in flags:
            print(f"  - {flag}")
    else:
        print("REASONS    : None detected")

    print(f"EXPLAIN EN : {result['explanation_en']}")
    print(f"EXPLAIN HI : {result['explanation_hi']}")
    print(f"ADVICE     : {result['advice']}")
    print(
        f"DETAILS    : Tier1={result['tier1_score']}/100 | "
        f"Tier2={result['tier2_score']}/100 | "
        f"Time={result['elapsed_seconds']}s"
    )
    print("-" * 60 + "\n")


def main() -> None:
    print("ScamShield — SMS & WhatsApp Analyzer (Stage 1)")
    print("Paste a message and press Enter. Type 'q' to quit.\n")

    while True:
        try:
            message = input("Message> ").strip()
        except (KeyboardInterrupt, EOFError):
            print("\nExiting.")
            break

        if message.lower() in {"q", "quit", "exit"}:
            print("Exiting.")
            break
        if not message:
            continue

        result = analyze_message(message)
        _print_result(result)


if __name__ == "__main__":
    main()

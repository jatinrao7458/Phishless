from pipeline.rules import run_rules

tests = [
    ("Dear Customer, your KYC has expired. Account will be blocked. Click the link: http://sbi-kyc-update.xyz", "scam - KYC + block + link"),
    ("Your OTP is 452871. Do NOT share this OTP with anyone. Valid for 10 minutes. -SBI", "safe - real OTP"),
    ("Install AnyDesk and share the 9-digit code with our executive to process your refund.", "scam - AnyDesk + refund"),
]

for msg, label in tests:
    r = run_rules(msg)
    print(f"[{label}]")
    print(f"  score={r['risk_score']}  flags={r['flags']}")
    print(f"  urls={r['urls']}")
    print()

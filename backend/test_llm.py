import json
from pipeline.llm_analysis import run_llm_analysis

# Simulate what Tier 1 and Tier 2 would pass in
tier1_scam = {"risk_score": 55, "flags": ["Fake KYC update demand", "Urgency pressure"], "urls": ["http://sbi-kyc.xyz"], "skip_llm": False}
tier2_scam = {"link_risk_score": 85, "flags": ["Lookalike domain — pretends to be SBI"], "safe_browsing_hit": False, "checked_urls": ["http://sbi-kyc.xyz"]}

tier1_safe = {"risk_score": 0, "flags": [], "urls": [], "skip_llm": True}
tier2_safe = {"link_risk_score": 0, "flags": [], "safe_browsing_hit": False, "checked_urls": []}

tests = [
    (
        "Dear Customer, your SBI KYC has expired. Your account will be blocked in 24 hours. Update now: http://sbi-kyc.xyz",
        tier1_scam, tier2_scam, "SCAM - KYC threat"
    ),
    (
        "Your OTP is 738291. Do NOT share this OTP with anyone. Valid for 10 mins. -SBI",
        tier1_safe, tier2_safe, "SAFE - real OTP"
    ),
    (
        "Papa please help, mera phone toot gaya. Yeh mera new number hai. Mujhe abhi 5000 chahiye, emergency hai.",
        tier1_safe, tier2_safe, "SCAM - family impersonation (no keywords!)"
    ),
]

for msg, t1, t2, label in tests:
    print(f"\n{'='*60}")
    print(f"TEST: {label}")
    print(f"MSG: {msg[:80]}...")
    result = run_llm_analysis(msg, t1, t2)
    print(json.dumps(result, ensure_ascii=False, indent=2))

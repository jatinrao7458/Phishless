from pipeline.url_checks import run_url_checks

test_cases = [
    (["http://sbi-kyc-update.xyz/verify"],           "Fake SBI lookalike + bad TLD + HTTP"),
    (["https://bit.ly/3xFakeLink"],                  "Shortener link"),
    (["https://onlinesbi.sbi/portal/Login.htm"],     "Real SBI domain — should be clean"),
    (["http://paytm-cashback2024.in/claim"],         "Paytm lookalike + digits + HTTP"),
]

for urls, label in test_cases:
    r = run_url_checks(urls)
    print(f"[{label}]")
    print(f"  link_risk_score = {r['link_risk_score']}")
    print(f"  safe_browsing_hit = {r['safe_browsing_hit']}")
    for f in r["flags"]:
        print(f"  ⚑ {f}")
    print()

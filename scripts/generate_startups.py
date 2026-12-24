#!/usr/bin/env python3
from __future__ import annotations
"""
Generates Room-DB-ready Startup seed & weekly valuation data (Jan 2020 - Dec 2026):
- data/startups.json
- data/startups.csv
- data/weekly_startup_data.csv (35 startups x 365 weeks)
All names are fictitious, grounded in real 2020-2026 regional startup trajectories.
"""

import csv
import json
import os
import random
from datetime import datetime

OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
MKT_CSV = os.path.join(OUT_DIR, "weekly_market_data.csv")

# 35 Startups (5 per country), each with semi-annual valuation index anchors (2020..2026)
# representing real-world 2020-2026 outcomes with fictitious names.
STARTUPS = [
    # UNITED STATES (5)
    ("ST_US_01", "CortexAI Labs", "US", "AI", 15_000_000, 5.0, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.8), ("2022-06-01", 2.5), ("2023-06-01", 6.2), ("2024-06-01", 10.5), ("2025-06-01", 14.0), ("2026-12-21", 16.5)]),
    ("ST_US_02", "PayRail US", "US", "FINTECH", 10_000_000, 3.0, 4, "DOWN_ROUND_RECOVERY",
     [("2020-01-01", 1.0), ("2021-06-01", 2.6), ("2022-12-01", 1.4), ("2023-12-01", 1.5), ("2024-12-01", 2.1), ("2025-12-01", 2.5), ("2026-12-21", 2.8)]),
    ("ST_US_03", "OrbitLift Aerospace", "US", "DEEPTECH", 20_000_000, 4.0, 5, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.9), ("2022-12-01", 2.7), ("2023-12-01", 3.6), ("2024-12-01", 5.2), ("2025-12-01", 6.4), ("2026-12-21", 7.2)]),
    ("ST_US_04", "VoltDrive Motors", "US", "EV_CLIMATE", 8_000_000, 3.5, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 2.9), ("2022-06-01", 1.2), ("2023-06-01", 0.45), ("2024-06-01", 0.05), ("2025-06-01", 0.0), ("2026-12-21", 0.0)]),
    ("ST_US_05", "GeneScope Bio", "US", "BIOTECH", 6_000_000, 3.0, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 2.4), ("2022-06-01", 0.8), ("2023-06-01", 0.35), ("2024-06-01", 0.15), ("2025-06-01", 0.08), ("2026-12-21", 0.05)]),

    # INDIA (5)
    ("ST_IN_01", "PayPulse India", "INDIA", "FINTECH", 5_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.8), ("2022-12-01", 2.1), ("2023-12-01", 2.4), ("2024-12-01", 2.7), ("2025-12-01", 3.0), ("2026-12-21", 3.3)]),
    ("ST_IN_02", "SwiftCart India", "INDIA", "QUICK_COMMERCE", 4_000_000, 4.5, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.6), ("2022-12-01", 2.3), ("2023-12-01", 3.4), ("2024-12-01", 5.8), ("2025-12-01", 7.2), ("2026-12-21", 8.1)]),
    ("ST_IN_03", "MerchantFlow India", "INDIA", "FINTECH", 3_500_000, 3.0, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 2.2), ("2022-12-01", 2.0), ("2023-12-01", 2.2), ("2024-12-01", 2.5), ("2025-12-01", 2.8), ("2026-12-21", 3.1)]),
    ("ST_IN_04", "LearnSphere India", "INDIA", "EDTECH", 5_000_000, 3.5, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-12-01", 2.2), ("2022-12-01", 1.1), ("2023-12-01", 0.25), ("2024-12-01", 0.02), ("2025-12-01", 0.0), ("2026-12-21", 0.0)]),
    ("ST_IN_05", "PromptForge India", "INDIA", "AI", 2_500_000, 4.0, 3, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-12-01", 1.9), ("2022-12-01", 2.1), ("2023-12-01", 1.5), ("2024-12-01", 0.8), ("2025-12-01", 0.15), ("2026-12-21", 0.10)]),

    # UNITED KINGDOM (5)
    ("ST_UK_01", "NeoVault UK", "UK", "FINTECH", 10_000_000, 4.0, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-06-01", 3.2), ("2022-12-01", 2.4), ("2023-12-01", 3.1), ("2024-12-01", 4.8), ("2025-12-01", 5.6), ("2026-12-21", 6.2)]),
    ("ST_UK_02", "SiliconWave UK", "UK", "AI", 8_000_000, 3.5, 4, "DOWN_ROUND_RECOVERY",
     [("2020-01-01", 1.0), ("2021-06-01", 1.6), ("2022-12-01", 1.1), ("2023-12-01", 0.7), ("2024-12-01", 0.65), ("2025-12-01", 0.75), ("2026-12-21", 0.85)]),
    ("ST_UK_03", "FinBridge London", "UK", "FINTECH", 5_000_000, 3.0, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.7), ("2022-12-01", 1.5), ("2023-12-01", 1.8), ("2024-12-01", 2.3), ("2025-12-01", 2.7), ("2026-12-21", 3.0)]),
    ("ST_UK_04", "UrbanVan UK", "UK", "EV_CLIMATE", 6_000_000, 3.5, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 2.5), ("2022-12-01", 0.7), ("2023-12-01", 0.2), ("2024-06-01", 0.0), ("2025-06-01", 0.0), ("2026-12-21", 0.0)]),
    ("ST_UK_05", "DirectCart UK", "UK", "QUICK_COMMERCE", 3_000_000, 3.0, 3, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 1.8), ("2022-12-01", 0.9), ("2023-12-01", 0.45), ("2024-12-01", 0.25), ("2025-12-01", 0.20), ("2026-12-21", 0.15)]),

    # GERMANY (5)
    ("ST_DE_01", "ProcessMind DE", "GERMANY", "SAAS", 10_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 2.4), ("2022-12-01", 2.1), ("2023-12-01", 2.3), ("2024-12-01", 2.7), ("2025-12-01", 3.1), ("2026-12-21", 3.4)]),
    ("ST_DE_02", "AegisShield AI", "GERMANY", "DEFENSE_AI", 8_000_000, 4.5, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.4), ("2022-12-01", 2.8), ("2023-12-01", 4.5), ("2024-12-01", 6.8), ("2025-12-01", 8.5), ("2026-12-21", 9.6)]),
    ("ST_DE_03", "EuroCell Battery", "GERMANY", "EV_CLIMATE", 12_000_000, 4.0, 5, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 2.1), ("2022-12-01", 2.4), ("2023-12-01", 1.6), ("2024-12-01", 0.30), ("2025-12-01", 0.05), ("2026-12-21", 0.0)]),
    ("ST_DE_04", "BerlinBank Tech", "GERMANY", "FINTECH", 6_000_000, 3.0, 4, "DOWN_ROUND_RECOVERY",
     [("2020-01-01", 1.0), ("2021-06-01", 2.3), ("2022-12-01", 1.3), ("2023-12-01", 1.2), ("2024-12-01", 1.6), ("2025-12-01", 2.0), ("2026-12-21", 2.3)]),
    ("ST_DE_05", "AeroShuttle Munich", "GERMANY", "DEEPTECH", 5_000_000, 3.5, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 1.9), ("2022-12-01", 0.8), ("2023-12-01", 0.4), ("2024-12-01", 0.15), ("2025-12-01", 0.0), ("2026-12-21", 0.0)]),

    # SINGAPORE (5)
    ("ST_SG_01", "SeaRide SuperApp", "SINGAPORE", "QUICK_COMMERCE", 8_000_000, 3.0, 4, "DOWN_ROUND_RECOVERY",
     [("2020-01-01", 1.0), ("2021-12-01", 2.2), ("2022-12-01", 0.75), ("2023-12-01", 0.80), ("2024-12-01", 1.15), ("2025-12-01", 1.35), ("2026-12-21", 1.50)]),
    ("ST_SG_02", "CrossPay ASEAN", "SINGAPORE", "FINTECH", 5_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.7), ("2022-12-01", 2.0), ("2023-12-01", 2.5), ("2024-12-01", 3.1), ("2025-12-01", 3.6), ("2026-12-21", 4.0)]),
    ("ST_SG_03", "ChainVault SG", "SINGAPORE", "WEB3", 4_000_000, 5.0, 3, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-12-01", 3.8), ("2022-12-01", 0.45), ("2023-12-01", 0.15), ("2024-12-01", 0.10), ("2025-12-01", 0.05), ("2026-12-21", 0.05)]),
    ("ST_SG_04", "CargoLink Asia", "SINGAPORE", "SAAS", 4_500_000, 3.0, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.6), ("2022-12-01", 1.8), ("2023-12-01", 2.0), ("2024-12-01", 2.2), ("2025-12-01", 2.5), ("2026-12-21", 2.7)]),
    ("ST_SG_05", "BioSense Labs SG", "SINGAPORE", "BIOTECH", 3_500_000, 3.5, 4, "DOWN_ROUND_RECOVERY",
     [("2020-01-01", 1.0), ("2021-06-01", 1.9), ("2022-12-01", 1.4), ("2023-12-01", 1.1), ("2024-12-01", 1.3), ("2025-12-01", 1.6), ("2026-12-21", 1.8)]),

    # AUSTRALIA (5)
    ("ST_AU_01", "DesignCloud AU", "AUSTRALIA", "SAAS", 10_000_000, 4.0, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-09-01", 3.5), ("2022-12-01", 2.8), ("2023-12-01", 3.2), ("2024-12-01", 3.8), ("2025-12-01", 4.3), ("2026-12-21", 4.8)]),
    ("ST_AU_02", "BorderFX AU", "AUSTRALIA", "FINTECH", 6_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.9), ("2022-12-01", 2.2), ("2023-12-01", 2.6), ("2024-12-01", 3.1), ("2025-12-01", 3.5), ("2026-12-21", 3.9)]),
    ("ST_AU_03", "HomeBid PropTech", "AUSTRALIA", "SAAS", 3_000_000, 3.0, 3, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-06-01", 2.1), ("2022-12-01", 0.9), ("2023-12-01", 0.4), ("2024-12-01", 0.2), ("2025-12-01", 0.1), ("2026-12-21", 0.1)]),
    ("ST_AU_04", "GridStore Energy", "AUSTRALIA", "EV_CLIMATE", 5_000_000, 3.0, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.4), ("2022-12-01", 1.6), ("2023-12-01", 1.9), ("2024-12-01", 2.2), ("2025-12-01", 2.5), ("2026-12-21", 2.8)]),
    ("ST_AU_05", "MedScan AI AU", "AUSTRALIA", "AI", 4_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.5), ("2022-12-01", 1.8), ("2023-12-01", 2.3), ("2024-12-01", 2.9), ("2025-12-01", 3.4), ("2026-12-21", 3.7)]),

    # CHINA (5)
    ("ST_CN_01", "GlobalMart CN", "CHINA", "QUICK_COMMERCE", 12_000_000, 4.5, 4, "BREAKOUT_WINNER",
     [("2020-01-01", 1.0), ("2021-06-01", 2.2), ("2022-12-01", 3.4), ("2023-12-01", 5.2), ("2024-12-01", 6.4), ("2025-12-01", 7.1), ("2026-12-21", 7.6)]),
    ("ST_CN_02", "SinoChip Foundry", "CHINA", "DEEPTECH", 15_000_000, 4.0, 5, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 1.8), ("2022-12-01", 2.3), ("2023-12-01", 2.9), ("2024-12-01", 3.5), ("2025-12-01", 4.1), ("2026-12-21", 4.5)]),
    ("ST_CN_03", "DriveBot Auto", "CHINA", "EV_CLIMATE", 10_000_000, 3.5, 4, "STEADY_COMPOUNDER",
     [("2020-01-01", 1.0), ("2021-06-01", 2.1), ("2022-12-01", 2.0), ("2023-12-01", 2.4), ("2024-12-01", 2.8), ("2025-12-01", 3.2), ("2026-12-21", 3.5)]),
    ("ST_CN_04", "TutorCloud CN", "CHINA", "EDTECH", 6_000_000, 3.5, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2021-03-01", 1.6), ("2021-09-01", 0.15), ("2022-12-01", 0.08), ("2023-12-01", 0.05), ("2025-12-01", 0.05), ("2026-12-21", 0.05)]),
    ("ST_CN_05", "MicroLend CN", "CHINA", "FINTECH", 7_000_000, 3.0, 4, "ZIRP_COLLAPSE",
     [("2020-01-01", 1.0), ("2020-10-01", 1.8), ("2021-06-01", 0.7), ("2022-12-01", 0.45), ("2023-12-01", 0.40), ("2025-12-01", 0.42), ("2026-12-21", 0.45)]),
]


def load_canonical_weeks() -> list[str]:
    weeks = set()
    with open(MKT_CSV, "r") as f:
        r = csv.DictReader(f)
        for row in r:
            if row["instrument_id"] == "US_IDX_SP500":
                weeks.add(row["week_date"])
    return sorted(weeks)


def interpolate_anchors(anchors: list[tuple[str, float]], weeks: list[str], seed: int) -> list[float]:
    rng = random.Random(seed)
    pts = [(datetime.strptime(d, "%Y-%m-%d").timestamp(), v) for d, v in anchors]
    vals = []
    for wdate in weeks:
        ts = datetime.strptime(wdate, "%Y-%m-%d").timestamp()
        if ts <= pts[0][0]:
            base = pts[0][1]
        elif ts >= pts[-1][0]:
            base = pts[-1][1]
        else:
            base = pts[0][1]
            for i in range(len(pts) - 1):
                t0, v0 = pts[i]
                t1, v1 = pts[i + 1]
                if t0 <= ts <= t1:
                    frac = (ts - t0) / (t1 - t0) if t1 > t0 else 0.0
                    base = v0 + frac * (v1 - v0)
                    break
        # Add mild weekly noise while keeping exact 0.0 dead companies at 0.0
        noise = 1.0 + rng.gauss(0, 0.015) if base > 0.05 else 1.0
        vals.append(round(max(base * noise, 0.0), 4))
    vals[0] = 1.0
    return vals


def main():
    weeks = load_canonical_weeks()
    assert len(STARTUPS) == 35, f"Expected 35 startups, got {len(STARTUPS)}"

    meta_list = []
    weekly_rows = []
    for idx, (sid, name, country, sector, fund_usd, exp_mult, lock_turns, archetype, anchors) in enumerate(STARTUPS):
        meta_list.append({
            "startup_id": sid,
            "name": name,
            "country": country,
            "sector": sector,
            "funding_requirement_usd": fund_usd,
            "expected_return_multiple": exp_mult,
            "lock_in_turns": lock_turns,
            "outcome_archetype": archetype,
        })
        vals = interpolate_anchors(anchors, weeks, seed=5000 + idx)
        for wdate, val in zip(weeks, vals):
            weekly_rows.append((sid, wdate, val))

    with open(os.path.join(OUT_DIR, "startups.json"), "w") as f:
        json.dump(meta_list, f, indent=2)

    with open(os.path.join(OUT_DIR, "startups.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(meta_list[0].keys()))
        w.writeheader()
        w.writerows(meta_list)

    with open(os.path.join(OUT_DIR, "weekly_startup_data.csv"), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["startup_id", "week_date", "valuation_index"])
        w.writerows(weekly_rows)

    print(f"Wrote {len(meta_list)} startups & {len(weekly_rows)} weekly rows -> {OUT_DIR}")


if __name__ == "__main__":
    main()

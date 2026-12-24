#!/usr/bin/env python3
from __future__ import annotations
"""
Generates Room-DB-ready Private Business seed & weekly cash-flow/valuation data (Jan 2020 - Dec 2026):
- data/businesses.json
- data/businesses.csv
- data/weekly_business_data.csv (21 businesses x 365 weeks)
"""

import csv
import json
import os
import random
from datetime import datetime

OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
MKT_CSV = os.path.join(OUT_DIR, "weekly_market_data.csv")

# 21 Businesses (3 per country):
# (id, name, country, sector, base_valuation_usd, base_annual_cf_usd, cf_multiple, lock_in_turns, exit_discount_pct, cf_index_anchors)
BUSINESSES = [
    # US (3)
    ("BIZ_US_01", "Midwest Precision Logistics", "US", "LOGISTICS", 25_000_000, 2_500_000, 10.0, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.92), ("2021-06-01", 1.25), ("2022-12-01", 1.38), ("2023-12-01", 1.30), ("2025-06-01", 1.45), ("2026-12-21", 1.55)]),
    ("BIZ_US_02", "Sunbelt Dental & Outpatient Group", "US", "HEALTHCARE", 18_000_000, 1_620_000, 11.1, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-05-01", 0.72), ("2021-06-01", 1.12), ("2022-12-01", 1.22), ("2024-06-01", 1.35), ("2025-12-01", 1.48), ("2026-12-21", 1.58)]),
    ("BIZ_US_03", "Heartland Packaging & Supply", "US", "MANUFACTURING", 15_000_000, 1_650_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.95), ("2021-12-01", 1.18), ("2022-12-01", 1.08), ("2024-06-01", 1.14), ("2025-12-01", 1.20), ("2026-12-21", 1.26)]),

    # INDIA (3)
    ("BIZ_IN_01", "Deccan Cold-Chain & Warehousing", "INDIA", "LOGISTICS", 10_000_000, 1_100_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-05-01", 0.85), ("2021-06-01", 1.18), ("2022-12-01", 1.40), ("2024-06-01", 1.68), ("2025-12-01", 1.92), ("2026-12-21", 2.10)]),
    ("BIZ_IN_02", "Western Diagnostics & Clinics", "INDIA", "HEALTHCARE", 12_000_000, 1_200_000, 10.0, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 1.10), ("2021-06-01", 1.45), ("2022-12-01", 1.38), ("2024-06-01", 1.58), ("2025-12-01", 1.78), ("2026-12-21", 1.95)]),
    ("BIZ_IN_03", "Pune Auto Components Ltd.", "INDIA", "MANUFACTURING", 14_000_000, 1_540_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-05-01", 0.65), ("2021-12-01", 1.15), ("2022-12-01", 1.35), ("2024-06-01", 1.55), ("2025-12-01", 1.72), ("2026-12-21", 1.85)]),

    # UK (3)
    ("BIZ_UK_01", "Thames Managed IT Services", "UK", "IT_SERVICES", 16_000_000, 1_600_000, 10.0, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 1.04), ("2021-12-01", 1.22), ("2022-12-01", 1.26), ("2024-06-01", 1.34), ("2025-12-01", 1.42), ("2026-12-21", 1.50)]),
    ("BIZ_UK_02", "Cotswold Boutique Hotels Group", "UK", "HOSPITALITY", 14_000_000, 1_260_000, 11.1, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-05-01", 0.35), ("2021-09-01", 0.88), ("2022-12-01", 1.05), ("2024-06-01", 1.18), ("2025-12-01", 1.25), ("2026-12-21", 1.30)]),
    ("BIZ_UK_03", "Midlands Specialty Foods", "UK", "CONSUMER", 12_000_000, 1_320_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.94), ("2021-12-01", 1.08), ("2022-12-01", 1.02), ("2024-06-01", 1.10), ("2025-12-01", 1.16), ("2026-12-21", 1.22)]),

    # GERMANY (3)
    ("BIZ_DE_01", "Bavaria Precision Robotics", "GERMANY", "MANUFACTURING", 22_000_000, 2_200_000, 10.0, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.82), ("2021-12-01", 1.16), ("2022-12-01", 1.08), ("2024-06-01", 1.18), ("2025-12-01", 1.28), ("2026-12-21", 1.36)]),
    ("BIZ_DE_02", "Rhine Industrial Solar O&M", "GERMANY", "ENERGY_SERVICES", 16_000_000, 1_600_000, 10.0, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 1.02), ("2022-06-01", 1.35), ("2023-12-01", 1.48), ("2024-12-01", 1.58), ("2025-12-01", 1.66), ("2026-12-21", 1.74)]),
    ("BIZ_DE_03", "Hamburg Freight Forwarding", "GERMANY", "LOGISTICS", 18_000_000, 1_980_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.88), ("2021-12-01", 1.32), ("2022-12-01", 1.24), ("2024-06-01", 1.15), ("2025-12-01", 1.22), ("2026-12-21", 1.28)]),

    # SINGAPORE (3)
    ("BIZ_SG_01", "ASEAN Maritime Bunkering Services", "SINGAPORE", "MARITIME", 20_000_000, 2_200_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.88), ("2021-12-01", 1.15), ("2022-12-01", 1.38), ("2024-06-01", 1.48), ("2025-12-01", 1.56), ("2026-12-21", 1.64)]),
    ("BIZ_SG_02", "Straits Data Center Cooling", "SINGAPORE", "INFRASTRUCTURE", 24_000_000, 2_160_000, 11.1, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 1.08), ("2021-12-01", 1.30), ("2023-06-01", 1.55), ("2024-12-01", 1.82), ("2025-12-01", 2.02), ("2026-12-21", 2.18)]),
    ("BIZ_SG_03", "Orchard Specialty F&B Chain", "SINGAPORE", "CONSUMER", 10_000_000, 1_100_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.55), ("2021-12-01", 0.85), ("2022-12-01", 1.12), ("2024-06-01", 1.24), ("2025-12-01", 1.30), ("2026-12-21", 1.36)]),

    # AUSTRALIA (3)
    ("BIZ_AU_01", "Pilbara Mining Fleet Services", "AUSTRALIA", "INDUSTRIAL", 22_000_000, 2_420_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.96), ("2021-12-01", 1.28), ("2022-12-01", 1.42), ("2024-06-01", 1.46), ("2025-12-01", 1.52), ("2026-12-21", 1.60)]),
    ("BIZ_AU_02", "Sydney Aged Care Residences", "AUSTRALIA", "HEALTHCARE", 18_000_000, 1_620_000, 11.1, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.94), ("2021-12-01", 1.06), ("2022-12-01", 1.12), ("2024-06-01", 1.24), ("2025-12-01", 1.34), ("2026-12-21", 1.42)]),
    ("BIZ_AU_03", "Brisbane Solar & Battery Installers", "AUSTRALIA", "ENERGY_SERVICES", 12_000_000, 1_320_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.98), ("2021-12-01", 1.24), ("2022-12-01", 1.36), ("2024-06-01", 1.50), ("2025-12-01", 1.62), ("2026-12-21", 1.72)]),

    # CHINA (3)
    ("BIZ_CN_01", "Shenzhen EV Component Supplier", "CHINA", "MANUFACTURING", 20_000_000, 2_200_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-04-01", 0.80), ("2021-12-01", 1.35), ("2022-12-01", 1.52), ("2024-06-01", 1.65), ("2025-12-01", 1.74), ("2026-12-21", 1.82)]),
    ("BIZ_CN_02", "Yangtze Port Cold Storage", "CHINA", "LOGISTICS", 16_000_000, 1_600_000, 10.0, 3, 10.0,
     [("2020-01-01", 1.00), ("2020-06-01", 0.92), ("2021-12-01", 1.14), ("2022-12-01", 0.96), ("2024-06-01", 1.04), ("2025-12-01", 1.08), ("2026-12-21", 1.12)]),
    ("BIZ_CN_03", "Tier-1 Commercial Catering Group", "CHINA", "CONSUMER", 12_000_000, 1_320_000, 9.1, 2, 10.0,
     [("2020-01-01", 1.00), ("2020-04-01", 0.45), ("2021-06-01", 0.95), ("2022-12-01", 0.68), ("2024-06-01", 0.82), ("2025-12-01", 0.86), ("2026-12-21", 0.90)]),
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
        vals.append(base * (1.0 + rng.gauss(0, 0.008)))
    vals[0] = 1.0
    return vals


def main():
    weeks = load_canonical_weeks()
    assert len(BUSINESSES) == 21, f"Expected 21 businesses, got {len(BUSINESSES)}"

    meta_list = []
    weekly_rows = []
    for idx, (bid, name, country, sector, val0, cf0, multiple, lock_turns, exit_disc, anchors) in enumerate(BUSINESSES):
        meta_list.append({
            "business_id": bid,
            "name": name,
            "country": country,
            "sector": sector,
            "base_valuation_usd": val0,
            "base_annual_cashflow_usd": cf0,
            "cashflow_multiple": multiple,
            "min_stake_pct": 10.0,
            "lock_in_turns": lock_turns,
            "exit_discount_pct": exit_disc,
        })
        cf_mults = interpolate_anchors(anchors, weeks, seed=7000 + idx)
        for wdate, m in zip(weeks, cf_mults):
            annual_cf = cf0 * m
            weekly_cf = annual_cf / 52.0
            val_usd = annual_cf * multiple
            weekly_rows.append((bid, wdate, round(val_usd, 2), round(weekly_cf, 2)))

    with open(os.path.join(OUT_DIR, "businesses.json"), "w") as f:
        json.dump(meta_list, f, indent=2)

    with open(os.path.join(OUT_DIR, "businesses.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(meta_list[0].keys()))
        w.writeheader()
        w.writerows(meta_list)

    with open(os.path.join(OUT_DIR, "weekly_business_data.csv"), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["business_id", "week_date", "valuation_usd", "weekly_cashflow_usd"])
        w.writerows(weekly_rows)

    print(f"Wrote {len(meta_list)} businesses & {len(weekly_rows)} weekly rows -> {OUT_DIR}")


if __name__ == "__main__":
    main()

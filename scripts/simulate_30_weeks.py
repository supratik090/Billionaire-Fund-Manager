#!/usr/bin/env python3
from __future__ import annotations
"""
Simulates 30 weeks of Mehta Family Office (Jan 2020 - Jul 2020) using real
weekly_market_data.csv, Research upgrades, accepting Research recommendations,
and the Week 26 Board Meeting.
"""

import csv
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MKT_CSV = os.path.join(ROOT, "data", "weekly_market_data.csv")
INST_CSV = os.path.join(ROOT, "data", "instruments.csv")
OBJ_JSON = os.path.join(ROOT, "data", "objectives.json")


def load_data():
    instruments = {}
    with open(INST_CSV) as f:
        for r in csv.DictReader(f):
            instruments[r["id"]] = r

    prices = {}
    weeks = []
    seen = set()
    with open(MKT_CSV) as f:
        for r in csv.DictReader(f):
            iid = r["instrument_id"]
            w = r["week_date"]
            if iid == "US_IDX_SP500" and w not in seen:
                seen.add(w)
                weeks.append(w)
            prices.setdefault(iid, []).append(float(r["usd_value"]))
    return instruments, weeks, prices


def get_effective_price(instruments, prices, iid, week_idx):
    inst = instruments[iid]
    raw = prices[iid][week_idx]
    if inst["unit_type"] == "YIELD_PCT":
        base_y = prices[iid][0]
        coupon = (base_y / 100.0) * (week_idx / 52.0)
        move = -8.2 * ((raw - base_y) / 100.0)
        return max(100.0 * (1.0 + coupon + move), 20.0)
    return raw


def main():
    instruments, weeks, prices = load_data()
    with open(OBJ_JSON) as f:
        all_objs = {o["id"]: o for o in json.load(f)}

    # Mehta Family Office: $50M, 10%/yr, Low risk (max 6m fall 8%, max single 15%, min safe 30%)
    cash = 50_000_000.0
    holdings = {}  # iid -> {"units": int, "avg_cost": float, "is_short": bool}
    confidence = 60
    peak_val = 50_000_000.0
    max_dd = 0.0
    salary_earned = 0.0

    # 5 typical Mehta initial objectives
    active_objs = [
        all_objs["OBJ_83"],  # Hit half-year return target (~4.88%)
        all_objs["OBJ_84"],  # Stay within 8% max drawdown
        all_objs["OBJ_71"],  # Safe assets >= 30%
        all_objs["OBJ_03"],  # Invest >= 10% in India shares
        all_objs["OBJ_01"],  # Invest >= 15% in US shares
    ]

    def fund_value(w_idx):
        val = cash
        for iid, h in holdings.items():
            p = get_effective_price(instruments, prices, iid, w_idx)
            if h["is_short"]:
                pnl = (h["avg_cost"] - p) * h["units"]
                val += max((h["avg_cost"] * h["units"]) + pnl, 0.0)
            else:
                val += h["units"] * p
        return val

    def buy(iid, usd_target, w_idx):
        nonlocal cash
        p = get_effective_price(instruments, prices, iid, w_idx)
        units = int(usd_target // p)
        cost = units * p
        if units > 0 and cost <= cash:
            cash -= cost
            if iid not in holdings:
                holdings[iid] = {"units": units, "avg_cost": p, "is_short": False}
            else:
                h = holdings[iid]
                tot = h["units"] + units
                h["avg_cost"] = ((h["units"] * h["avg_cost"]) + cost) / tot
                h["units"] = tot
            return units, p, cost
        return 0, p, 0.0

    # Week 0 (Jan 2020): Deploy initial capital + upgrade Research to Level 2 ($50K = 0.1%)
    upgrade_cost = 50_000_000.0 * 0.001
    cash -= upgrade_cost
    print(f"Week 0 ({weeks[0]}): Upgraded Research to Level 2 (-${upgrade_cost:,.0f})")

    # Buy diversified portfolio + accept Research recommendations:
    trades_w0 = [
        ("US_IDX_SP500", 7_200_000),  # US Shares ~14.4%
        ("IN_IDX_NIFTY50", 5_500_000), # India Shares ~11%
        ("DE_TECH_SAP", 3_000_000),    # Germany SAP ~6%
        ("US_10Y", 10_000_000),        # US 10Y Bonds ~20%
        ("COMM_GOLD", 4_500_000),      # Gold hedge ~9%
    ]
    for iid, amt in trades_w0:
        u, p, c = buy(iid, amt, 0)
        print(f"  Bought {u:,} {instruments[iid]['name']} @ ${p:,.2f} = ${c:,.0f}")

    # Play 30 weeks
    for w in range(1, 31):
        # Weekly T-Bill interest + salary
        tbill_y = max(prices["US_TBILL_3M"][w], 0.0)
        cash += cash * (tbill_y / 100.0) / 52.0
        salary_earned += 90_000.0 / 52.0

        # At Week 10 (Mar 2020 COVID crash), upgrade to Level 4 (10W lookahead) & accept AI recommendation to buy NVDA & Gold!
        if w == 10:
            fv = fund_value(w)
            upg = fv * 0.001
            cash -= upg
            print(f"\nWeek {w} ({weeks[w]}): Upgraded Research to Level 4 (-${upg:,.0f}) during COVID dip!")
            u1, p1, c1 = buy("US_TECH_NVDA", 4_000_000, w)
            print(f"  Accepted AI Rec: Bought {u1:,} NVIDIA @ ${p1:,.2f} = ${c1:,.0f}")

        fv = fund_value(w)
        if fv > peak_val:
            peak_val = fv
        dd = ((peak_val - fv) / peak_val) * 100.0
        if dd > max_dd:
            max_dd = dd

        if w in (1, 10, 13, 26, 30):
            ret_pct = ((fv - 50_000_000.0) / 50_000_000.0) * 100.0
            print(f"Week {w:2d} ({weeks[w]}): Fund=${fv/1e6:.2f}M ({ret_pct:+.2f}%) | Cash=${cash/1e6:.2f}M | MaxDD={max_dd:.2f}%")

        # Week 26: 6-Month Board Meeting
        if w == 26:
            fv = fund_value(w)
            ret_pct = ((fv - 50_000_000.0) / 50_000_000.0) * 100.0
            us_shares = (holdings.get("US_IDX_SP500", {"units": 0})["units"] * get_effective_price(instruments, prices, "US_IDX_SP500", w) +
                         holdings.get("US_TECH_NVDA", {"units": 0})["units"] * get_effective_price(instruments, prices, "US_TECH_NVDA", w)) / fv
            in_shares = (holdings.get("IN_IDX_NIFTY50", {"units": 0})["units"] * get_effective_price(instruments, prices, "IN_IDX_NIFTY50", w)) / fv
            safe_pct = (cash + holdings.get("US_10Y", {"units": 0})["units"] * get_effective_price(instruments, prices, "US_10Y", w)) / fv

            results = [
                ("Hit half-year return target (>= +4.88%)", ret_pct >= 4.88),
                ("Max 6-month fall <= 8%", max_dd <= 8.0),
                ("Safe assets >= 30%", safe_pct >= 0.30),
                ("India shares >= 10%", in_shares >= 0.10),
                ("US shares >= 15%", us_shares >= 0.15),
            ]
            met = sum(1 for _, ok in results if ok)
            missed = len(results) - met
            confidence = max(0, min(100, confidence + met * 3 - missed * 7))
            print("\n=== WEEK 26 BOARD MEETING ===")
            for label, ok in results:
                print(f"  [{'PASS' if ok else 'FAIL'}] {label}")
            print(f"  Board Confidence: {confidence}/100 ({'SURVIVED' if confidence >= 35 else 'FIRED'})")
            print("=============================\n")


if __name__ == "__main__":
    main()

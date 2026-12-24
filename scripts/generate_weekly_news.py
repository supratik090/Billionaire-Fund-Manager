#!/usr/bin/env python3
from __future__ import annotations
"""
Generates 5 finance news items per week for all 365 weeks (2020-01-01 .. 2026-12-21)
= 1,825 news items focused on US, UK, India, China, Germany, and Australia.
Combines historical macro milestones (2020-2026) with actual weekly market moves
from data/weekly_market_data.csv.
Outputs:
- data/weekly_news.csv
- android/app/src/main/assets/weekly_news.csv
"""

import csv
import os
import random
from datetime import datetime

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MKT_CSV = os.path.join(ROOT, "data", "weekly_market_data.csv")
OUT_CSV = os.path.join(ROOT, "data", "weekly_news.csv")
ANDROID_CSV = os.path.join(ROOT, "android", "app", "src", "main", "assets", "weekly_news.csv")

# Historical macro milestones keyed by YYYY-MM (covers 2020-01 .. 2026-12)
MILESTONES: dict[str, list[tuple[str, str, str, str]]] = {
    "2020-01": [
        ("US", "Trade", "US-China phase-one trade deal signed in Washington", "S&P 500, CSI 300"),
        ("CHINA", "Macro", "Unexplained pneumonia outbreak in Wuhan rattles Asian travel", "CSI 300, Gold"),
        ("UK", "Policy", "UK formally exits the European Union on 31 January", "FTSE 100, UK 10-year"),
        ("INDIA", "Policy", "India prepares Union Budget amid slowing consumption growth", "Nifty 50, India 10-year"),
        ("GERMANY", "Industry", "German factory orders slip on weak global auto exports", "DAX 40, EUR/USD"),
    ],
    "2020-02": [
        ("CHINA", "Macro", "Lunar New Year lockdowns halt factories across mainland China", "CSI 300, Copper"),
        ("US", "Equities", "Wall Street volatility spikes as virus spreads outside Asia", "S&P 500, US 10-year"),
        ("AUSTRALIA", "Commodities", "Australian iron ore & LNG exports face China port delays", "ASX 200, AUD/USD"),
        ("INDIA", "Equities", "Indian IT & pharma stocks outperform broader Nifty pullback", "TCS, Nifty 50"),
        ("GERMANY", "Macro", "Eurozone supply-chain fears weigh on German exporters", "DAX 40, Siemens"),
    ],
    "2020-03": [
        ("US", "Fed", "Federal Reserve cuts rates to near zero and launches QE", "S&P 500, US 10-year"),
        ("UK", "BoE", "Bank of England slashes Bank Rate to 0.1% in emergency move", "FTSE 100, GBP/USD"),
        ("INDIA", "RBI", "RBI announces nationwide lockdown relief and 75 bps rate cut", "Nifty 50, India 10-year"),
        ("GERMANY", "Fiscal", "Berlin suspends debt brake for massive pandemic stimulus", "DAX 40, Germany 10-year"),
        ("AUSTRALIA", "RBA", "RBA launches yield-curve control at 0.25% cash rate", "ASX 200, Australia 10-year"),
    ],
    "2020-04": [
        ("US", "Oil", "WTI crude oil futures plunge below zero on storage glut", "WTI Crude Oil, Exxon Mobil"),
        ("CHINA", "Macro", "Wuhan reopens as China Q1 GDP contracts 6.8% YoY", "CSI 300, PetroChina"),
        ("INDIA", "Tech", "Global tech investors pour capital into Indian digital platforms", "Reliance, Nifty 50"),
        ("UK", "Equities", "FTSE 100 energy majors slash dividends amid oil crash", "Shell, BP"),
        ("GERMANY", "Equities", "SAP & healthcare names cushion DAX 40 rebound", "SAP, DAX 40"),
    ],
    "2020-06": [
        ("US", "Tech", "Nasdaq & S&P 500 tech giants surge on remote-work adoption", "Apple, Microsoft, NVIDIA"),
        ("INDIA", "Macro", "India begins phased Unlock 1.0 as services activity resumes", "Nifty 50, HDFC Bank"),
        ("CHINA", "Equities", "Chinese tech & e-commerce rebound leads emerging markets", "Tencent, Alibaba"),
        ("AUSTRALIA", "Macro", "Australia posts first recession in 29 years; RBA holds steady", "ASX 200, Commonwealth Bank"),
        ("UK", "Bonds", "BoE expands gilt-buying programme by £100B", "UK 10-year, FTSE 100"),
    ],
    "2020-08": [
        ("US", "Fed", "Fed adopts average inflation targeting, keeping rates low longer", "S&P 500, Gold"),
        ("INDIA", "Equities", "Nifty 50 crosses 11,500 on strong FPI inflows", "Nifty 50, Infosys"),
        ("CHINA", "Tech", "Beijing drafts antitrust rules for domestic internet platforms", "Alibaba, Tencent"),
        ("GERMANY", "Macro", "German ZEW sentiment rises on Eurozone recovery hopes", "DAX 40, Infineon"),
        ("AUSTRALIA", "Commodities", "Surging iron ore & gold prices lift ASX 200 miners", "Gold, Woodside"),
    ],
    "2020-11": [
        ("US", "Equities", "Vaccine trial breakthroughs spark global value-stock rotation", "S&P 500, JPMorgan"),
        ("CHINA", "Policy", "Regulators halt Ant Group IPO, tightening fintech oversight", "Alibaba, CSI 300"),
        ("UK", "Equities", "FTSE 100 posts best month since 1989 on vaccine optimism", "FTSE 100, Shell"),
        ("INDIA", "Equities", "Foreign inflows propel Nifty 50 to fresh all-time highs", "Nifty 50, Bajaj Finance"),
        ("GERMANY", "Equities", "DAX 40 industrials and airlines rally on reopening bets", "DHL, Allianz"),
    ],
    "2021-01": [
        ("US", "Equities", "Retail trading frenzy and fiscal stimulus hopes lift US equities", "S&P 500, Bitcoin"),
        ("UK", "Trade", "Post-Brexit trade rules take effect for UK-EU goods", "FTSE 100, GBP/USD"),
        ("INDIA", "Policy", "India Union Budget doubles down on infrastructure capex", "Larsen & Toubro, Nifty 50"),
        ("CHINA", "Macro", "China posts 2.3% GDP growth for 2020, only major economy to expand", "CSI 300, CNY/USD"),
        ("AUSTRALIA", "Macro", "Sydney housing and employment rebound faster than RBA forecast", "ASX 200, CBA"),
    ],
    "2021-05": [
        ("US", "Inflation", "US CPI jumps 4.2% YoY, sparking Treasury yield jitters", "US 10-year, Gold"),
        ("CHINA", "Crypto", "Beijing bans financial institutions from crypto services", "Bitcoin, Ethereum"),
        ("INDIA", "Macro", "India battles second COVID wave; RBI keeps policy accommodative", "Nifty 50, India 10-year"),
        ("GERMANY", "Inflation", "Eurozone inflation ticks up on energy and supply bottlenecks", "Germany 10-year, DAX 40"),
        ("AUSTRALIA", "Commodities", "Copper & coal prices hit multi-year highs on global reopening", "Copper, Whitehaven Coal"),
    ],
    "2021-09": [
        ("CHINA", "Property", "Evergrande debt crisis shakes global property & credit markets", "CSI 300, Ping An"),
        ("US", "Fed", "Fed signals QE tapering could begin by November", "US 10-year, S&P 500"),
        ("UK", "Energy", "UK natural gas prices surge, squeezing utilities and households", "Natural Gas, Centrica"),
        ("INDIA", "Equities", "Indian tech IPO wave & Nifty 50 rally past 17,800", "TCS, Infosys"),
        ("GERMANY", "Policy", "German federal election puts coalition fiscal plans in focus", "DAX 40, EUR/USD"),
    ],
    "2022-02": [
        ("GERMANY", "Energy", "Russia-Ukraine conflict triggers European energy shock; Brent tops $100", "WTI Crude Oil, E.ON"),
        ("US", "Inflation", "US inflation hits 7.5% as Fed prepares aggressive rate-hike cycle", "US 10-year, S&P 500"),
        ("UK", "BoE", "Bank of England delivers back-to-back rate hikes to curb CPI", "UK 10-year, GBP/USD"),
        ("INDIA", "Commodities", "Oil spike pressures India's import bill and rupee", "INR/USD, ONGC"),
        ("AUSTRALIA", "Commodities", "Energy & LNG producers surge on global supply disruption", "Woodside, Santos"),
    ],
    "2022-06": [
        ("US", "Fed", "Fed delivers 75 bps hike as S&P 500 enters bear market", "S&P 500, US 10-year"),
        ("AUSTRALIA", "RBA", "RBA surprises markets with 50 bps cash rate hike", "ASX 200, AUD/USD"),
        ("INDIA", "RBI", "RBI raises repo rate 50 bps to fight imported inflation", "India 10-year, HDFC Bank"),
        ("CHINA", "Macro", "Shanghai exits two-month lockdown; Beijing pledges support", "CSI 300, Tencent"),
        ("GERMANY", "ECB", "ECB signals end of negative rates after eight years", "Germany 10-year, Deutsche Bank"),
    ],
    "2022-09": [
        ("UK", "Gilts", "UK mini-budget sparks gilt selloff; BoE intervenes on long bonds", "UK 10-year, GBP/USD"),
        ("US", "Bonds", "US 10-year yield climbs toward 4% on hawkish Fed dot plot", "US 10-year, USD"),
        ("GERMANY", "Energy", "German Bund yields jump as Berlin unveils €200B energy shield", "Germany 10-year, RWE"),
        ("INDIA", "Equities", "Nifty 50 decouples from global slump on strong domestic SIPs", "Nifty 50, Reliance"),
        ("AUSTRALIA", "Equities", "ASX 200 banks benefit from rising net interest margins", "CBA, ASX 200"),
    ],
    "2023-03": [
        ("US", "Banking", "SVB & regional bank turmoil triggers flight to Treasuries & Gold", "JPMorgan, Gold, US 10-year"),
        ("GERMANY", "Banking", "European bank shares swing after Credit Suisse rescue", "Deutsche Bank, Allianz"),
        ("UK", "BoE", "BoE hikes 25 bps to 4.25% after surprise UK inflation jump", "FTSE 100, UK 10-year"),
        ("INDIA", "RBI", "RBI pauses rate hikes at 6.5% to support domestic growth", "Nifty 50, Bajaj Finance"),
        ("CHINA", "Tech", "Alibaba announces six-way corporate split, lifting HK tech", "Alibaba, Tencent"),
    ],
    "2023-06": [
        ("US", "AI", "NVIDIA crosses $1T market cap as AI data-center demand explodes", "NVIDIA, Microsoft"),
        ("AUSTRALIA", "RBA", "RBA lifts cash rate to 4.1% amid sticky services inflation", "ASX 200, Australia 10-year"),
        ("INDIA", "Equities", "Nifty 50 hits record high on US-India tech & manufacturing ties", "Nifty 50, Larsen & Toubro"),
        ("CHINA", "PBoC", "PBoC trims lending rates as China post-COVID recovery cools", "CSI 300, CNY/USD"),
        ("GERMANY", "Macro", "German industrial output stagnates despite easing gas prices", "DAX 40, BASF"),
    ],
    "2024-01": [
        ("US", "Crypto", "SEC approves spot Bitcoin ETFs, fueling institutional inflows", "Bitcoin, Ethereum"),
        ("CHINA", "Policy", "PBoC cuts reserve ratio 50 bps to stabilize Chinese equities", "CSI 300, China 10-year"),
        ("INDIA", "Equities", "India stock market overtakes Hong Kong in global market cap", "Nifty 50, HDFC Bank"),
        ("UK", "Macro", "UK inflation cools to 4% as BoE signals patience on cuts", "FTSE 100, UK 10-year"),
        ("GERMANY", "Equities", "SAP surges on cloud AI backlog, lifting DAX 40 to records", "SAP, DAX 40"),
    ],
    "2024-06": [
        ("GERMANY", "ECB", "ECB cuts deposit rate 25 bps, first easing move since 2019", "DAX 40, EUR/USD"),
        ("INDIA", "Policy", "Post-election policy continuity boosts Indian infrastructure stocks", "Nifty 50, Adani Ports"),
        ("US", "AI", "Mega-cap AI capex drives S&P 500 to fresh highs above 5,400", "NVIDIA, Apple"),
        ("AUSTRALIA", "RBA", "RBA warns inflation remains above target; rate cut hopes fade", "ASX 200, AUD/USD"),
        ("UK", "Equities", "UK election approaches with FTSE 100 near record territory", "FTSE 100, RELX"),
    ],
    "2024-09": [
        ("US", "Fed", "Federal Reserve begins easing cycle with 50 bps rate cut", "S&P 500, Gold"),
        ("CHINA", "Stimulus", "Beijing unveils sweeping monetary & property stimulus package", "CSI 300, Alibaba"),
        ("INDIA", "Bonds", "Global bond index inclusion drives foreign inflows into India 10Y", "India 10-year, INR/USD"),
        ("UK", "BoE", "BoE holds Bank Rate steady at 5.0% after August cut", "UK 10-year, GBP/USD"),
        ("AUSTRALIA", "Equities", "China stimulus sparks rally in Australian mining & energy shares", "ASX 200, Woodside"),
    ],
    "2025-02": [
        ("US", "Trade", "New US tariff announcements rattle global manufacturing supply chains", "S&P 500, Gold"),
        ("CHINA", "AI", "Chinese AI model breakthroughs spark rally in HK & mainland tech", "Tencent, Xiaomi"),
        ("GERMANY", "Fiscal", "Berlin debates infrastructure & defense spending reform", "DAX 40, Siemens"),
        ("INDIA", "RBI", "RBI cuts repo rate 25 bps to support growth as inflation eases", "Nifty 50, Bajaj Finance"),
        ("UK", "BoE", "BoE trims Bank Rate amid sluggish UK GDP growth", "FTSE 100, UK 10-year"),
    ],
    "2025-07": [
        ("US", "Equities", "AI cloud earnings beat estimates; S&P 500 & Bitcoin stay elevated", "NVIDIA, Bitcoin"),
        ("AUSTRALIA", "RBA", "RBA delivers cautious rate trim as core inflation cools", "ASX 200, CBA"),
        ("INDIA", "Equities", "Domestic mutual fund inflows push Nifty 50 higher", "Nifty 50, Bharti Airtel"),
        ("CHINA", "Bonds", "China 10Y yield hovers near 1.7% on PBoC liquidity support", "China 10-year, CSI 300"),
        ("GERMANY", "Equities", "Industrial automation & defense orders buoy DAX 40", "Siemens, Allianz"),
    ],
    "2026-03": [
        ("US", "Energy", "Middle East shipping risks push WTI crude and inflation expectations up", "WTI Crude Oil, Exxon Mobil"),
        ("GERMANY", "ECB", "ECB turns cautious as energy prices lift Eurozone CPI", "Germany 10-year, DAX 40"),
        ("UK", "Inflation", "UK 10-year gilt yields climb toward 4.9% on sticky services CPI", "UK 10-year, GBP/USD"),
        ("INDIA", "Macro", "Higher crude prices prompt RBI liquidity tightening", "India 10-year, ONGC"),
        ("AUSTRALIA", "RBA", "RBA holds restrictive cash rate as trimmed-mean CPI stays firm", "Australia 10-year, ASX 200"),
    ],
    "2026-09": [
        ("US", "Fed", "Sticky US inflation keeps Fed rates higher for longer", "US 10-year, S&P 500"),
        ("CHINA", "Stimulus", "Beijing rolls out special sovereign bond support for property", "CSI 300, Ping An"),
        ("INDIA", "Equities", "Strong BFSI & IT earnings cushion Nifty 50 against FPI outflows", "HDFC Bank, TCS"),
        ("GERMANY", "ECB", "ECB signals restrictive policy stance to anchor inflation", "Germany 10-year, EUR/USD"),
        ("UK", "Equities", "Energy & financial heavyweights support FTSE 100", "Shell, HSBC/RELX"),
    ],
}

COUNTRY_INSTRUMENTS = {
    "US": ("US_IDX_SP500", "S&P 500", "US 10-year"),
    "UK": ("UK_IDX_FTSE100", "FTSE 100", "UK 10-year"),
    "INDIA": ("IN_IDX_NIFTY50", "Nifty 50", "India 10-year"),
    "CHINA": ("CN_IDX_CSI300", "CSI 300", "China 10-year"),
    "GERMANY": ("DE_IDX_DAX", "DAX 40", "Germany 10-year"),
    "AUSTRALIA": ("AU_IDX_ASX200", "ASX 200", "Australia 10-year"),
}

COUNTRY_THEMES = {
    "US": [
        ("Fed", "US Treasury yields adjust ahead of FOMC policy commentary", "US 10-year, S&P 500"),
        ("Tech", "Mega-cap US tech earnings drive Wall Street breadth", "Apple, Microsoft, NVIDIA"),
        ("Macro", "US nonfarm payrolls and wage data reshape rate expectations", "S&P 500, USD"),
        ("Energy", "US shale output and crude inventories steer energy shares", "Exxon Mobil, WTI Crude Oil"),
    ],
    "UK": [
        ("BoE", "Bank of England monitors UK wage growth and gilt yields", "UK 10-year, GBP/USD"),
        ("Equities", "FTSE 100 commodities and banking heavyweights set London tone", "Shell, FTSE 100"),
        ("Macro", "UK CPI and retail sales figures test consumer resilience", "GBP/USD, Compass Group"),
        ("Bonds", "Long-dated UK gilts react to fiscal borrowing projections", "UK 10-year, FTSE 100"),
    ],
    "INDIA": [
        ("RBI", "RBI liquidity operations guide Indian sovereign bond yields", "India 10-year, HDFC Bank"),
        ("IT", "Global enterprise tech budgets steer Indian IT exporters", "TCS, Infosys"),
        ("Macro", "Domestic SIP inflows and capex momentum support Nifty 50", "Nifty 50, Larsen & Toubro"),
        ("Energy", "Crude import costs and refining margins move Indian energy stocks", "Reliance, ONGC"),
    ],
    "CHINA": [
        ("PBoC", "PBoC liquidity injections aim to steady mainland credit growth", "CSI 300, China 10-year"),
        ("Tech", "Chinese internet & consumer platforms track domestic demand", "Tencent, Alibaba"),
        ("Property", "Tier-1 property sales and developer debt remain in focus", "CSI 300, Ping An"),
        ("Trade", "China export volumes and yuan stability guide regional sentiment", "CNY/USD, PetroChina"),
    ],
    "GERMANY": [
        ("ECB", "ECB rate outlook drives German Bund yields and Euro moves", "Germany 10-year, EUR/USD"),
        ("Industry", "German manufacturing PMI and export orders steer DAX 40", "Siemens, BASF"),
        ("Tech", "European enterprise software and chip demand lift DAX tech", "SAP, Infineon"),
        ("Financials", "Eurozone credit spreads and insurance earnings move Frankfurt", "Allianz, Deutsche Bank"),
    ],
    "AUSTRALIA": [
        ("RBA", "RBA cash rate path hinges on quarterly trimmed-mean inflation", "Australia 10-year, AUD/USD"),
        ("Mining", "Chinese steel and commodity demand drive ASX 200 resources", "Woodside, Copper"),
        ("Banking", "Australian mortgage growth and NIMs steer major banks", "Commonwealth Bank, ASX 200"),
        ("Tech", "ASX cloud & SaaS leaders track global growth valuations", "WiseTech, Xero"),
    ],
}


def load_market_series() -> tuple[list[str], dict[str, list[float]]]:
    weeks = []
    seen = set()
    series: dict[str, list[float]] = {}
    with open(MKT_CSV, "r") as f:
        for row in csv.DictReader(f):
            iid = row["instrument_id"]
            wdate = row["week_date"]
            val = float(row["usd_value"])
            if iid == "US_IDX_SP500" and wdate not in seen:
                seen.add(wdate)
                weeks.append(wdate)
            series.setdefault(iid, []).append(val)
    return weeks, series


def build_move_headline(country: str, pct: float, idx_name: str, bond_name: str, rng: random.Random) -> tuple[str, str, str, str]:
    if abs(pct) >= 2.5:
        direction = "rallies" if pct > 0 else "slides"
        sign = "+" if pct > 0 else ""
        cat = "Equities"
        headline = f"{idx_name} {direction} {sign}{pct:.1f}% in active weekly trading"
        watch = f"{idx_name}, {bond_name}"
        impact = "BULLISH" if pct > 0 else "BEARISH"
        return cat, headline, watch, impact
    theme_cat, theme_hl, theme_watch = rng.choice(COUNTRY_THEMES[country])
    impact = "BULLISH" if pct > 0.5 else ("BEARISH" if pct < -0.5 else "NEUTRAL")
    return theme_cat, theme_hl, theme_watch, impact


def main():
    weeks, series = load_market_series()
    rng = random.Random(20200101)
    countries = ["US", "UK", "INDIA", "CHINA", "GERMANY", "AUSTRALIA"]
    rows = []

    for w_idx, wdate in enumerate(weeks):
        ym = wdate[:7]
        dt = datetime.strptime(wdate, "%Y-%m-%d")
        month_label = dt.strftime("%b %Y")

        # Use historical milestone bank on the first week of a milestone month
        is_first_of_month = (w_idx == 0) or (weeks[w_idx - 1][:7] != ym)
        if is_first_of_month and ym in MILESTONES:
            items = MILESTONES[ym]
            for c_code, cat, headline, watch in items[:5]:
                rows.append({
                    "week_date": wdate,
                    "month_label": month_label,
                    "country": c_code,
                    "category": cat,
                    "headline": headline,
                    "watch": watch,
                    "impact": "MACRO",
                })
            continue

        # Otherwise pick 5 distinct countries (rotating so all 6 are covered evenly)
        start_c = w_idx % len(countries)
        chosen = [countries[(start_c + i) % len(countries)] for i in range(5)]
        for c_code in chosen:
            iid, idx_name, bond_name = COUNTRY_INSTRUMENTS[c_code]
            vals = series.get(iid, [])
            if w_idx > 0 and w_idx < len(vals) and vals[w_idx - 1] > 0:
                pct = ((vals[w_idx] - vals[w_idx - 1]) / vals[w_idx - 1]) * 100.0
            else:
                pct = 0.0
            cat, headline, watch, impact = build_move_headline(c_code, pct, idx_name, bond_name, rng)
            rows.append({
                "week_date": wdate,
                "month_label": month_label,
                "country": c_code,
                "category": cat,
                "headline": headline,
                "watch": watch,
                "impact": impact,
            })

    assert len(rows) == len(weeks) * 5, f"Expected {len(weeks)*5}, got {len(rows)}"

    for path in (OUT_CSV, ANDROID_CSV):
        with open(path, "w", newline="") as f:
            w = csv.DictWriter(f, fieldnames=["week_date", "month_label", "country", "category", "headline", "watch", "impact"])
            w.writeheader()
            w.writerows(rows)

    print(f"Wrote {len(rows)} weekly news items ({len(weeks)} weeks x 5) -> {OUT_CSV} & {ANDROID_CSV}")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
from __future__ import annotations
"""
Generates Room-DB-ready seed files for Fund Boss:
- data/job_offers.json
- data/objectives.json
- data/objectives.csv
"""

import csv
import json
import os

OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
os.makedirs(OUT_DIR, exist_ok=True)

JOB_OFFERS = [
    {
        "id": "OFFER_MEHTA",
        "officeName": "Mehta Family Office",
        "shortName": "Mehta, Mumbai",
        "city": "Mumbai",
        "country": "INDIA",
        "chairName": "Anjali Mehta",
        "chairInitials": "AM",
        "fundSizeUsd": 50_000_000,
        "targetAnnualReturnPct": 10.0,
        "termYears": 3,
        "riskAppetite": "LOW",
        "salaryAnnualUsd": 90_000,
        "bonusRatePct": 4.0,
        "unlockStarsRequired": 0,
        "limits": {
            "maxFall6mPct": 8.0,
            "maxSingleHoldingPct": 15.0,
            "maxCryptoPct": 2.0,
            "maxStartupsPct": 0.0,
            "minSafeAssetsPct": 30.0,
        },
        "inviteNote": "Mumbai. We invite you to manage our capital.",
        "firstMeetingWelcome": "Welcome to the Mehta Family Office. Our capital is now in your care. Put it to work and manage the risk. Good luck.",
    },
    {
        "id": "OFFER_WHITFIELD",
        "officeName": "Whitfield Family Office",
        "shortName": "Whitfield, London",
        "city": "London",
        "country": "UK",
        "chairName": "James Whitfield",
        "chairInitials": "JW",
        "fundSizeUsd": 75_000_000,
        "targetAnnualReturnPct": 12.0,
        "termYears": 4,
        "riskAppetite": "MODERATE",
        "salaryAnnualUsd": 160_000,
        "bonusRatePct": 4.0,
        "unlockStarsRequired": 0,
        "limits": {
            "maxFall6mPct": 12.0,
            "maxSingleHoldingPct": 20.0,
            "maxCryptoPct": 5.0,
            "maxStartupsPct": 5.0,
            "minSafeAssetsPct": 20.0,
        },
        "inviteNote": "London. We invite you to manage our capital.",
        "firstMeetingWelcome": "Welcome to the Whitfield Family Office. Our capital is now in your care. Put it to work and manage the risk. Good luck.",
    },
    {
        "id": "OFFER_TAN",
        "officeName": "Tan Family Office",
        "shortName": "Tan, Singapore",
        "city": "Singapore",
        "country": "SINGAPORE",
        "chairName": "Wei Ming Tan",
        "chairInitials": "WT",
        "fundSizeUsd": 100_000_000,
        "targetAnnualReturnPct": 14.0,
        "termYears": 5,
        "riskAppetite": "MODERATELY_HIGH",
        "salaryAnnualUsd": 280_000,
        "bonusRatePct": 6.0,
        "unlockStarsRequired": 2,
        "limits": {
            "maxFall6mPct": 18.0,
            "maxSingleHoldingPct": 25.0,
            "maxCryptoPct": 10.0,
            "maxStartupsPct": 10.0,
            "minSafeAssetsPct": 10.0,
        },
        "inviteNote": "Singapore. We invite you to manage our capital.",
        "firstMeetingWelcome": "Welcome to the Tan Family Office. We expect strong growth across Asia and global markets. Good luck.",
    },
    {
        "id": "OFFER_HARTMANN",
        "officeName": "Hartmann Family Office",
        "shortName": "Hartmann, Frankfurt",
        "city": "Frankfurt",
        "country": "GERMANY",
        "chairName": "Lukas Hartmann",
        "chairInitials": "LH",
        "fundSizeUsd": 300_000_000,
        "targetAnnualReturnPct": 9.0,
        "termYears": 5,
        "riskAppetite": "LOW",
        "salaryAnnualUsd": 400_000,
        "bonusRatePct": 4.0,
        "unlockStarsRequired": 3,
        "limits": {
            "maxFall6mPct": 8.0,
            "maxSingleHoldingPct": 15.0,
            "maxCryptoPct": 2.0,
            "maxStartupsPct": 0.0,
            "minSafeAssetsPct": 30.0,
        },
        "inviteNote": "Frankfurt. We invite you to manage our capital.",
        "firstMeetingWelcome": "Welcome to the Hartmann Family Office. Preservation and steady compounding come first. Good luck.",
    },
    {
        "id": "OFFER_CALLOWAY",
        "officeName": "Calloway Family Office",
        "shortName": "Calloway, New York",
        "city": "New York",
        "country": "US",
        "chairName": "Victoria Calloway",
        "chairInitials": "VC",
        "fundSizeUsd": 1_000_000_000,
        "targetAnnualReturnPct": 15.0,
        "termYears": 6,
        "riskAppetite": "HIGH",
        "salaryAnnualUsd": 750_000,
        "bonusRatePct": 3.0,
        "unlockStarsRequired": 4,
        "limits": {
            "maxFall6mPct": 25.0,
            "maxSingleHoldingPct": 30.0,
            "maxCryptoPct": 20.0,
            "maxStartupsPct": 20.0,
            "minSafeAssetsPct": 5.0,
        },
        "inviteNote": "New York. We invite you to manage our capital.",
        "firstMeetingWelcome": "Welcome to the Calloway Family Office. You have $1B and wide latitude—deliver alpha. Good luck.",
    },
]


def obj(
    idx: int,
    group: str,
    category: str,
    title: str,
    desc: str,
    rule_type: str,
    target_code: str,
    threshold: float,
    min_risk: str = "LOW",
    phase: int = 1,
    requires_holding: bool = False,
):
    return {
        "id": f"OBJ_{idx:02d}",
        "group": group,
        "category": category,
        "title": title,
        "description": desc,
        "ruleType": rule_type,
        "targetCode": target_code,
        "threshold": threshold,
        "minRiskLevel": min_risk,
        "phase": phase,
        "requiresHolding": requires_holding,
        "confidencePassDelta": 3,
        "confidenceFailDelta": -7,
    }


OBJECTIVES = [
    # =========================================================================
    # PART A: 60 SPECIFIC INVESTMENT, TRADE & EXIT OBJECTIVES (OBJ_01 .. OBJ_60)
    # =========================================================================
    # 1. Shares - Country & Sector Plays (12)
    obj(1,  "SPECIFIC_TRADE", "SHARES", "Invest >= 15% in US Shares", "Hold at least 15% of the fund in US equities or S&P 500.", "MIN_COUNTRY_CLASS_PCT", "US:SHARES", 0.15),
    obj(2,  "SPECIFIC_TRADE", "SHARES", "Hold >= 25% in US Shares", "Build a 25%+ core allocation in US equities.", "MIN_COUNTRY_CLASS_PCT", "US:SHARES", 0.25, "MODERATE"),
    obj(3,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in India Shares", "Allocate at least 10% to Nifty 50 or Indian stocks.", "MIN_COUNTRY_CLASS_PCT", "INDIA:SHARES", 0.10),
    obj(4,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in UK Shares", "Allocate at least 10% to FTSE 100 or UK stocks.", "MIN_COUNTRY_CLASS_PCT", "UK:SHARES", 0.10),
    obj(5,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in China Shares", "Allocate at least 10% to CSI 300 or Chinese stocks.", "MIN_COUNTRY_CLASS_PCT", "CHINA:SHARES", 0.10),
    obj(6,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in Germany Shares", "Allocate at least 10% to DAX 40 or German stocks.", "MIN_COUNTRY_CLASS_PCT", "GERMANY:SHARES", 0.10),
    obj(7,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in Australia Shares", "Allocate at least 10% to ASX 200 or Australian stocks.", "MIN_COUNTRY_CLASS_PCT", "AUSTRALIA:SHARES", 0.10),
    obj(8,  "SPECIFIC_TRADE", "SHARES", "Invest >= 10% in Singapore Shares", "Allocate at least 10% to STI or Singapore stocks.", "MIN_COUNTRY_CLASS_PCT", "SINGAPORE:SHARES", 0.10),
    obj(9,  "SPECIFIC_TRADE", "SHARES", "Invest >= 15% in Tech Stocks", "Hold at least 15% across Technology sector stocks.", "MIN_SECTOR_PCT", "TECH", 0.15),
    obj(10, "SPECIFIC_TRADE", "SHARES", "Short China Shares (>= 5%)", "Hold a Short position of at least 5% on China equities.", "MIN_COUNTRY_CLASS_SHORT_PCT", "CHINA:SHARES", 0.05, "MODERATE"),
    obj(11, "SPECIFIC_TRADE", "SHARES", "Short UK Shares (>= 5%)", "Hold a Short position of at least 5% on UK equities.", "MIN_COUNTRY_CLASS_SHORT_PCT", "UK:SHARES", 0.05, "MODERATE"),
    obj(12, "SPECIFIC_TRADE", "SHARES", "Short US Shares (>= 5%)", "Hold a Short position of at least 5% on US equities.", "MIN_COUNTRY_CLASS_SHORT_PCT", "US:SHARES", 0.05, "MODERATELY_HIGH"),

    # 2. Government Bonds (10)
    obj(13, "SPECIFIC_TRADE", "BONDS", "Invest >= 15% in US 10Y Bonds", "Hold at least 15% in US 10-Year Treasury Bonds.", "MIN_INSTRUMENT_LONG_PCT", "US_10Y", 0.15),
    obj(14, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in India 10Y Bonds", "Hold at least 10% in India 10-Year Government Bonds.", "MIN_INSTRUMENT_LONG_PCT", "IN_10Y", 0.10),
    obj(15, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in UK 10Y Gilts", "Hold at least 10% in UK 10-Year Gilts.", "MIN_INSTRUMENT_LONG_PCT", "UK_10Y", 0.10),
    obj(16, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in German 10Y Bunds", "Hold at least 10% in Germany 10-Year Bunds.", "MIN_INSTRUMENT_LONG_PCT", "DE_10Y", 0.10),
    obj(17, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in China 10Y Bonds", "Hold at least 10% in China 10-Year Government Bonds.", "MIN_INSTRUMENT_LONG_PCT", "CN_10Y", 0.10),
    obj(18, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in Australia 10Y Bonds", "Hold at least 10% in Australia 10-Year Government Bonds.", "MIN_INSTRUMENT_LONG_PCT", "AU_10Y", 0.10),
    obj(19, "SPECIFIC_TRADE", "BONDS", "Invest >= 10% in Singapore 10Y Bonds", "Hold at least 10% in Singapore 10-Year SGS Bonds.", "MIN_INSTRUMENT_LONG_PCT", "SG_10Y", 0.10),
    obj(20, "SPECIFIC_TRADE", "BONDS", "Short US 10Y Bonds (>= 5%)", "Hold a Short position >= 5% on US 10-Year Bonds (rate-hike hedge).", "MIN_INSTRUMENT_SHORT_PCT", "US_10Y", 0.05, "MODERATE"),
    obj(21, "SPECIFIC_TRADE", "BONDS", "Cut Total Bonds Below 15%", "Reduce total Government Bond exposure below 15%.", "MAX_CLASS_PCT", "BONDS", 0.15),
    obj(22, "SPECIFIC_TRADE", "BONDS", "Hold >= 15% in US + India Bonds", "Keep at least 15% combined in US 10Y and India 10Y Bonds.", "MIN_INSTRUMENTS_SUM_PCT", "US_10Y,IN_10Y", 0.15),

    # 3. Crypto Long, Short & Trim (6)
    obj(23, "SPECIFIC_TRADE", "CRYPTO", "Long Bitcoin (>= 2%)", "Hold a Long position of at least 2% in Bitcoin.", "MIN_INSTRUMENT_LONG_PCT", "CRYPTO_BTC", 0.02),
    obj(24, "SPECIFIC_TRADE", "CRYPTO", "Long Crypto (>= 5%)", "Hold at least 5% Long across Crypto assets.", "MIN_CLASS_LONG_PCT", "CRYPTO", 0.05, "MODERATE"),
    obj(25, "SPECIFIC_TRADE", "CRYPTO", "Long Ethereum (>= 2%)", "Hold a Long position of at least 2% in Ethereum.", "MIN_INSTRUMENT_LONG_PCT", "CRYPTO_ETH", 0.02, "MODERATE"),
    obj(26, "SPECIFIC_TRADE", "CRYPTO", "Short Bitcoin (>= 2%)", "Hold a Short position of at least 2% on Bitcoin.", "MIN_INSTRUMENT_SHORT_PCT", "CRYPTO_BTC", 0.02, "MODERATE"),
    obj(27, "SPECIFIC_TRADE", "CRYPTO", "Cut Crypto by 50%", "Reduce total Crypto allocation to at most half its current weight.", "MAX_CLASS_REL_PCT", "CRYPTO", 0.50, "LOW", 1, True),
    obj(28, "SPECIFIC_TRADE", "CRYPTO", "Take Crypto Profits", "Trim any Crypto holding up > 30% to <= 2% of the fund.", "TRIM_WINNING_CLASS_PCT", "CRYPTO", 0.02, "LOW", 1, True),

    # 4. Commodities (8)
    obj(29, "SPECIFIC_TRADE", "COMMODITIES", "Long Gold (>= 10%)", "Hold at least 10% in Gold as a defensive hedge.", "MIN_INSTRUMENT_LONG_PCT", "COMM_GOLD", 0.10),
    obj(30, "SPECIFIC_TRADE", "COMMODITIES", "Heavy Gold Hedge (>= 15%)", "Hold at least 15% in Gold.", "MIN_INSTRUMENT_LONG_PCT", "COMM_GOLD", 0.15),
    obj(31, "SPECIFIC_TRADE", "COMMODITIES", "Short Gold (>= 5%)", "Hold a Short position of at least 5% on Gold.", "MIN_INSTRUMENT_SHORT_PCT", "COMM_GOLD", 0.05, "MODERATE"),
    obj(32, "SPECIFIC_TRADE", "COMMODITIES", "Long WTI Crude Oil (>= 5%)", "Hold a Long position of at least 5% in WTI Crude Oil.", "MIN_INSTRUMENT_LONG_PCT", "COMM_OIL", 0.05, "MODERATE"),
    obj(33, "SPECIFIC_TRADE", "COMMODITIES", "Short Commodities (>= 5%)", "Hold a Short position >= 5% in Oil, Copper, or Natural Gas.", "MIN_CLASS_SHORT_PCT", "COMMODITIES", 0.05, "MODERATE"),
    obj(34, "SPECIFIC_TRADE", "COMMODITIES", "Long Copper (>= 5%)", "Hold a Long position of at least 5% in Copper.", "MIN_INSTRUMENT_LONG_PCT", "COMM_COPPER", 0.05, "MODERATE"),
    obj(35, "SPECIFIC_TRADE", "COMMODITIES", "Long Silver (>= 5%)", "Hold a Long position of at least 5% in Silver.", "MIN_INSTRUMENT_LONG_PCT", "COMM_SILVER", 0.05, "MODERATE"),
    obj(36, "SPECIFIC_TRADE", "COMMODITIES", "Trim Commodities Below 5%", "Reduce total Commodities exposure below 5%.", "MAX_CLASS_PCT", "COMMODITIES", 0.05, "LOW", 1, True),

    # 5. Currencies (6)
    obj(37, "SPECIFIC_TRADE", "FX", "Long EUR/USD (>= 5%)", "Hold a Long position of at least 5% in Euro.", "MIN_INSTRUMENT_LONG_PCT", "FX_EURUSD", 0.05),
    obj(38, "SPECIFIC_TRADE", "FX", "Short EUR/USD (>= 5%)", "Hold a Short position of at least 5% on Euro.", "MIN_INSTRUMENT_SHORT_PCT", "FX_EURUSD", 0.05, "MODERATE"),
    obj(39, "SPECIFIC_TRADE", "FX", "Long GBP/USD (>= 5%)", "Hold a Long position of at least 5% in British Pound.", "MIN_INSTRUMENT_LONG_PCT", "FX_GBPUSD", 0.05),
    obj(40, "SPECIFIC_TRADE", "FX", "Short INR/USD (>= 5%)", "Hold a Short position of at least 5% on Indian Rupee.", "MIN_INSTRUMENT_SHORT_PCT", "FX_INRUSD", 0.05, "MODERATE"),
    obj(41, "SPECIFIC_TRADE", "FX", "Long SGD/USD (>= 5%)", "Hold a Long position of at least 5% in Singapore Dollar.", "MIN_INSTRUMENT_LONG_PCT", "FX_SGDUSD", 0.05),
    obj(42, "SPECIFIC_TRADE", "FX", "Short AUD/USD (>= 5%)", "Hold a Short position of at least 5% on Australian Dollar.", "MIN_INSTRUMENT_SHORT_PCT", "FX_AUDUSD", 0.05, "MODERATE"),

    # 6. Property, Businesses & Startups (10) - Phase 2
    obj(43, "SPECIFIC_TRADE", "PROPERTY", "Invest >= 10% in Property", "Acquire Commercial, 3-BHK, or Penthouse properties >= 10% of fund.", "MIN_CLASS_PCT", "PROPERTY", 0.10, "LOW", 2),
    obj(44, "SPECIFIC_TRADE", "PROPERTY", "Exit 50% of Property", "Sell or initiate exit on at least half of current Property value.", "MAX_CLASS_REL_PCT", "PROPERTY", 0.50, "LOW", 2, True),
    obj(45, "SPECIFIC_TRADE", "PROPERTY", "Exit Losing Property", "Initiate exit on any Property down > 15%.", "NO_CLASS_HOLDING_BELOW_PNL", "PROPERTY", -0.15, "LOW", 2, True),
    obj(46, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Acquire Private Business (>= 10%)", "Invest at least 10% in private Businesses.", "MIN_CLASS_PCT", "BUSINESS", 0.10, "MODERATE", 2),
    obj(47, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Exit Losing Business", "Initiate sale on any Business down > 15%.", "NO_CLASS_HOLDING_BELOW_PNL", "BUSINESS", -0.15, "MODERATE", 2, True),
    obj(48, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Cap Single Illiquid Bet <= 10%", "Keep every individual Property, Business, or Startup <= 10%.", "MAX_SINGLE_ILLIQUID_PCT", "ILLIQUID", 0.10, "LOW", 2, True),
    obj(49, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Allocate >= 5% to Startups", "Invest at least 5% in high-upside Startups.", "MIN_CLASS_PCT", "STARTUPS", 0.05, "MODERATE", 2),
    obj(50, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Exit 50% of Losing Startups", "Sell/write off at least 50% of unlocked loss-making Startups.", "MAX_LOSING_CLASS_REL_PCT", "STARTUPS", 0.50, "MODERATE", 2, True),
    obj(51, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Cash Out 3x Winner Startup", "Exit at least one unlocked Startup valued >= 3x entry cost.", "EXIT_WINNER_STARTUP", "STARTUPS", 3.0, "MODERATE", 2, True),
    obj(52, "SPECIFIC_TRADE", "BUSINESS_STARTUP", "Freeze New Illiquid Purchases", "Make 0 new purchases in Property, Business, or Startups this turn.", "ZERO_NEW_ILLIQUID_BUYS", "ILLIQUID", 0.0, "LOW", 2),

    # 7. Position-Level Profit-Taking & Loss-Cutting (8)
    obj(53, "SPECIFIC_TRADE", "POSITION_MGMT", "Exit Deepest Loser (> 20% down)", "No holding may remain down more than 20% unaddressed.", "NO_HOLDING_BELOW_PNL", "ALL", -0.20, "LOW", 1, True),
    obj(54, "SPECIFIC_TRADE", "POSITION_MGMT", "Trim Any Holding Down > 15%", "Cut or exit any holding currently down more than 15%.", "NO_HOLDING_BELOW_PNL", "ALL", -0.15, "LOW", 1, True),
    obj(55, "SPECIFIC_TRADE", "POSITION_MGMT", "Cut Losing Shorts (> 10% down)", "Close any Short position down more than 10%.", "NO_SHORT_BELOW_PNL", "ALL", -0.10, "MODERATE", 1, True),
    obj(56, "SPECIFIC_TRADE", "POSITION_MGMT", "Trim Overweight Holding", "Ensure no single holding exceeds the mandate single-holding cap.", "MAX_SINGLE_HOLDING_PCT", "MANDATE", 1.0),
    obj(57, "SPECIFIC_TRADE", "POSITION_MGMT", "Hold Core Anchor (>= 20%)", "Keep at least 20% in S&P 500 or US 10-Year Bonds.", "MIN_INSTRUMENTS_SUM_PCT", "US_IDX_SP500,US_10Y", 0.20),
    obj(58, "SPECIFIC_TRADE", "POSITION_MGMT", "Deploy Idle Cash (>= 75% invested)", "Invest at least 75% of total capital across market assets.", "MIN_INVESTED_PCT", "ALL", 0.75),
    obj(59, "SPECIFIC_TRADE", "POSITION_MGMT", "Hold >= 10% Cash Buffer", "Keep at least 10% of the fund in liquid USD Cash.", "MIN_CLASS_PCT", "CASH", 0.10),
    obj(60, "SPECIFIC_TRADE", "POSITION_MGMT", "Close All Short Positions", "Hold 0% in Short positions at the next board review.", "MAX_TOTAL_SHORT_PCT", "ALL", 0.0, "MODERATE", 1, True),

    # =========================================================================
    # PART B: 30 PORTFOLIO BALANCE, MIX, FULL EXIT & RISK (OBJ_61 .. OBJ_90)
    # =========================================================================
    # 1. Full Asset-Class Exits & Bans (7)
    obj(61, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Property Fully (0%)", "Hold 0% in Property (or have exit initiated for all).", "MAX_CLASS_PCT", "PROPERTY", 0.0, "LOW", 2, True),
    obj(62, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Crypto Fully (0%)", "Reduce Crypto allocation to 0% by next review.", "MAX_CLASS_PCT", "CRYPTO", 0.0, "LOW", 1, True),
    obj(63, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Startups Fully (0%)", "Hold 0% in unlocked Startups and make no new entries.", "MAX_CLASS_PCT", "STARTUPS", 0.0, "MODERATE", 2, True),
    obj(64, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Businesses Fully (0%)", "Hold 0% in Businesses (or have exit initiated).", "MAX_CLASS_PCT", "BUSINESS", 0.0, "MODERATE", 2, True),
    obj(65, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Commodities Fully (0%)", "Reduce Commodities exposure to 0%.", "MAX_CLASS_PCT", "COMMODITIES", 0.0, "LOW", 1, True),
    obj(66, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Standalone FX Fully (0%)", "Close all standalone Currency positions.", "MAX_CLASS_PCT", "FX", 0.0, "LOW", 1, True),
    obj(67, "PORTFOLIO_MIX", "FULL_EXIT", "Exit Non-US Equities (0%)", "Hold 0% in non-US Shares.", "MAX_NON_US_SHARES_PCT", "SHARES", 0.0, "LOW", 1, True),

    # 2. Portfolio Allocation Mix & Floors (9)
    obj(68, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Balanced 60/40 Mix", "Hold 50%-65% in Shares and 35%-50% in Bonds + Cash.", "BALANCED_60_40", "SHARES_BONDS_CASH", 0.50),
    obj(69, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Defensive Equity Cap (<= 30%)", "Keep total Shares at or below 30% of the fund.", "MAX_CLASS_PCT", "SHARES", 0.30),
    obj(70, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Growth Equity Floor (>= 50%)", "Keep at least 50% of the fund in Shares.", "MIN_CLASS_PCT", "SHARES", 0.50, "MODERATE"),
    obj(71, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Safe Assets Mandate", "Keep Cash + Gov. Bonds >= mandate minimum.", "MIN_SAFE_ASSETS_MANDATE", "MANDATE", 1.0),
    obj(72, "PORTFOLIO_MIX", "ALLOCATION_MIX", "High Cash Reserve (>= 20%)", "Hold at least 20% of the fund in USD Cash.", "MIN_CLASS_PCT", "CASH", 0.20),
    obj(73, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Low Cash Drag (<= 10%)", "Keep idle Cash at or below 10% of the fund.", "MAX_CLASS_PCT", "CASH", 0.10),
    obj(74, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Income Focus (>= 40%)", "Hold at least 40% in yield assets (Bonds + Property).", "MIN_INCOME_ASSETS_PCT", "BONDS,PROPERTY", 0.40),
    obj(75, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Inflation Shield (>= 20%)", "Hold >= 20% combined in Commodities + Property.", "MIN_CLASSES_SUM_PCT", "COMMODITIES,PROPERTY", 0.20),
    obj(76, "PORTFOLIO_MIX", "ALLOCATION_MIX", "Cap Illiquid Assets (<= 25%)", "Keep Property + Business + Startups <= 25% of fund.", "MAX_ILLIQUID_PCT", "ILLIQUID", 0.25, "LOW", 2),

    # 3. Geographic & Currency Balance (6)
    obj(77, "PORTFOLIO_MIX", "GEOGRAPHY", "Global Diversification (>= 4 countries)", "Hold investments across at least 4 distinct countries.", "MIN_COUNTRY_COUNT", "ALL", 4.0),
    obj(78, "PORTFOLIO_MIX", "GEOGRAPHY", "Cap Single-Country Exposure (<= 40%)", "Keep every individual country <= 40% of the fund.", "MAX_SINGLE_COUNTRY_PCT", "ALL", 0.40),
    obj(79, "PORTFOLIO_MIX", "GEOGRAPHY", "Home-Market Anchor (>= 20%)", "Invest at least 20% in the family office's home country.", "MIN_HOME_COUNTRY_PCT", "HOME", 0.20),
    obj(80, "PORTFOLIO_MIX", "GEOGRAPHY", "Asia-Pacific Tilt (>= 30%)", "Hold >= 30% across India, China, Singapore, Australia.", "MIN_COUNTRIES_SUM_PCT", "INDIA,CHINA,SINGAPORE,AUSTRALIA", 0.30),
    obj(81, "PORTFOLIO_MIX", "GEOGRAPHY", "US & Europe Core (>= 50%)", "Hold >= 50% across US, UK, and Germany.", "MIN_COUNTRIES_SUM_PCT", "US,UK,GERMANY", 0.50),
    obj(82, "PORTFOLIO_MIX", "GEOGRAPHY", "USD-Denominated Book (>= 60%)", "Keep at least 60% of the fund in USD-denominated assets.", "MIN_CURRENCY_PCT", "USD", 0.60),

    # 4. Risk, Liquidity & Performance Discipline (8)
    obj(83, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Hit Half-Year Return Target", "Deliver at least the half-year compounded return target.", "MIN_RETURN_6M_TARGET", "MANDATE", 1.0),
    obj(84, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Stay Within Max Drawdown Limit", "Keep worst 6-month fall <= mandate max fall limit.", "MAX_DRAWDOWN_6M_MANDATE", "MANDATE", 1.0),
    obj(85, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Liquid Assets Floor (>= 75%)", "Keep >= 75% in Cash + Bonds + Shares + Commodities + Crypto.", "MIN_LIQUID_PCT", "LIQUID", 0.75),
    obj(86, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Strict Concentration Cap (<= 15%)", "Keep every individual holding <= 15% of the fund.", "MAX_SINGLE_HOLDING_PCT", "FIXED", 0.15),
    obj(87, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Low Trading Turnover (<= 0.4% fees)", "Keep total trading/exit fees <= 0.4% of fund value this turn.", "MAX_FEES_6M_PCT", "FEES", 0.004),
    obj(88, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Deliver Positive 6-Month Return", "Finish the 6-month period with a positive net return (> 0%).", "MIN_RETURN_6M_PCT", "FIXED", 0.0),
    obj(89, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Beat US 3M T-Bill Rate", "Outperform the 6-month US Treasury Bill cash return.", "BEAT_TBILL_6M", "US_TBILL_3M", 0.0),
    obj(90, "PORTFOLIO_MIX", "RISK_DISCIPLINE", "Cap High-Volatility Assets (<= 10%)", "Keep Crypto + Startups combined <= 10% of the fund.", "MAX_CLASSES_SUM_PCT", "CRYPTO,STARTUPS", 0.10),
]


def main():
    assert len(JOB_OFFERS) == 5, f"Expected 5 offers, got {len(JOB_OFFERS)}"
    assert len(OBJECTIVES) == 90, f"Expected 90 objectives, got {len(OBJECTIVES)}"
    specific = sum(1 for o in OBJECTIVES if o["group"] == "SPECIFIC_TRADE")
    mix = sum(1 for o in OBJECTIVES if o["group"] == "PORTFOLIO_MIX")
    assert specific == 60 and mix == 30, f"Expected 60/30 split, got {specific}/{mix}"

    offers_path = os.path.join(OUT_DIR, "job_offers.json")
    with open(offers_path, "w") as f:
        json.dump(JOB_OFFERS, f, indent=2)

    obj_json_path = os.path.join(OUT_DIR, "objectives.json")
    with open(obj_json_path, "w") as f:
        json.dump(OBJECTIVES, f, indent=2)

    obj_csv_path = os.path.join(OUT_DIR, "objectives.csv")
    with open(obj_csv_path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(OBJECTIVES[0].keys()))
        w.writeheader()
        w.writerows(OBJECTIVES)

    print(f"Wrote {len(JOB_OFFERS)} job offers -> {offers_path}")
    print(f"Wrote {len(OBJECTIVES)} objectives ({specific} specific, {mix} portfolio/mix) -> {obj_json_path} & {obj_csv_path}")


if __name__ == "__main__":
    main()

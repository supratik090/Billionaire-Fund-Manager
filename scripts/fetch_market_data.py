#!/usr/bin/env python3
from __future__ import annotations
"""
Fund Boss - Weekly Market & Property Data Fetcher (Jan 2020 - Dec 2026)
Pure Python stdlib (no external packages required).
Outputs Room-DB-ready CSV files into ./data/
"""

import csv
import json
import math
import os
import random
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timezone

START_TS = int(datetime(2020, 1, 1, tzinfo=timezone.utc).timestamp())
END_TS = int(datetime(2026, 12, 23, tzinfo=timezone.utc).timestamp())
OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
os.makedirs(OUT_DIR, exist_ok=True)

# ---------------------------------------------------------------------------
# 1. EQUITIES: 7 Indices + 105 Stocks (5 Tech, 5 Oil/Energy, 5 Services each)
# ---------------------------------------------------------------------------
EQUITIES = [
    # US (USD)
    ("US_IDX_SP500", "^GSPC", "S&P 500", "SHARES_INDEX", "INDEX", "US", "USD"),
    ("US_TECH_AAPL", "AAPL", "Apple Inc.", "SHARES", "TECH", "US", "USD"),
    ("US_TECH_MSFT", "MSFT", "Microsoft Corp.", "SHARES", "TECH", "US", "USD"),
    ("US_TECH_NVDA", "NVDA", "NVIDIA Corp.", "SHARES", "TECH", "US", "USD"),
    ("US_TECH_GOOGL", "GOOGL", "Alphabet Inc.", "SHARES", "TECH", "US", "USD"),
    ("US_TECH_META", "META", "Meta Platforms Inc.", "SHARES", "TECH", "US", "USD"),
    ("US_OIL_XOM", "XOM", "Exxon Mobil Corp.", "SHARES", "OIL_ENERGY", "US", "USD"),
    ("US_OIL_CVX", "CVX", "Chevron Corp.", "SHARES", "OIL_ENERGY", "US", "USD"),
    ("US_OIL_COP", "COP", "ConocoPhillips", "SHARES", "OIL_ENERGY", "US", "USD"),
    ("US_OIL_SLB", "SLB", "SLB (Schlumberger)", "SHARES", "OIL_ENERGY", "US", "USD"),
    ("US_OIL_EOG", "EOG", "EOG Resources", "SHARES", "OIL_ENERGY", "US", "USD"),
    ("US_SVC_AMZN", "AMZN", "Amazon.com Inc.", "SHARES", "SERVICES", "US", "USD"),
    ("US_SVC_JPM", "JPM", "JPMorgan Chase & Co.", "SHARES", "SERVICES", "US", "USD"),
    ("US_SVC_V", "V", "Visa Inc.", "SHARES", "SERVICES", "US", "USD"),
    ("US_SVC_UNH", "UNH", "UnitedHealth Group", "SHARES", "SERVICES", "US", "USD"),
    ("US_SVC_WMT", "WMT", "Walmart Inc.", "SHARES", "SERVICES", "US", "USD"),

    # INDIA (INR)
    ("IN_IDX_NIFTY50", "^NSEI", "Nifty 50", "SHARES_INDEX", "INDEX", "INDIA", "INR"),
    ("IN_TECH_TCS", "TCS.NS", "Tata Consultancy Services", "SHARES", "TECH", "INDIA", "INR"),
    ("IN_TECH_INFY", "INFY.NS", "Infosys Ltd.", "SHARES", "TECH", "INDIA", "INR"),
    ("IN_TECH_HCL", "HCLTECH.NS", "HCL Technologies", "SHARES", "TECH", "INDIA", "INR"),
    ("IN_TECH_WIPRO", "WIPRO.NS", "Wipro Ltd.", "SHARES", "TECH", "INDIA", "INR"),
    ("IN_TECH_TECHM", "TECHM.NS", "Tech Mahindra Ltd.", "SHARES", "TECH", "INDIA", "INR"),
    ("IN_OIL_RELIANCE", "RELIANCE.NS", "Reliance Industries", "SHARES", "OIL_ENERGY", "INDIA", "INR"),
    ("IN_OIL_ONGC", "ONGC.NS", "ONGC", "SHARES", "OIL_ENERGY", "INDIA", "INR"),
    ("IN_OIL_BPCL", "BPCL.NS", "Bharat Petroleum", "SHARES", "OIL_ENERGY", "INDIA", "INR"),
    ("IN_OIL_IOC", "IOC.NS", "Indian Oil Corp.", "SHARES", "OIL_ENERGY", "INDIA", "INR"),
    ("IN_OIL_NTPC", "NTPC.NS", "NTPC Ltd.", "SHARES", "OIL_ENERGY", "INDIA", "INR"),
    ("IN_SVC_AIRTEL", "BHARTIARTL.NS", "Bharti Airtel", "SHARES", "SERVICES", "INDIA", "INR"),
    ("IN_SVC_HDFCBANK", "HDFCBANK.NS", "HDFC Bank", "SHARES", "SERVICES", "INDIA", "INR"),
    ("IN_SVC_BAJFIN", "BAJFINANCE.NS", "Bajaj Finance", "SHARES", "SERVICES", "INDIA", "INR"),
    ("IN_SVC_LT", "LT.NS", "Larsen & Toubro", "SHARES", "SERVICES", "INDIA", "INR"),
    ("IN_SVC_ADANIPORTS", "ADANIPORTS.NS", "Adani Ports", "SHARES", "SERVICES", "INDIA", "INR"),

    # UK (GBP)
    ("UK_IDX_FTSE100", "^FTSE", "FTSE 100", "SHARES_INDEX", "INDEX", "UK", "GBP"),
    ("UK_TECH_SGE", "SGE.L", "Sage Group", "SHARES", "TECH", "UK", "GBP"),
    ("UK_TECH_AUTO", "AUTO.L", "Auto Trader Group", "SHARES", "TECH", "UK", "GBP"),
    ("UK_TECH_HLMA", "HLMA.L", "Halma plc", "SHARES", "TECH", "UK", "GBP"),
    ("UK_TECH_SMIN", "SMIN.L", "Smiths Group", "SHARES", "TECH", "UK", "GBP"),
    ("UK_TECH_RMV", "RMV.L", "Rightmove plc", "SHARES", "TECH", "UK", "GBP"),
    ("UK_OIL_SHEL", "SHEL.L", "Shell plc", "SHARES", "OIL_ENERGY", "UK", "GBP"),
    ("UK_OIL_BP", "BP.L", "BP plc", "SHARES", "OIL_ENERGY", "UK", "GBP"),
    ("UK_OIL_SSE", "SSE.L", "SSE plc", "SHARES", "OIL_ENERGY", "UK", "GBP"),
    ("UK_OIL_CNA", "CNA.L", "Centrica plc", "SHARES", "OIL_ENERGY", "UK", "GBP"),
    ("UK_OIL_NG", "NG.L", "National Grid plc", "SHARES", "OIL_ENERGY", "UK", "GBP"),
    ("UK_SVC_REL", "REL.L", "RELX plc", "SHARES", "SERVICES", "UK", "GBP"),
    ("UK_SVC_EXPN", "EXPN.L", "Experian plc", "SHARES", "SERVICES", "UK", "GBP"),
    ("UK_SVC_VOD", "VOD.L", "Vodafone Group", "SHARES", "SERVICES", "UK", "GBP"),
    ("UK_SVC_BT", "BT-A.L", "BT Group", "SHARES", "SERVICES", "UK", "GBP"),
    ("UK_SVC_CPG", "CPG.L", "Compass Group", "SHARES", "SERVICES", "UK", "GBP"),

    # CHINA (CSI 300 in CNY; HK stocks in HKD; ADRs in USD)
    ("CN_IDX_CSI300", "000300.SS", "CSI 300", "SHARES_INDEX", "INDEX", "CHINA", "CNY"),
    ("CN_TECH_TENCENT", "0700.HK", "Tencent Holdings", "SHARES", "TECH", "CHINA", "HKD"),
    ("CN_TECH_BABA", "9988.HK", "Alibaba Group", "SHARES", "TECH", "CHINA", "HKD"),
    ("CN_TECH_XIAOMI", "1810.HK", "Xiaomi Corp.", "SHARES", "TECH", "CHINA", "HKD"),
    ("CN_TECH_MEITUAN", "3690.HK", "Meituan", "SHARES", "TECH", "CHINA", "HKD"),
    ("CN_TECH_BIDU", "BIDU", "Baidu Inc.", "SHARES", "TECH", "CHINA", "USD"),
    ("CN_OIL_PETROCHINA", "0857.HK", "PetroChina", "SHARES", "OIL_ENERGY", "CHINA", "HKD"),
    ("CN_OIL_CNOOC", "0883.HK", "CNOOC Ltd.", "SHARES", "OIL_ENERGY", "CHINA", "HKD"),
    ("CN_OIL_SINOPEC", "0386.HK", "Sinopec Corp.", "SHARES", "OIL_ENERGY", "CHINA", "HKD"),
    ("CN_OIL_SHENHUA", "1088.HK", "China Shenhua Energy", "SHARES", "OIL_ENERGY", "CHINA", "HKD"),
    ("CN_OIL_COAL", "1898.HK", "China Coal Energy", "SHARES", "OIL_ENERGY", "CHINA", "HKD"),
    ("CN_SVC_CHINAMOBILE", "0941.HK", "China Mobile", "SHARES", "SERVICES", "CHINA", "HKD"),
    ("CN_SVC_PINGAN", "2318.HK", "Ping An Insurance", "SHARES", "SERVICES", "CHINA", "HKD"),
    ("CN_SVC_ICBC", "1398.HK", "ICBC", "SHARES", "SERVICES", "CHINA", "HKD"),
    ("CN_SVC_CHINALIFE", "2628.HK", "China Life Insurance", "SHARES", "SERVICES", "CHINA", "HKD"),
    ("CN_SVC_TCOM", "TCOM", "Trip.com Group", "SHARES", "SERVICES", "CHINA", "USD"),

    # GERMANY (EUR)
    ("DE_IDX_DAX", "^GDAXI", "DAX 40", "SHARES_INDEX", "INDEX", "GERMANY", "EUR"),
    ("DE_TECH_SAP", "SAP.DE", "SAP SE", "SHARES", "TECH", "GERMANY", "EUR"),
    ("DE_TECH_IFX", "IFX.DE", "Infineon Technologies", "SHARES", "TECH", "GERMANY", "EUR"),
    ("DE_TECH_SIE", "SIE.DE", "Siemens AG", "SHARES", "TECH", "GERMANY", "EUR"),
    ("DE_TECH_NEM", "NEM.DE", "Nemetschek SE", "SHARES", "TECH", "GERMANY", "EUR"),
    ("DE_TECH_TMV", "TMV.DE", "TeamViewer SE", "SHARES", "TECH", "GERMANY", "EUR"),
    ("DE_OIL_EOAN", "EOAN.DE", "E.ON SE", "SHARES", "OIL_ENERGY", "GERMANY", "EUR"),
    ("DE_OIL_RWE", "RWE.DE", "RWE AG", "SHARES", "OIL_ENERGY", "GERMANY", "EUR"),
    ("DE_OIL_NDX1", "NDX1.DE", "Nordex SE", "SHARES", "OIL_ENERGY", "GERMANY", "EUR"),
    ("DE_OIL_S92", "S92.DE", "SMA Solar Technology", "SHARES", "OIL_ENERGY", "GERMANY", "EUR"),
    ("DE_OIL_BAS", "BAS.DE", "BASF SE", "SHARES", "OIL_ENERGY", "GERMANY", "EUR"),
    ("DE_SVC_DTE", "DTE.DE", "Deutsche Telekom", "SHARES", "SERVICES", "GERMANY", "EUR"),
    ("DE_SVC_DHL", "DHL.DE", "DHL Group", "SHARES", "SERVICES", "GERMANY", "EUR"),
    ("DE_SVC_ALV", "ALV.DE", "Allianz SE", "SHARES", "SERVICES", "GERMANY", "EUR"),
    ("DE_SVC_DBK", "DBK.DE", "Deutsche Bank", "SHARES", "SERVICES", "GERMANY", "EUR"),
    ("DE_SVC_MUV2", "MUV2.DE", "Munich Re", "SHARES", "SERVICES", "GERMANY", "EUR"),

    # AUSTRALIA (AUD)
    ("AU_IDX_ASX200", "^AXJO", "ASX 200", "SHARES_INDEX", "INDEX", "AUSTRALIA", "AUD"),
    ("AU_TECH_WTC", "WTC.AX", "WiseTech Global", "SHARES", "TECH", "AUSTRALIA", "AUD"),
    ("AU_TECH_XRO", "XRO.AX", "Xero Ltd.", "SHARES", "TECH", "AUSTRALIA", "AUD"),
    ("AU_TECH_TNE", "TNE.AX", "TechnologyOne", "SHARES", "TECH", "AUSTRALIA", "AUD"),
    ("AU_TECH_NXT", "NXT.AX", "NEXTDC Ltd.", "SHARES", "TECH", "AUSTRALIA", "AUD"),
    ("AU_TECH_CPU", "CPU.AX", "Computershare", "SHARES", "TECH", "AUSTRALIA", "AUD"),
    ("AU_OIL_WDS", "WDS.AX", "Woodside Energy", "SHARES", "OIL_ENERGY", "AUSTRALIA", "AUD"),
    ("AU_OIL_STO", "STO.AX", "Santos Ltd.", "SHARES", "OIL_ENERGY", "AUSTRALIA", "AUD"),
    ("AU_OIL_VEA", "VEA.AX", "Viva Energy", "SHARES", "OIL_ENERGY", "AUSTRALIA", "AUD"),
    ("AU_OIL_BPT", "BPT.AX", "Beach Energy", "SHARES", "OIL_ENERGY", "AUSTRALIA", "AUD"),
    ("AU_OIL_WHC", "WHC.AX", "Whitehaven Coal", "SHARES", "OIL_ENERGY", "AUSTRALIA", "AUD"),
    ("AU_SVC_TLS", "TLS.AX", "Telstra Group", "SHARES", "SERVICES", "AUSTRALIA", "AUD"),
    ("AU_SVC_WES", "WES.AX", "Wesfarmers Ltd.", "SHARES", "SERVICES", "AUSTRALIA", "AUD"),
    ("AU_SVC_TCL", "TCL.AX", "Transurban Group", "SHARES", "SERVICES", "AUSTRALIA", "AUD"),
    ("AU_SVC_WOW", "WOW.AX", "Woolworths Group", "SHARES", "SERVICES", "AUSTRALIA", "AUD"),
    ("AU_SVC_CBA", "CBA.AX", "Commonwealth Bank", "SHARES", "SERVICES", "AUSTRALIA", "AUD"),

    # SINGAPORE (SGD)
    ("SG_IDX_STI", "^STI", "Straits Times Index", "SHARES_INDEX", "INDEX", "SINGAPORE", "SGD"),
    ("SG_TECH_V03", "V03.SI", "Venture Corp.", "SHARES", "TECH", "SINGAPORE", "SGD"),
    ("SG_TECH_S63", "S63.SI", "ST Engineering", "SHARES", "TECH", "SINGAPORE", "SGD"),
    ("SG_TECH_BN2", "BN2.SI", "Valuetronics", "SHARES", "TECH", "SINGAPORE", "SGD"),
    ("SG_TECH_AWX", "AWX.SI", "AEM Holdings", "SHARES", "TECH", "SINGAPORE", "SGD"),
    ("SG_TECH_558", "558.SI", "UMS Integration", "SHARES", "TECH", "SINGAPORE", "SGD"),
    ("SG_OIL_U96", "U96.SI", "Sembcorp Industries", "SHARES", "OIL_ENERGY", "SINGAPORE", "SGD"),
    ("SG_OIL_BN4", "BN4.SI", "Keppel Ltd.", "SHARES", "OIL_ENERGY", "SINGAPORE", "SGD"),
    ("SG_OIL_BS6", "BS6.SI", "Yangzijiang Shipbuilding", "SHARES", "OIL_ENERGY", "SINGAPORE", "SGD"),
    ("SG_OIL_5WH", "5WH.SI", "Rex International", "SHARES", "OIL_ENERGY", "SINGAPORE", "SGD"),
    ("SG_OIL_E5H", "E5H.SI", "Golden Agri-Resources", "SHARES", "OIL_ENERGY", "SINGAPORE", "SGD"),
    ("SG_SVC_Z74", "Z74.SI", "Singtel", "SHARES", "SERVICES", "SINGAPORE", "SGD"),
    ("SG_SVC_C6L", "C6L.SI", "Singapore Airlines", "SHARES", "SERVICES", "SINGAPORE", "SGD"),
    ("SG_SVC_C52", "C52.SI", "ComfortDelGro", "SHARES", "SERVICES", "SINGAPORE", "SGD"),
    ("SG_SVC_S68", "S68.SI", "Singapore Exchange (SGX)", "SHARES", "SERVICES", "SINGAPORE", "SGD"),
    ("SG_SVC_D05", "D05.SI", "DBS Group", "SHARES", "SERVICES", "SINGAPORE", "SGD"),
]

# ---------------------------------------------------------------------------
# 2. MACRO, FX, COMMODITIES, CRYPTO, US RATES
# ---------------------------------------------------------------------------
OTHER_TICKERS = [
    # Top 5 Commodities (USD)
    ("COMM_GOLD",   "GC=F",    "Gold Futures (USD/oz)",        "COMMODITIES", "PRECIOUS_METALS", "GLOBAL", "USD", "PRICE_USD"),
    ("COMM_SILVER", "SI=F",    "Silver Futures (USD/oz)",      "COMMODITIES", "PRECIOUS_METALS", "GLOBAL", "USD", "PRICE_USD"),
    ("COMM_OIL",    "CL=F",    "WTI Crude Oil (USD/bbl)",      "COMMODITIES", "ENERGY",          "GLOBAL", "USD", "PRICE_USD"),
    ("COMM_NATGAS", "NG=F",    "Natural Gas (USD/MMBtu)",      "COMMODITIES", "ENERGY",          "GLOBAL", "USD", "PRICE_USD"),
    ("COMM_COPPER", "HG=F",    "Copper Futures (USD/lb)",      "COMMODITIES", "INDUSTRIAL",      "GLOBAL", "USD", "PRICE_USD"),
    # Top 5 Crypto (USD)
    ("CRYPTO_BTC",  "BTC-USD", "Bitcoin (USD)",                "CRYPTO",      "CRYPTO",          "GLOBAL", "USD", "PRICE_USD"),
    ("CRYPTO_ETH",  "ETH-USD", "Ethereum (USD)",               "CRYPTO",      "CRYPTO",          "GLOBAL", "USD", "PRICE_USD"),
    ("CRYPTO_BNB",  "BNB-USD", "BNB (USD)",                    "CRYPTO",      "CRYPTO",          "GLOBAL", "USD", "PRICE_USD"),
    ("CRYPTO_XRP",  "XRP-USD", "XRP (USD)",                    "CRYPTO",      "CRYPTO",          "GLOBAL", "USD", "PRICE_USD"),
    ("CRYPTO_ADA",  "ADA-USD", "Cardano (USD)",                "CRYPTO",      "CRYPTO",          "GLOBAL", "USD", "PRICE_USD"),
    # US Rates & FX
    ("US_TBILL_3M", "^IRX", "US 3-Month T-Bill Yield", "CASH", "RATES", "US", "USD", "YIELD_PCT"),
    ("US_10Y", "^TNX", "US 10-Year Treasury Yield", "BONDS", "BONDS", "US", "USD", "YIELD_PCT"),
    ("FX_GBPUSD", "GBPUSD=X", "GBP to USD", "FX", "FX", "UK", "GBP", "FX_USD_PER_UNIT"),
    ("FX_EURUSD", "EURUSD=X", "EUR to USD", "FX", "FX", "GERMANY", "EUR", "FX_USD_PER_UNIT"),
    ("FX_CNYUSD", "CNYUSD=X", "CNY to USD", "FX", "FX", "CHINA", "CNY", "FX_USD_PER_UNIT"),
    ("FX_INRUSD", "INRUSD=X", "INR to USD", "FX", "FX", "INDIA", "INR", "FX_USD_PER_UNIT"),
    ("FX_AUDUSD", "AUDUSD=X", "AUD to USD", "FX", "FX", "AUSTRALIA", "AUD", "FX_USD_PER_UNIT"),
    ("FX_SGDUSD", "SGDUSD=X", "SGD to USD", "FX", "FX", "SINGAPORE", "SGD", "FX_USD_PER_UNIT"),
    ("FX_HKDUSD", "HKDUSD=X", "HKD to USD", "FX", "FX", "CHINA", "HKD", "FX_USD_PER_UNIT"),
]

# Non-US 10Y Bond Yields (historical 2020-2026 semi-annual curves interpolated weekly)
FRED_BONDS = []

ANCHORED_BONDS = [
    (
        "UK_10Y", "UK10Y", "UK 10-Year Gilt Yield", "BONDS", "BONDS", "UK", "GBP", "YIELD_PCT",
        [
            ("2020-01-01", 0.78), ("2020-06-01", 0.22), ("2020-12-01", 0.28),
            ("2021-06-01", 0.75), ("2021-12-01", 0.92), ("2022-06-01", 2.35),
            ("2022-10-01", 4.15), ("2022-12-01", 3.55), ("2023-06-01", 4.35),
            ("2023-12-01", 3.85), ("2024-06-01", 4.20), ("2024-12-01", 4.45),
            ("2025-06-01", 4.55), ("2025-12-01", 4.65), ("2026-06-01", 4.90),
            ("2026-12-21", 4.95),
        ],
    ),
    (
        "DE_10Y", "DE10Y", "Germany 10-Year Bund Yield", "BONDS", "BONDS", "GERMANY", "EUR", "YIELD_PCT",
        [
            ("2020-01-01", -0.22), ("2020-06-01", -0.45), ("2020-12-01", -0.57),
            ("2021-06-01", -0.20), ("2021-12-01", -0.18), ("2022-06-01", 1.45),
            ("2022-12-01", 2.15), ("2023-06-01", 2.42), ("2023-12-01", 2.12),
            ("2024-06-01", 2.52), ("2024-12-01", 2.32), ("2025-06-01", 2.65),
            ("2025-12-01", 2.75), ("2026-06-01", 3.15), ("2026-12-21", 3.20),
        ],
    ),
    (
        "IN_10Y", "IN10Y", "India 10-Year Gov Bond Yield", "BONDS", "BONDS", "INDIA", "INR", "YIELD_PCT",
        [
            ("2020-01-01", 6.56), ("2020-06-01", 5.88), ("2020-12-01", 5.92),
            ("2021-06-01", 6.04), ("2021-12-01", 6.42), ("2022-06-01", 7.45),
            ("2022-12-01", 7.32), ("2023-06-01", 7.08), ("2023-12-01", 7.22),
            ("2024-06-01", 7.01), ("2024-12-01", 6.78), ("2025-06-01", 6.72),
            ("2025-12-01", 6.85), ("2026-06-01", 7.15), ("2026-12-21", 7.22),
        ],
    ),
    (
        "AU_10Y", "AU10Y", "Australia 10-Year Gov Bond Yield", "BONDS", "BONDS", "AUSTRALIA", "AUD", "YIELD_PCT",
        [
            ("2020-01-01", 1.25), ("2020-06-01", 0.90), ("2020-12-01", 0.98),
            ("2021-06-01", 1.54), ("2021-12-01", 1.65), ("2022-06-01", 3.65),
            ("2022-12-01", 3.72), ("2023-06-01", 3.98), ("2023-12-01", 4.10),
            ("2024-06-01", 4.22), ("2024-12-01", 4.30), ("2025-06-01", 4.25),
            ("2025-12-01", 4.40), ("2026-06-01", 4.78), ("2026-12-21", 4.82),
        ],
    ),
    (
        "CN_10Y", "CGB10Y", "China 10-Year Gov Bond Yield", "BONDS", "BONDS", "CHINA", "CNY", "YIELD_PCT",
        [
            ("2020-01-01", 3.13), ("2020-06-01", 2.85), ("2020-12-01", 3.25),
            ("2021-06-01", 3.09), ("2021-12-01", 2.82), ("2022-06-01", 2.80),
            ("2022-12-01", 2.88), ("2023-06-01", 2.68), ("2023-12-01", 2.62),
            ("2024-06-01", 2.26), ("2024-12-01", 1.78), ("2025-06-01", 1.66),
            ("2025-12-01", 1.82), ("2026-06-01", 1.85), ("2026-12-21", 1.80),
        ],
    ),
    (
        "SG_10Y", "SGS10Y", "Singapore 10-Year Gov Bond Yield", "BONDS", "BONDS", "SINGAPORE", "SGD", "YIELD_PCT",
        [
            ("2020-01-01", 1.68), ("2020-06-01", 0.90), ("2020-12-01", 0.88),
            ("2021-06-01", 1.52), ("2021-12-01", 1.67), ("2022-06-01", 2.98),
            ("2022-12-01", 3.09), ("2023-06-01", 3.05), ("2023-12-01", 2.71),
            ("2024-06-01", 3.24), ("2024-12-01", 2.85), ("2025-06-01", 2.55),
            ("2025-12-01", 2.65), ("2026-06-01", 2.60), ("2026-12-21", 2.55),
        ],
    ),
]

# ---------------------------------------------------------------------------
# 3. PROPERTIES: 7 Cities x 10 Named Properties
#    (4 Commercial, 4 3-BHK Flats, 2 Penthouses per city = 70 properties)
# ---------------------------------------------------------------------------
CITY_CONFIGS = {
    "New York":  {"country": "US",        "price_mult": 1.00, "comm_cagr": -0.025, "flat_cagr": 0.045, "pent_cagr": 0.055, "comm_rent_g": 0.015, "flat_rent_g": 0.048, "pent_rent_g": 0.050},
    "London":    {"country": "UK",        "price_mult": 0.85, "comm_cagr": -0.010, "flat_cagr": 0.025, "pent_cagr": 0.030, "comm_rent_g": 0.025, "flat_rent_g": 0.062, "pent_rent_g": 0.045},
    "Mumbai":    {"country": "INDIA",     "price_mult": 0.35, "comm_cagr":  0.065, "flat_cagr": 0.075, "pent_cagr": 0.090, "comm_rent_g": 0.060, "flat_rent_g": 0.070, "pent_rent_g": 0.080},
    "Shanghai":  {"country": "CHINA",     "price_mult": 0.65, "comm_cagr": -0.050, "flat_cagr": -0.035, "pent_cagr": -0.025, "comm_rent_g": -0.020, "flat_rent_g": -0.010, "pent_rent_g": 0.000},
    "Frankfurt": {"country": "GERMANY",   "price_mult": 0.60, "comm_cagr": -0.030, "flat_cagr": 0.005, "pent_cagr": 0.015, "comm_rent_g": 0.020, "flat_rent_g": 0.042, "pent_rent_g": 0.035},
    "Sydney":    {"country": "AUSTRALIA", "price_mult": 0.70, "comm_cagr":  0.020, "flat_cagr": 0.060, "pent_cagr": 0.070, "comm_rent_g": 0.030, "flat_rent_g": 0.068, "pent_rent_g": 0.055},
    "Singapore": {"country": "SINGAPORE", "price_mult": 0.80, "comm_cagr":  0.035, "flat_cagr": 0.065, "pent_cagr": 0.075, "comm_rent_g": 0.045, "flat_rent_g": 0.065, "pent_rent_g": 0.060},
}

NAMED_PROPERTIES = {
    "New York": [
        ("COMMERCIAL", "Hudson Yards Tower One",        4_500_000, 0.058),
        ("COMMERCIAL", "Midtown Lexington Plaza",       3_200_000, 0.062),
        ("COMMERCIAL", "SoHo Broadway Retail Flagship", 2_400_000, 0.052),
        ("COMMERCIAL", "Red Hook Logistics Terminal",   5_000_000, 0.065),
        ("FLAT_3BHK",  "Tribeca Loft 3-BHK",            1_400_000, 0.038),
        ("FLAT_3BHK",  "Upper West Riverside 3-BHK",    1_150_000, 0.041),
        ("FLAT_3BHK",  "Battery Park 3-BHK Residence",  1_600_000, 0.036),
        ("FLAT_3BHK",  "Long Island City 3-BHK Suite",    950_000, 0.044),
        ("PENTHOUSE",  "Central Park South Penthouse",  6_500_000, 0.028),
        ("PENTHOUSE",  "Billionaires' Row Crown Suite", 9_000_000, 0.025),
    ],
    "London": [
        ("COMMERCIAL", "Canary Wharf One Exchange",     4_500_000, 0.058),
        ("COMMERCIAL", "Bishopsgate City Tower",        3_200_000, 0.062),
        ("COMMERCIAL", "Regent Street Corner Retail",   2_400_000, 0.052),
        ("COMMERCIAL", "Thames Gateway Logistics Hub",  5_000_000, 0.065),
        ("FLAT_3BHK",  "South Kensington 3-BHK",        1_400_000, 0.038),
        ("FLAT_3BHK",  "Battersea Riverside 3-BHK",     1_150_000, 0.041),
        ("FLAT_3BHK",  "Marylebone Mews 3-BHK",         1_600_000, 0.036),
        ("FLAT_3BHK",  "Greenwich Peninsula 3-BHK",       950_000, 0.044),
        ("PENTHOUSE",  "Mayfair Grosvenor Penthouse",   6_500_000, 0.028),
        ("PENTHOUSE",  "One Hyde Park Crown Penthouse", 9_000_000, 0.025),
    ],
    "Mumbai": [
        ("COMMERCIAL", "BKC Tower One",                 4_500_000, 0.058),
        ("COMMERCIAL", "Lower Parel Tech Park",         3_200_000, 0.062),
        ("COMMERCIAL", "Linking Road Flagship Retail",  2_400_000, 0.052),
        ("COMMERCIAL", "Bhiwandi Logistics Centre",     5_000_000, 0.065),
        ("FLAT_3BHK",  "Bandra West Pali Hill 3-BHK",   1_400_000, 0.038),
        ("FLAT_3BHK",  "Worli Sea Face 3-BHK",          1_150_000, 0.041),
        ("FLAT_3BHK",  "Nariman Point Harbour 3-BHK",   1_600_000, 0.036),
        ("FLAT_3BHK",  "Powai Lakeview 3-BHK",            950_000, 0.044),
        ("PENTHOUSE",  "Malabar Hill Sky Penthouse",    6_500_000, 0.028),
        ("PENTHOUSE",  "Worli Seafront Crown Penthouse",9_000_000, 0.025),
    ],
    "Shanghai": [
        ("COMMERCIAL", "Lujiazui IFC East Tower",       4_500_000, 0.058),
        ("COMMERCIAL", "Zhangjiang Hi-Tech Plaza",      3_200_000, 0.062),
        ("COMMERCIAL", "Nanjing West Retail Arcade",    2_400_000, 0.052),
        ("COMMERCIAL", "Yangshan Port Logistics Park",  5_000_000, 0.065),
        ("FLAT_3BHK",  "French Concession 3-BHK",       1_400_000, 0.038),
        ("FLAT_3BHK",  "Pudong Bund View 3-BHK",        1_150_000, 0.041),
        ("FLAT_3BHK",  "Jing'an Temple 3-BHK Suite",    1_600_000, 0.036),
        ("FLAT_3BHK",  "Hongqiao Hub 3-BHK Flat",         950_000, 0.044),
        ("PENTHOUSE",  "Tomson Riviera Penthouse",      6_500_000, 0.028),
        ("PENTHOUSE",  "Bund Waterfront Crown Suite",   9_000_000, 0.025),
    ],
    "Frankfurt": [
        ("COMMERCIAL", "Main Tower Financial Suite",    4_500_000, 0.058),
        ("COMMERCIAL", "Eschborn Tech Campus",          3_200_000, 0.062),
        ("COMMERCIAL", "Zeil High-Street Retail",       2_400_000, 0.052),
        ("COMMERCIAL", "CargoCity South Logistics Hub", 5_000_000, 0.065),
        ("FLAT_3BHK",  "Westend Park 3-BHK Residence",  1_400_000, 0.038),
        ("FLAT_3BHK",  "Sachsenhausen River 3-BHK",     1_150_000, 0.041),
        ("FLAT_3BHK",  "Europaviertel 3-BHK Suite",     1_600_000, 0.036),
        ("FLAT_3BHK",  "Nordend Metro 3-BHK Flat",        950_000, 0.044),
        ("PENTHOUSE",  "Grand Tower Sky Penthouse",     6_500_000, 0.028),
        ("PENTHOUSE",  "Main River Crown Penthouse",    9_000_000, 0.025),
    ],
    "Sydney": [
        ("COMMERCIAL", "Barangaroo Tower One",          4_500_000, 0.058),
        ("COMMERCIAL", "North Sydney Tech Centre",      3_200_000, 0.062),
        ("COMMERCIAL", "Pitt Street Mall Retail",       2_400_000, 0.052),
        ("COMMERCIAL", "Port Botany Logistics Park",    5_000_000, 0.065),
        ("FLAT_3BHK",  "Surry Hills 3-BHK Residence",   1_400_000, 0.038),
        ("FLAT_3BHK",  "Bondi Beachside 3-BHK",         1_150_000, 0.041),
        ("FLAT_3BHK",  "Circular Quay 3-BHK Suite",     1_600_000, 0.036),
        ("FLAT_3BHK",  "Parramatta River 3-BHK",          950_000, 0.044),
        ("PENTHOUSE",  "Opera Residences Penthouse",    6_500_000, 0.028),
        ("PENTHOUSE",  "Point Piper Harbour Penthouse", 9_000_000, 0.025),
    ],
    "Singapore": [
        ("COMMERCIAL", "Marina Bay Financial Tower 1",  4_500_000, 0.058),
        ("COMMERCIAL", "One-North Biopolis Hub",        3_200_000, 0.062),
        ("COMMERCIAL", "Orchard Road Flagship Retail",  2_400_000, 0.052),
        ("COMMERCIAL", "Tuas Mega-Port Logistics Hub",  5_000_000, 0.065),
        ("FLAT_3BHK",  "Tanjong Pagar 3-BHK Suite",     1_400_000, 0.038),
        ("FLAT_3BHK",  "East Coast Marine 3-BHK",       1_150_000, 0.041),
        ("FLAT_3BHK",  "River Valley 3-BHK Residence",  1_600_000, 0.036),
        ("FLAT_3BHK",  "Bishan Central 3-BHK Flat",       950_000, 0.044),
        ("PENTHOUSE",  "Nassim Road Luxury Penthouse",  6_500_000, 0.028),
        ("PENTHOUSE",  "Sentosa Cove Crown Penthouse",  9_000_000, 0.025),
    ],
}


def fetch_yahoo_weekly(ticker: str) -> dict[str, float]:
    """Fetch weekly close prices from Yahoo Finance chart API, keyed by YYYY-MM-DD."""
    encoded = urllib.parse.quote(ticker, safe="")
    url = f"https://query1.finance.yahoo.com/v8/finance/chart/{encoded}?period1={START_TS}&period2={END_TS}&interval=1wk"
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=15) as resp:
                data = json.loads(resp.read().decode("utf-8"))
            result = data["chart"]["result"][0]
            timestamps = result.get("timestamp", [])
            indicators = result["indicators"]
            adj = indicators.get("adjclose", [{}])[0].get("adjclose")
            closes = adj if adj else indicators["quote"][0]["close"]
            out = {}
            for ts, val in zip(timestamps, closes):
                if val is None:
                    continue
                dt = datetime.fromtimestamp(ts, tz=timezone.utc).strftime("%Y-%m-%d")
                out[dt] = float(val)
            return out
        except Exception as e:
            if attempt == 2:
                print(f"  FAILED {ticker}: {e}")
                return {}
            time.sleep(0.5 * (attempt + 1))
    return {}


def fetch_fred_series(series_id: str) -> dict[str, float]:
    """Fetch monthly CSV from FRED fredgraph.csv endpoint."""
    url = f"https://fred.stlouisfed.org/graph/fredgraph.csv?id={series_id}&cosd=2020-01-01"
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            lines = resp.read().decode("utf-8").splitlines()
        out = {}
        for row in csv.reader(lines[1:]):
            if len(row) >= 2 and row[1] not in ("", "."):
                out[row[0]] = float(row[1])
        return out
    except Exception as e:
        print(f"  FAILED FRED {series_id}: {e}")
        return {}


def interpolate_to_weeks(points: dict[str, float], canonical_weeks: list[str]) -> dict[str, float]:
    """Linearly interpolate monthly/anchor date->value points onto canonical weekly dates."""
    if not points:
        return {}
    sorted_pts = sorted((datetime.strptime(k, "%Y-%m-%d").timestamp(), v) for k, v in points.items())
    out = {}
    for wdate in canonical_weeks:
        ts = datetime.strptime(wdate, "%Y-%m-%d").timestamp()
        if ts <= sorted_pts[0][0]:
            out[wdate] = sorted_pts[0][1]
        elif ts >= sorted_pts[-1][0]:
            out[wdate] = sorted_pts[-1][1]
        else:
            for i in range(len(sorted_pts) - 1):
                t0, v0 = sorted_pts[i]
                t1, v1 = sorted_pts[i + 1]
                if t0 <= ts <= t1:
                    frac = (ts - t0) / (t1 - t0) if t1 > t0 else 0.0
                    out[wdate] = v0 + frac * (v1 - v0)
                    break
    return out


def align_series_to_weeks(raw: dict[str, float], canonical_weeks: list[str]) -> dict[str, float]:
    if not raw:
        return {}
    raw_items = sorted((datetime.strptime(k, "%Y-%m-%d"), v) for k, v in raw.items())
    aligned = {}
    idx = 0
    last_val = raw_items[0][1]
    for w_str in canonical_weeks:
        w_dt = datetime.strptime(w_str, "%Y-%m-%d")
        while idx < len(raw_items) and (raw_items[idx][0] - w_dt).days <= 3:
            last_val = raw_items[idx][1]
            idx += 1
        aligned[w_str] = last_val
    return aligned


def generate_properties(week_dates: list[str]):
    rng = random.Random(20200103)
    prop_meta = []
    prop_weekly = []

    for city, cfg in CITY_CONFIGS.items():
        for idx, (ptype, prop_name, base_price, base_yield) in enumerate(NAMED_PROPERTIES[city], start=1):
            pid = f"PROP_{cfg['country']}_{idx:02d}"
            price0 = round(base_price * cfg["price_mult"] * rng.uniform(0.92, 1.08), -3)
            annual_rent0 = round(price0 * base_yield, 2)

            if ptype == "COMMERCIAL":
                cagr = cfg["comm_cagr"] + rng.uniform(-0.01, 0.01)
                rent_g = cfg["comm_rent_g"] + rng.uniform(-0.005, 0.005)
                vol = 0.006
            elif ptype == "FLAT_3BHK":
                cagr = cfg["flat_cagr"] + rng.uniform(-0.01, 0.01)
                rent_g = cfg["flat_rent_g"] + rng.uniform(-0.005, 0.005)
                vol = 0.004
            else:
                cagr = cfg["pent_cagr"] + rng.uniform(-0.01, 0.01)
                rent_g = cfg["pent_rent_g"] + rng.uniform(-0.005, 0.005)
                vol = 0.005

            prop_meta.append({
                "property_id": pid,
                "city": city,
                "country": cfg["country"],
                "property_type": ptype,
                "name": prop_name,
                "base_price_usd": price0,
                "base_annual_rent_usd": annual_rent0,
                "annual_rent_growth_pct": round(rent_g * 100, 2),
                "exit_cost_pct": 4.0 if ptype != "PENTHOUSE" else 5.0,
                "exit_turns": 2,
            })

            price = price0
            weekly_drift = (1.0 + cagr) ** (1.0 / 52.0) - 1.0
            for w_idx, wdate in enumerate(week_dates):
                years = w_idx / 52.0
                cycle = 0.002 * math.sin(2 * math.pi * years / 3.5)
                shock = rng.gauss(0, vol)
                if w_idx > 0:
                    price = max(price * (1.0 + weekly_drift + cycle + shock), price0 * 0.45)
                weekly_rent = (annual_rent0 * ((1.0 + rent_g) ** int(years))) / 52.0
                prop_weekly.append((pid, wdate, round(price, 2), round(weekly_rent, 2)))

    return prop_meta, prop_weekly


def main():
    all_items = [(e[0], e[1]) for e in EQUITIES] + [(o[0], o[1]) for o in OTHER_TICKERS]
    print(f"Fetching {len(all_items)} Yahoo Finance tickers + {len(FRED_BONDS)} FRED bond series...")

    raw_data: dict[str, dict[str, float]] = {}
    with ThreadPoolExecutor(max_workers=10) as pool:
        futures = {pool.submit(fetch_yahoo_weekly, ticker): iid for iid, ticker in all_items}
        for bid, fred_id, *_ in FRED_BONDS:
            futures[pool.submit(fetch_fred_series, fred_id)] = bid
        for fut in as_completed(futures):
            iid = futures[fut]
            raw_data[iid] = fut.result()

    canonical_weeks = sorted(raw_data["US_IDX_SP500"].keys())
    print(f"Canonical weekly calendar: {len(canonical_weeks)} weeks ({canonical_weeks[0]} .. {canonical_weeks[-1]})")

    aligned_data = {}
    for iid, _ in all_items:
        aligned_data[iid] = align_series_to_weeks(raw_data.get(iid, {}), canonical_weeks)
    for bid, *_ in FRED_BONDS:
        aligned_data[bid] = interpolate_to_weeks(raw_data.get(bid, {}), canonical_weeks)
    for bid, _, _, _, _, _, _, _, anchors in ANCHORED_BONDS:
        aligned_data[bid] = interpolate_to_weeks(dict(anchors), canonical_weeks)

    fx_lookup = {
        "USD": {w: 1.0 for w in canonical_weeks},
        "GBP": aligned_data.get("FX_GBPUSD", {}),
        "EUR": aligned_data.get("FX_EURUSD", {}),
        "CNY": aligned_data.get("FX_CNYUSD", {}),
        "INR": aligned_data.get("FX_INRUSD", {}),
        "AUD": aligned_data.get("FX_AUDUSD", {}),
        "SGD": aligned_data.get("FX_SGDUSD", {}),
        "HKD": aligned_data.get("FX_HKDUSD", {}),
    }

    inst_path = os.path.join(OUT_DIR, "instruments.csv")
    with open(inst_path, "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["id", "ticker", "name", "asset_class", "sector", "country", "currency", "unit_type"])
        for eid, ticker, name, aclass, sector, country, curr in EQUITIES:
            w.writerow([eid, ticker, name, aclass, sector, country, curr, "PRICE_LOCAL"])
        for oid, ticker, name, aclass, sector, country, curr, utype in OTHER_TICKERS:
            w.writerow([oid, ticker, name, aclass, sector, country, curr, utype])
        for bid, fred_id, name, aclass, sector, country, curr, utype in FRED_BONDS:
            w.writerow([bid, fred_id, name, aclass, sector, country, curr, utype])
        for bid, code, name, aclass, sector, country, curr, utype, _ in ANCHORED_BONDS:
            w.writerow([bid, code, name, aclass, sector, country, curr, utype])

    mkt_path = os.path.join(OUT_DIR, "weekly_market_data.csv")
    missing = []
    rows_written = 0
    with open(mkt_path, "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["instrument_id", "week_date", "local_value", "usd_value"])

        for eid, ticker, name, aclass, sector, country, curr in EQUITIES:
            series = aligned_data.get(eid, {})
            if not series:
                missing.append(ticker)
                continue
            fx_series = fx_lookup[curr]
            for wdate in canonical_weeks:
                val = series[wdate]
                fx_val = fx_series.get(wdate, 1.0)
                w.writerow([eid, wdate, round(val, 4), round(val * fx_val, 4)])
                rows_written += 1

        all_other = (
            [(o[0], o[1]) for o in OTHER_TICKERS]
            + [(b[0], b[1]) for b in FRED_BONDS]
            + [(a[0], a[1]) for a in ANCHORED_BONDS]
        )
        for oid, code in all_other:
            series = aligned_data.get(oid, {})
            if not series:
                missing.append(code)
                continue
            for wdate in canonical_weeks:
                val = series[wdate]
                w.writerow([oid, wdate, round(val, 6), round(val, 6)])
                rows_written += 1

    prop_meta, prop_weekly = generate_properties(canonical_weeks)
    prop_meta_path = os.path.join(OUT_DIR, "properties.csv")
    with open(prop_meta_path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(prop_meta[0].keys()))
        w.writeheader()
        w.writerows(prop_meta)

    prop_weekly_path = os.path.join(OUT_DIR, "weekly_property_data.csv")
    with open(prop_weekly_path, "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["property_id", "week_date", "price_usd", "weekly_rent_usd"])
        w.writerows(prop_weekly)

    print(f"Wrote {rows_written} weekly market rows -> {mkt_path}")
    print(f"Wrote {len(prop_meta)} named properties & {len(prop_weekly)} weekly property rows -> {OUT_DIR}")
    if missing:
        print(f"WARNING - Missing series ({len(missing)}): {missing}")


if __name__ == "__main__":
    main()

package com.hos.games.fundmanager.ui.main

enum class RandomEventKind {
    FUNDING_CALL,
    REGULATOR_FINE,
    CYBER_ATTACK,
    GOOD_NEWS_CASH,
    TRADING_FREEZE,
    TECH_FAILURE,
    RESEARCH_RISK_OUTAGE,
    CONFIDENCE_EVENT,
    GOOD_NEWS_UPGRADE,
    WAIVE_RISK_LIMIT,
    WAIVE_BOARD_OBJECTIVES,
    KEY_PERSON_DEPARTURE,
    MACRO_SHOCK,
    DIFFICULTY_SURGE
}

data class RandomEventTemplate(
    val id: String,
    val kind: RandomEventKind,
    val categoryLabel: String,
    val title: String,
    val description: String,
    val durationWeeks: Int,
    val durationLabel: String,
    val cashDeltaUsd: Double = 0.0,
    val requiredCashUsd: Double = 0.0,
    val frozenAssetClass: AssetClassType? = null,
    val confidenceDelta: Int = 0,
    val upgradeTarget: String? = null,
    val macroClassMultipliers: Map<AssetClassType, Double> = emptyMap()
)

object RandomEventCatalog {
    val all: List<RandomEventTemplate> = listOf(
        // --- 1..10: Funding calls & Urgent cash draws ---
        RandomEventTemplate(
            id = "EVT_01",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Urgent funding need",
            description = "The family needs $10M from the fund within 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 10_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_02",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Family estate liquidity call",
            description = "Hold $6M in cash for an estate settlement due in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 6_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_03",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Philanthropy endowment draw",
            description = "Maintain $4M in cash for a foundation grant in 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            requiredCashUsd = 4_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_04",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Private jet hangar buyout",
            description = "Family aviation unit requires $3M cash within 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 3_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_05",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Trust tax bill due",
            description = "Keep $8M in cash to settle quarterly trust taxes in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 8_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_06",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Capital call: family venture",
            description = "Prepare $5M in cash for a co-investment draw in 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week",
            requiredCashUsd = 5_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_07",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Art collection acquisition",
            description = "Hold $2.5M in cash for an auction settlement in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 2_500_000.0
        ),
        RandomEventTemplate(
            id = "EVT_08",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Property renovation reserve",
            description = "Set aside $3.5M in cash for portfolio upgrades in 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            requiredCashUsd = 3_500_000.0
        ),
        RandomEventTemplate(
            id = "EVT_09",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Bridge loan repayment",
            description = "Maintain $7M in cash to retire a short-term facility in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 7_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_10",
            kind = RandomEventKind.FUNDING_CALL,
            categoryLabel = "Funding call",
            title = "Family dividend payout",
            description = "Hold $4.5M in cash for annual beneficiary payouts in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 4_500_000.0
        ),

        // --- 11..18: Regulator fines & Cyber attacks ---
        RandomEventTemplate(
            id = "EVT_11",
            kind = RandomEventKind.REGULATOR_FINE,
            categoryLabel = "Regulator",
            title = "Regulatory compliance fine",
            description = "Hold $5M in cash to pay the fine in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 5_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_12",
            kind = RandomEventKind.CYBER_ATTACK,
            categoryLabel = "Cyber attack",
            title = "Systems hacked",
            description = "The attackers demand $10M in cash within 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week",
            requiredCashUsd = 10_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_13",
            kind = RandomEventKind.REGULATOR_FINE,
            categoryLabel = "Regulator",
            title = "Cross-border disclosure fine",
            description = "Hold $3M in cash to settle reporting penalties in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 3_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_14",
            kind = RandomEventKind.REGULATOR_FINE,
            categoryLabel = "Regulator",
            title = "Compliance audit escrow",
            description = "Keep $4M in cash for regulatory escrow within 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 4_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_15",
            kind = RandomEventKind.CYBER_ATTACK,
            categoryLabel = "Cyber attack",
            title = "Custody key ransom",
            description = "Hackers demand $6M in cash within 1 week to restore keys.",
            durationWeeks = 1,
            durationLabel = "1 week",
            requiredCashUsd = 6_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_16",
            kind = RandomEventKind.REGULATOR_FINE,
            categoryLabel = "Regulator",
            title = "Stamp duty back-assessment",
            description = "Hold $2M in cash to clear back-assessed duties in 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 2_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_17",
            kind = RandomEventKind.CYBER_ATTACK,
            categoryLabel = "Cyber attack",
            title = "Data breach extortion",
            description = "Attackers demand $5M in cash within 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            requiredCashUsd = 5_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_18",
            kind = RandomEventKind.REGULATOR_FINE,
            categoryLabel = "Regulator",
            title = "Derivative margin surcharge",
            description = "Maintain $6M in cash for clearinghouse margin in 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week",
            requiredCashUsd = 6_000_000.0
        ),

        // --- 19..26: Good news (cash additions) ---
        RandomEventTemplate(
            id = "EVT_19",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "New money added",
            description = "The family has added $5M to your cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 5_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_20",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Business sale windfall",
            description = "Proceeds from a family exit added $8M to cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 8_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_21",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Trust distribution inflow",
            description = "An offshore trust wired $3M to your cash balance.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 3_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_22",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Tax rebate credited",
            description = "A prior-year tax refund added $2M to your cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 2_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_23",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Major family injection",
            description = "The family committed $10M of fresh capital to cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 10_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_24",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Royalty payout received",
            description = "Licensing royalties added $2.5M to your cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 2_500_000.0
        ),
        RandomEventTemplate(
            id = "EVT_25",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Insurance claim settled",
            description = "A commercial claim payout added $4M to your cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 4_000_000.0
        ),
        RandomEventTemplate(
            id = "EVT_26",
            kind = RandomEventKind.GOOD_NEWS_CASH,
            categoryLabel = "Good news",
            title = "Inheritance tranche arrived",
            description = "A scheduled estate tranche added $6M to your cash.",
            durationWeeks = 1,
            durationLabel = "Immediate",
            cashDeltaUsd = 6_000_000.0
        ),

        // --- 27..35: Asset-class trading freezes ---
        RandomEventTemplate(
            id = "EVT_27",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Bond trading frozen",
            description = "All bond trading is stopped for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            frozenAssetClass = AssetClassType.BONDS
        ),
        RandomEventTemplate(
            id = "EVT_28",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Crypto frozen",
            description = "All crypto trading is stopped for 3 months.",
            durationWeeks = 12,
            durationLabel = "3 months",
            frozenAssetClass = AssetClassType.CRYPTO
        ),
        RandomEventTemplate(
            id = "EVT_29",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Property entry freeze",
            description = "All property trading is stopped for 3 months.",
            durationWeeks = 12,
            durationLabel = "3 months",
            frozenAssetClass = AssetClassType.PROPERTY
        ),
        RandomEventTemplate(
            id = "EVT_30",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Equities circuit breaker",
            description = "All share trading is halted for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            frozenAssetClass = AssetClassType.SHARES
        ),
        RandomEventTemplate(
            id = "EVT_31",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "FX desk suspended",
            description = "All currency trading is stopped for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks",
            frozenAssetClass = AssetClassType.FX
        ),
        RandomEventTemplate(
            id = "EVT_32",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Commodities exchange halt",
            description = "All commodity trading is stopped for 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            frozenAssetClass = AssetClassType.COMMODITIES
        ),
        RandomEventTemplate(
            id = "EVT_33",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Private business moratorium",
            description = "All business deals are frozen for 2 months.",
            durationWeeks = 8,
            durationLabel = "2 months",
            frozenAssetClass = AssetClassType.BUSINESS
        ),
        RandomEventTemplate(
            id = "EVT_34",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Startup deal freeze",
            description = "All startup investments are frozen for 2 months.",
            durationWeeks = 8,
            durationLabel = "2 months",
            frozenAssetClass = AssetClassType.STARTUPS
        ),
        RandomEventTemplate(
            id = "EVT_35",
            kind = RandomEventKind.TRADING_FREEZE,
            categoryLabel = "Trading freeze",
            title = "Sovereign bond settlement halt",
            description = "All bond trading is stopped for 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            frozenAssetClass = AssetClassType.BONDS
        ),

        // --- 36..37: Tech failures (reduced to 2; IT team handles system outages) ---
        RandomEventTemplate(
            id = "EVT_36",
            kind = RandomEventKind.TECH_FAILURE,
            categoryLabel = "Tech failure",
            title = "Trading systems down",
            description = "No orders can run on any asset for 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week"
        ),
        RandomEventTemplate(
            id = "EVT_37",
            kind = RandomEventKind.TECH_FAILURE,
            categoryLabel = "Tech failure",
            title = "Brokerage API outage",
            description = "No orders can run on any asset for 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week"
        ),

        // --- 41: Risk & Research outage (reduced to 1; tabs locked for 2 weeks) ---
        RandomEventTemplate(
            id = "EVT_41",
            kind = RandomEventKind.RESEARCH_RISK_OUTAGE,
            categoryLabel = "System outage",
            title = "Research & Risk outage",
            description = "Analytics and risk servers are down. Risk and Research tabs are unavailable for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks"
        ),

        // --- 43..45: Board confidence reputation / investigation / award events ---
        RandomEventTemplate(
            id = "EVT_43",
            kind = RandomEventKind.CONFIDENCE_EVENT,
            categoryLabel = "Scandal",
            title = "Scam accusation",
            description = "Whistleblower allegations spark media scrutiny. Board confidence is docked by 5 points.",
            durationWeeks = 0,
            durationLabel = "Immediate",
            confidenceDelta = -5
        ),
        RandomEventTemplate(
            id = "EVT_44",
            kind = RandomEventKind.CONFIDENCE_EVENT,
            categoryLabel = "Compliance",
            title = "Money laundering investigation",
            description = "Regulators open an AML inquiry into fund transactions. Board confidence is docked by 5 points.",
            durationWeeks = 0,
            durationLabel = "Immediate",
            confidenceDelta = -5
        ),
        RandomEventTemplate(
            id = "EVT_45",
            kind = RandomEventKind.CONFIDENCE_EVENT,
            categoryLabel = "Award",
            title = "Best performing fund award",
            description = "Industry peers name your office Best Performing Fund. Board confidence rises by 5 points.",
            durationWeeks = 0,
            durationLabel = "Immediate",
            confidenceDelta = 5
        ),

        // --- 46..49: Good news upgrades & temporary waivers ---
        RandomEventTemplate(
            id = "EVT_46",
            kind = RandomEventKind.GOOD_NEWS_UPGRADE,
            categoryLabel = "Good news",
            title = "Research team upgraded",
            description = "A star quant analyst joins your desk at no cost. Your Research Team advances +1 level!",
            durationWeeks = 0,
            durationLabel = "Immediate",
            upgradeTarget = "RESEARCH"
        ),
        RandomEventTemplate(
            id = "EVT_47",
            kind = RandomEventKind.GOOD_NEWS_UPGRADE,
            categoryLabel = "Good news",
            title = "Risk team upgraded",
            description = "A veteran risk officer joins your office for free. Your Risk Team advances +1 level!",
            durationWeeks = 0,
            durationLabel = "Immediate",
            upgradeTarget = "RISK"
        ),
        RandomEventTemplate(
            id = "EVT_48",
            kind = RandomEventKind.WAIVE_RISK_LIMIT,
            categoryLabel = "Good news",
            title = "Risk limit waiver (4 weeks)",
            description = "The board waives 1 breached risk objective per week for the next 4 weeks.",
            durationWeeks = 4,
            durationLabel = "4 weeks"
        ),
        RandomEventTemplate(
            id = "EVT_49",
            kind = RandomEventKind.WAIVE_BOARD_OBJECTIVES,
            categoryLabel = "Good news",
            title = "Board objective holiday (4 weeks)",
            description = "The board waives 2 missed board objectives for the next 4 weeks.",
            durationWeeks = 4,
            durationLabel = "4 weeks"
        ),

        // --- 50..51: Key person departure (downgrades team level & blocks upgrades for 3 weeks) ---
        RandomEventTemplate(
            id = "EVT_50",
            kind = RandomEventKind.KEY_PERSON_DEPARTURE,
            categoryLabel = "Staffing",
            title = "Key Research lead departed",
            description = "Your lead Research analyst resigned. Research level drops to Level 2–3 and hiring is frozen for 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            upgradeTarget = "RESEARCH"
        ),
        RandomEventTemplate(
            id = "EVT_51",
            kind = RandomEventKind.KEY_PERSON_DEPARTURE,
            categoryLabel = "Staffing",
            title = "Key Risk officer departed",
            description = "Your Chief Risk Officer resigned. Risk level drops to Level 2–3 and hiring is frozen for 3 weeks.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            upgradeTarget = "RISK"
        ),

        // --- 52..59: Macro Regime Shocks (Medium & Hard) ---
        RandomEventTemplate(
            id = "EVT_52",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Rate Hike Cycle",
            description = "Central banks tighten aggressively for 4 weeks. Shares & Crypto face pressure while Bonds steady.",
            durationWeeks = 4,
            durationLabel = "4 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.SHARES to -0.025,
                AssetClassType.CRYPTO to -0.035,
                AssetClassType.BONDS to 0.005
            )
        ),
        RandomEventTemplate(
            id = "EVT_53",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Liquidity Crunch",
            description = "Global dollar liquidity dries up for 3 weeks, triggering broad selling across risk assets.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.SHARES to -0.030,
                AssetClassType.CRYPTO to -0.040,
                AssetClassType.STARTUPS to -0.025
            )
        ),
        RandomEventTemplate(
            id = "EVT_54",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Commodity Supply Shock",
            description = "Supply bottlenecks spike Commodities higher for 4 weeks while weighing on industrial Shares.",
            durationWeeks = 4,
            durationLabel = "4 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.COMMODITIES to 0.035,
                AssetClassType.SHARES to -0.020
            )
        ),
        RandomEventTemplate(
            id = "EVT_55",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Tech Valuation Reset",
            description = "Multiple compression hits growth Shares, Startups, and Crypto over the next 4 weeks.",
            durationWeeks = 4,
            durationLabel = "4 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.SHARES to -0.025,
                AssetClassType.STARTUPS to -0.035,
                AssetClassType.CRYPTO to -0.020
            )
        ),
        RandomEventTemplate(
            id = "EVT_56",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Sovereign Debt Scare",
            description = "Fiscal jitters pressure Bonds and FX for 3 weeks while safe-haven Commodities catch a bid.",
            durationWeeks = 3,
            durationLabel = "3 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.BONDS to -0.020,
                AssetClassType.FX to -0.015,
                AssetClassType.COMMODITIES to 0.020
            )
        ),
        RandomEventTemplate(
            id = "EVT_57",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "FX Currency Crisis",
            description = "Emerging and G10 currency swings rattle FX and global Shares for 4 weeks.",
            durationWeeks = 4,
            durationLabel = "4 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.FX to -0.025,
                AssetClassType.SHARES to -0.020
            )
        ),
        RandomEventTemplate(
            id = "EVT_58",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Credit Spread Widening",
            description = "Tighter lending standards soften Bonds, private Business, and Startups for 4 weeks.",
            durationWeeks = 4,
            durationLabel = "4 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.BONDS to -0.015,
                AssetClassType.BUSINESS to -0.020,
                AssetClassType.STARTUPS to -0.025
            )
        ),
        RandomEventTemplate(
            id = "EVT_59",
            kind = RandomEventKind.MACRO_SHOCK,
            categoryLabel = "Macro shock",
            title = "Stagflation Wave",
            description = "Sticky inflation and slowing growth weigh on Shares and Bonds for 5 weeks while Commodities hold firm.",
            durationWeeks = 5,
            durationLabel = "5 weeks",
            macroClassMultipliers = mapOf(
                AssetClassType.SHARES to -0.020,
                AssetClassType.BONDS to -0.015,
                AssetClassType.COMMODITIES to 0.020
            )
        ),

        // --- 60: 5-Turn Difficulty Surge ---
        RandomEventTemplate(
            id = "EVT_60",
            kind = RandomEventKind.DIFFICULTY_SURGE,
            categoryLabel = "Market regime",
            title = "Market Volatility Regime",
            description = "Cross-market volatility surges. Market condition steps up one difficulty tier for the next 5 weeks.",
            durationWeeks = 5,
            durationLabel = "5 weeks"
        )
    )
}

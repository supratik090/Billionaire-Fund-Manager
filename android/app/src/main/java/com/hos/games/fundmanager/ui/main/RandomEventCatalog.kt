package com.hos.games.fundmanager.ui.main

enum class RandomEventKind {
    FUNDING_CALL,
    REGULATOR_FINE,
    CYBER_ATTACK,
    GOOD_NEWS_CASH,
    TRADING_FREEZE,
    TECH_FAILURE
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
    val frozenAssetClass: AssetClassType? = null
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
            title = "$5M regulatory fine",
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

        // --- 36..40: Tech failures (all trading systems down) ---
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
        RandomEventTemplate(
            id = "EVT_38",
            kind = RandomEventKind.TECH_FAILURE,
            categoryLabel = "Tech failure",
            title = "Clearinghouse network failure",
            description = "No orders can run on any asset for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks"
        ),
        RandomEventTemplate(
            id = "EVT_39",
            kind = RandomEventKind.TECH_FAILURE,
            categoryLabel = "Tech failure",
            title = "Custodian server maintenance",
            description = "No orders can run on any asset for 1 week.",
            durationWeeks = 1,
            durationLabel = "1 week"
        ),
        RandomEventTemplate(
            id = "EVT_40",
            kind = RandomEventKind.TECH_FAILURE,
            categoryLabel = "Tech failure",
            title = "Order routing outage",
            description = "No orders can run on any asset for 2 weeks.",
            durationWeeks = 2,
            durationLabel = "2 weeks"
        )
    )
}

package com.example.engine

import com.example.i18n.AppLanguage
import com.example.model.*
import java.math.BigInteger
import kotlin.math.abs

/**
 * Pure-integer dual-currency economy engine (TRY kuruş + USD cents + Basis Points where 10_000 = 100%).
 * Strictly avoids Float/Double in all monetary, FX, tax, royalty, and regional pricing calculations.
 */
object IntegerEconomyEngine {

    const val SAVE_VERSION_CURRENT: Int = 2
    const val BPS_100_PCT: Int = 10_000
    const val KURUS_PER_TRY: Long = 100L
    const val CENTS_PER_USD: Long = 100L

    const val DEFAULT_FX_RATE_KURUS_PER_USD: Long = 3_250L // 32,50 ₺ / $
    const val MIN_FX_RATE_KURUS_PER_USD: Long = 1_800L     // 18,00 ₺ / $
    const val MAX_FX_RATE_KURUS_PER_USD: Long = 6_500L     // 65,00 ₺ / $

    const val STARTER_TRY_KURUS: Long = 250_000L * KURUS_PER_TRY // 250.000 ₺

    data class WeeklyDualRevenueResult(
        val domesticTryKurus: Long,
        val exportUsdCents: Long,
        val serverCostUsdCents: Long,
        val domesticUnits: Long,
        val exportUnits: Long,
        val localReputationDelta: Int
    )

    /**
     * Exact integer basis-point multiplication: (amount * bps) / 10_000.
     * Falls back to BigInteger only for extreme values to guarantee zero Long overflow.
     */
    fun applyBps(amount: Long, bps: Int): Long {
        if (amount == 0L || bps == 0) return 0L
        if (abs(amount) <= 90_000_000_000_000L && abs(bps) <= 100_000) {
            return (amount * bps.toLong()) / BPS_100_PCT.toLong()
        }
        return BigInteger.valueOf(amount)
            .multiply(BigInteger.valueOf(bps.toLong()))
            .divide(BigInteger.valueOf(BPS_100_PCT.toLong()))
            .toLong()
    }

    /** Converts USD cents into TRY kuruş using integer FX rate (kuruş per 1 USD). */
    fun usdCentsToTryKurus(usdCents: Long, fxRateKurusPerUsd: Long): Long {
        val safeRate = fxRateKurusPerUsd.coerceIn(MIN_FX_RATE_KURUS_PER_USD, MAX_FX_RATE_KURUS_PER_USD)
        if (abs(usdCents) <= 90_000_000_000_000L) {
            return (usdCents * safeRate) / CENTS_PER_USD
        }
        return BigInteger.valueOf(usdCents)
            .multiply(BigInteger.valueOf(safeRate))
            .divide(BigInteger.valueOf(CENTS_PER_USD))
            .toLong()
    }

    /** Converts TRY kuruş into USD cents using integer FX rate (kuruş per 1 USD). */
    fun tryKurusToUsdCents(tryKurus: Long, fxRateKurusPerUsd: Long): Long {
        val safeRate = fxRateKurusPerUsd.coerceIn(MIN_FX_RATE_KURUS_PER_USD, MAX_FX_RATE_KURUS_PER_USD)
        if (abs(tryKurus) <= 90_000_000_000_000L) {
            return (tryKurus * CENTS_PER_USD) / safeRate
        }
        return BigInteger.valueOf(tryKurus)
            .multiply(BigInteger.valueOf(CENTS_PER_USD))
            .divide(BigInteger.valueOf(safeRate))
            .toLong()
    }

    /**
     * Computes deterministic, bounded weekly exchange rate oscillation in integer kuruş/USD.
     * Returns Pair(newFxRateKurusPerUsd, deltaBps).
     */
    fun tickExchangeRate(
        currentRateKurusPerUsd: Long,
        year: Int,
        month: Int,
        week: Int,
        fxShockActive: Boolean = false
    ): Pair<Long, Int> {
        val current = currentRateKurusPerUsd.coerceIn(MIN_FX_RATE_KURUS_PER_USD, MAX_FX_RATE_KURUS_PER_USD)
        // Gradual long-term macro anchor across eras (1984..2035)
        val yearsElapsed = (year - 1984).coerceIn(0, 50)
        val macroAnchor = (3_000L + (yearsElapsed.toLong() * 45L))
            .coerceIn(MIN_FX_RATE_KURUS_PER_USD, 5_600L)

        // Pure integer pseudo-cycle wave (-220 bps .. +240 bps)
        val hash = ((year * 31 + month * 17 + week * 13) * 1103515245 + 12345) ushr 16
        val waveBps = (hash % 461) - 220

        // Soft mean reversion toward macro anchor so rate never explodes or stalls
        val reversionBps = when {
            current > macroAnchor + 500L -> -180
            current < macroAnchor - 500L -> 160
            else -> 0
        }

        val shockBps = if (fxShockActive) 550 else 0
        val totalShiftBps = (waveBps + reversionBps + shockBps).coerceIn(-600, 950)
        val rawNext = current + applyBps(current, totalShiftBps)
        val boundedNext = rawNext.coerceIn(MIN_FX_RATE_KURUS_PER_USD, MAX_FX_RATE_KURUS_PER_USD)
        val actualDeltaBps = if (current > 0L) {
            (((boundedNext - current) * BPS_100_PCT.toLong()) / current).toInt()
        } else 0
        return boundedNext to actualDeltaBps
    }

    /**
     * Splits weekly game sales/monetization into domestic TRY (kuruş) and global export USD (cents),
     * applying regional pricing, platform share, publisher royalty, and Teknokent/export incentives
     * strictly in integer arithmetic.
     */
    fun settleWeeklyDualSales(
        unitsSold: Long,
        baseUnitPriceUsdCents: Long,
        monetizationModel: MonetizationModel,
        regionalPricingMode: RegionalPricingMode,
        officeStage: OfficeStage,
        fxRateKurusPerUsd: Long,
        publisherRoyaltyPct: Int,
        p2wIntensityBps: Int,
        isOnlineGenre: Boolean
    ): WeeklyDualRevenueResult {
        if (unitsSold <= 0L) {
            return WeeklyDualRevenueResult(0L, 0L, 0L, 0L, 0L, 0)
        }

        // Domestic vs export share in BPS (local-friendly pricing grows domestic volume share)
        val baseDomesticShareBps = if (isOnlineGenre) 4_800 else 3_800
        val domesticShareBps = (baseDomesticShareBps + regionalPricingMode.domesticShareBonusBps)
            .coerceIn(1_500, 7_500)
        val exportShareBps = BPS_100_PCT - domesticShareBps

        val domesticUnits = applyBps(unitsSold, domesticShareBps)
        val exportUnits = (unitsSold - domesticUnits).coerceAtLeast(0L)

        // Effective revenue per unit by monetization model (pure integer BPS multiplier)
        val monetizationUnitBps = when (monetizationModel) {
            MonetizationModel.PREMIUM -> 10_000
            MonetizationModel.F2P_IAP -> {
                // Balanced IAP thrives; extreme P2W (>6500 bps) triggers player churn
                if (p2wIntensityBps > 6_500) 6_200 else 8_600
            }
            MonetizationModel.AD_SUPPORTED -> 4_400
            MonetizationModel.SEASON_PASS_LIVEOPS -> 9_400
        }

        // Export USD gross & net (30% platform cut -> 7000 bps net, minus publisher royalty)
        val effectiveExportUnitUsdCents = applyBps(
            applyBps(baseUnitPriceUsdCents.coerceAtLeast(100L), monetizationUnitBps),
            regionalPricingMode.exportPriceMultBps
        ).coerceAtLeast(50L)
        val exportGrossUsdCents = exportUnits * effectiveExportUnitUsdCents
        val platformKeepBps = 7_000
        val royaltyBps = (publisherRoyaltyPct.coerceIn(0, 60) * 100)
        val netAfterCutsBps = (platformKeepBps - applyBps(platformKeepBps.toLong(), royaltyBps).toInt())
            .coerceAtLeast(2_000)

        val baseExportNetUsdCents = applyBps(exportGrossUsdCents, netAfterCutsBps)
        val exportGrantBonusUsdCents = applyBps(baseExportNetUsdCents, officeStage.exportGrantBps)
        val finalExportUsdCents = baseExportNetUsdCents + exportGrantBonusUsdCents

        // Domestic TRY gross & net (regional pricing applies local TRY discount for goodwill/volume)
        val domesticUnitUsdEquivCents = applyBps(
            applyBps(baseUnitPriceUsdCents.coerceAtLeast(100L), monetizationUnitBps),
            regionalPricingMode.localPriceMultBps
        ).coerceAtLeast(40L)
        val domesticUnitTryKurus = usdCentsToTryKurus(domesticUnitUsdEquivCents, fxRateKurusPerUsd)
        val domesticGrossTryKurus = domesticUnits * domesticUnitTryKurus
        val domesticNetBeforeTax = applyBps(domesticGrossTryKurus, netAfterCutsBps)

        // Domestic tax: standard 20% (2000 bps), reduced by Teknokent/Ar-Ge taxDiscountBps
        val effectiveTaxBps = (2_000 - officeStage.taxDiscountBps).coerceAtLeast(0)
        val domesticTaxKurus = applyBps(domesticNetBeforeTax, effectiveTaxBps)
        val finalDomesticTryKurus = (domesticNetBeforeTax - domesticTaxKurus).coerceAtLeast(0L)

        // USD server cost for online / Live-Ops / F2P titles (discounted by Teknokent infrastructure subsidy)
        val rawServerCostUsdCents = when {
            isOnlineGenre || monetizationModel == MonetizationModel.F2P_IAP || monetizationModel == MonetizationModel.SEASON_PASS_LIVEOPS -> {
                val baseHost = 12_000L // $120/wk baseline cloud cluster
                val perThousandUnits = (unitsSold / 1_000L) * 450L // $4.50 per 1k active buyers/players
                baseHost + perThousandUnits
            }
            else -> 0L
        }
        val serverCostUsdCents = (rawServerCostUsdCents - applyBps(rawServerCostUsdCents, officeStage.serverSubsidyBps))
            .coerceAtLeast(0L)

        val repDelta = when (regionalPricingMode) {
            RegionalPricingMode.LOCAL_FRIENDLY -> 1
            RegionalPricingMode.BALANCED -> 0
            RegionalPricingMode.EXPORT_USD -> -1
        }

        return WeeklyDualRevenueResult(
            domesticTryKurus = finalDomesticTryKurus,
            exportUsdCents = finalExportUsdCents,
            serverCostUsdCents = serverCostUsdCents,
            domesticUnits = domesticUnits,
            exportUnits = exportUnits,
            localReputationDelta = repDelta
        )
    }

    /**
     * Converts TRY kuruş into USD cents or vice versa at the live studio exchange rate
     * with a tiny 1.5% (150 bps) bank spread.
     */
    fun exchangeTryToUsd(
        tryKurusToConvert: Long,
        fxRateKurusPerUsd: Long
    ): Long {
        if (tryKurusToConvert <= 0L) return 0L
        val afterSpread = tryKurusToConvert - applyBps(tryKurusToConvert, 150)
        return tryKurusToUsdCents(afterSpread, fxRateKurusPerUsd)
    }

    fun exchangeUsdToTry(
        usdCentsToConvert: Long,
        fxRateKurusPerUsd: Long
    ): Long {
        if (usdCentsToConvert <= 0L) return 0L
        val afterSpread = usdCentsToConvert - applyBps(usdCentsToConvert, 150)
        return usdCentsToTryKurus(afterSpread, fxRateKurusPerUsd)
    }

    /**
     * Automatic backwards-compatible migration for legacy pre-v2 saves.
     * Preserves existing USD balance in `usdCents` and adds starter TRY treasury + FX rate.
     */
    fun migrateCareerIfNeeded(state: StudioCareerState): StudioCareerState {
        if (state.saveVersion >= SAVE_VERSION_CURRENT && state.fxRateKurusPerUsd >= MIN_FX_RATE_KURUS_PER_USD) {
            return state
        }
        val migratedUsdCents = if (state.usdCents != 0L) state.usdCents else state.cash * CENTS_PER_USD
        val migratedTryKurus = if (state.tryKurus != 0L) state.tryKurus else STARTER_TRY_KURUS
        val migratedFx = if (state.fxRateKurusPerUsd in MIN_FX_RATE_KURUS_PER_USD..MAX_FX_RATE_KURUS_PER_USD) {
            state.fxRateKurusPerUsd
        } else {
            DEFAULT_FX_RATE_KURUS_PER_USD
        }
        val migratedOffice = OfficeStage.fromStudioTier(state.studioTier)
        return state.copy(
            saveVersion = SAVE_VERSION_CURRENT,
            tryKurus = migratedTryKurus,
            usdCents = migratedUsdCents,
            fxRateKurusPerUsd = migratedFx,
            officeStage = migratedOffice
        )
    }

    /**
     * Soft-lock detector: returns true when both domestic TRY and foreign USD treasuries are critically low.
     * Guarantees zero-upfront emergency freelance work stays available.
     */
    fun isTreasuryNearSoftLock(state: StudioCareerState): Boolean {
        val lowTry = state.tryKurus < 25_000L * KURUS_PER_TRY
        val lowUsd = state.usdCents < 2_500L * CENTS_PER_USD
        return lowTry && lowUsd && state.activeProject == null
    }

    /**
     * Formats TRY kuruş using pure integer quotient/remainder formatting for 360dp narrow screens.
     * Example (TR): 1.250.000.000 ₺ -> "1,25 Mr ₺", 420.500 ₺ -> "420,5 B ₺", 9.500 ₺ -> "9,5 B ₺".
     */
    fun formatTryKurus(kurus: Long, lang: AppLanguage = AppLanguage.TR): String {
        val neg = kurus < 0L
        val absTl = abs(kurus) / KURUS_PER_TRY
        val prefix = if (neg) "-" else ""
        val sep = if (lang == AppLanguage.TR) ',' else '.'
        val formatted = when {
            absTl >= 1_000_000_000L -> {
                val whole = absTl / 1_000_000_000L
                val frac = (absTl % 1_000_000_000L) / 10_000_000L // 2 decimal digits
                val suffix = if (lang == AppLanguage.TR) "Mr" else "B"
                "$whole$sep${frac.toString().padStart(2, '0')} $suffix"
            }
            absTl >= 1_000_000L -> {
                val whole = absTl / 1_000_000L
                val frac = (absTl % 1_000_000L) / 100_000L // 1 decimal digit
                val suffix = if (lang == AppLanguage.TR) "Mn" else "M"
                "$whole$sep$frac $suffix"
            }
            absTl >= 1_000L -> {
                val whole = absTl / 1_000L
                val frac = (absTl % 1_000L) / 100L // 1 decimal digit
                val suffix = if (lang == AppLanguage.TR) "B" else "K"
                if (frac == 0L) "$whole $suffix" else "$whole$sep$frac $suffix"
            }
            else -> "$absTl"
        }
        return "$prefix$formatted ₺"
    }

    /**
     * Formats USD cents using pure integer quotient/remainder formatting for 360dp narrow screens.
     * Example: 12_540_000 cents ($125,400) -> "$125,4K" (TR) / "$125.4K" (EN).
     */
    fun formatUsdCents(cents: Long, lang: AppLanguage = AppLanguage.TR): String {
        val neg = cents < 0L
        val absUsd = abs(cents) / CENTS_PER_USD
        val prefix = if (neg) "-$" else "$"
        val sep = if (lang == AppLanguage.TR) ',' else '.'
        val formatted = when {
            absUsd >= 1_000_000_000L -> {
                val whole = absUsd / 1_000_000_000L
                val frac = (absUsd % 1_000_000_000L) / 10_000_000L
                val suffix = if (lang == AppLanguage.TR) "Mr" else "B"
                "$whole$sep${frac.toString().padStart(2, '0')}$suffix"
            }
            absUsd >= 1_000_000L -> {
                val whole = absUsd / 1_000_000L
                val frac = (absUsd % 1_000_000L) / 100_000L
                "${whole}${sep}${frac}M"
            }
            absUsd >= 1_000L -> {
                val whole = absUsd / 1_000L
                val frac = (absUsd % 1_000L) / 100L
                if (frac == 0L) "${whole}K" else "${whole}${sep}${frac}K"
            }
            else -> "$absUsd"
        }
        return "$prefix$formatted"
    }

    /** Formats FX rate kuruş/USD cleanly without floating point (e.g. 3250L -> "32,50 ₺/$"). */
    fun formatFxRate(fxRateKurusPerUsd: Long, lang: AppLanguage = AppLanguage.TR): String {
        val safe = fxRateKurusPerUsd.coerceAtLeast(100L)
        val whole = safe / KURUS_PER_TRY
        val frac = safe % KURUS_PER_TRY
        val sep = if (lang == AppLanguage.TR) ',' else '.'
        return "$whole$sep${frac.toString().padStart(2, '0')} ₺/$"
    }

    /** Converts whole USD dollars into TRY kuruş using integer FX rate (kuruş per 1 USD). */
    fun usdDollarsToTryKurus(usdDollars: Long, fxRateKurusPerUsd: Long): Long =
        usdCentsToTryKurus(usdDollars * CENTS_PER_USD, fxRateKurusPerUsd)

    /** Formats a local studio expense (payroll, rent, hiring, local campaign) in TRY using live FX. */
    fun formatLocalTryFromUsd(
        usdDollars: Long,
        fxRateKurusPerUsd: Long,
        lang: AppLanguage = AppLanguage.TR
    ): String = formatTryKurus(usdDollarsToTryKurus(usdDollars, fxRateKurusPerUsd), lang)

    /** Formats global/export USD revenue or contract payouts with a compact live TRY FX hint. */
    fun formatExportUsdWithTryHint(
        usdDollars: Long,
        fxRateKurusPerUsd: Long,
        lang: AppLanguage = AppLanguage.TR
    ): String {
        val usdLabel = formatUsdCents(usdDollars * CENTS_PER_USD, lang)
        val tryLabel = formatTryKurus(usdDollarsToTryKurus(usdDollars, fxRateKurusPerUsd), lang)
        return "$usdLabel (≈ $tryLabel)"
    }
}

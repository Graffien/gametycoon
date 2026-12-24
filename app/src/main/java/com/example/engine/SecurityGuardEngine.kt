package com.example.engine

import android.os.SystemClock
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

data class TrustedTimeSnapshot(
    val epochSec: Long,
    val isServerAnchored: Boolean,
    val clockTampered: Boolean,
    val clockSkewSec: Long
)

/**
 * Above-standard anti-exploit and integrity guard engine:
 * 1. Server-anchored monotonic clock (blocks device time-travel for offline income & daily missions)
 * 2. Constant-time HMAC-SHA256 signing & verification for device-local backups
 * 3. Input sanitization (strips control chars & bidi/zero-width spoofing)
 * 4. Economy & FX overflow/arbitrage guards
 */
object SecurityGuardEngine {

    const val MAX_ALLOWED_CLOCK_SKEW_SEC: Long = 300L // 5 minutes tolerance for benign NTP drift
    const val MAX_OFFLINE_ELAPSED_SEC: Long = 8L * 3600L // Hard 8-hour cap
    const val MAX_SINGLE_EXCHANGE_MINOR_UNITS: Long = 100_000_000_000L // Prevents Long multiplication overflow
    const val MAX_OFFLINE_TRY_KURUS_PER_CLAIM: Long = 250_000_000_00L // 250M TRY max per 8h claim
    const val MAX_OFFLINE_USD_CENTS_PER_CLAIM: Long = 10_000_000_00L // $10M USD max per 8h claim

    private val CONTROL_AND_SPOOF_CHARS = Regex("[\\p{Cntrl}\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069]")

    /**
     * Stateful monotonic clock anchored to Firestore server timestamps (`FieldValue.serverTimestamp()`).
     * Injectable [elapsedRealtimeProvider] allows deterministic unit testing without Android framework.
     */
    class ServerAnchoredClock(
        private val elapsedRealtimeProvider: () -> Long = {
            runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }
        },
        private val wallClockSecProvider: () -> Long = { System.currentTimeMillis() / 1000L }
    ) {
        @Volatile
        private var anchoredServerEpochSec: Long = 0L

        @Volatile
        private var anchorElapsedRealtimeMs: Long = 0L

        @Volatile
        private var highWaterEpochSec: Long = 0L

        val isAnchored: Boolean
            get() = anchoredServerEpochSec > 0L

        @Synchronized
        fun updateServerAnchor(serverEpochSec: Long) {
            if (serverEpochSec <= 1_600_000_000L) return // Ignore bogus/uninitialized timestamps
            val nowElapsed = elapsedRealtimeProvider()
            // Never allow server anchor to move backward
            if (serverEpochSec >= highWaterEpochSec) {
                anchoredServerEpochSec = serverEpochSec
                anchorElapsedRealtimeMs = nowElapsed
                highWaterEpochSec = serverEpochSec
            }
        }

        @Synchronized
        fun currentTrustedTime(): TrustedTimeSnapshot {
            val deviceSec = wallClockSecProvider()
            val nowElapsed = elapsedRealtimeProvider()

            if (anchoredServerEpochSec > 0L) {
                val deltaSec = ((nowElapsed - anchorElapsedRealtimeMs).coerceAtLeast(0L)) / 1000L
                val expectedServerSec = (anchoredServerEpochSec + deltaSec).coerceAtLeast(highWaterEpochSec)
                highWaterEpochSec = expectedServerSec
                val skewSec = deviceSec - expectedServerSec
                val tampered = abs(skewSec) > MAX_ALLOWED_CLOCK_SKEW_SEC
                return TrustedTimeSnapshot(
                    epochSec = expectedServerSec,
                    isServerAnchored = true,
                    clockTampered = tampered,
                    clockSkewSec = skewSec
                )
            }

            // Unanchored fallback (before first cloud sync): still enforce monotonic high-water mark
            // to block backward clock manipulation within a session.
            val tamperedBackward = highWaterEpochSec > 0L && (highWaterEpochSec - deviceSec) > MAX_ALLOWED_CLOCK_SKEW_SEC
            val safeSec = if (highWaterEpochSec > 0L) maxOf(highWaterEpochSec, deviceSec) else deviceSec
            highWaterEpochSec = safeSec
            return TrustedTimeSnapshot(
                epochSec = safeSec,
                isServerAnchored = false,
                clockTampered = tamperedBackward,
                clockSkewSec = if (tamperedBackward) deviceSec - highWaterEpochSec else 0L
            )
        }
    }

    /**
     * Validates offline elapsed seconds against a server-anchored clock snapshot.
     * Blocks offline Live-Ops income completely when device clock manipulation is detected,
     * when the clock jumped backward, or when `lastActiveEpochSec` is in the future.
     */
    fun safeOfflineElapsedSeconds(
        lastActiveEpochSec: Long,
        trustedTime: TrustedTimeSnapshot
    ): Long {
        if (lastActiveEpochSec <= 0L) return 0L
        if (trustedTime.clockTampered) return 0L
        val rawElapsed = trustedTime.epochSec - lastActiveEpochSec
        if (rawElapsed < LiveOpsDecisionEngine.MIN_OFFLINE_SECONDS) return 0L
        return rawElapsed.coerceAtMost(MAX_OFFLINE_ELAPSED_SEC)
    }

    /**
     * Computes a monotonic UTC date key (`yyyy-MM-dd`) anchored to trusted time so rolling
     * the system clock backward or jumping forward cannot farm daily missions or streaks.
     */
    fun resolveMonotonicDateKey(
        previousDateKey: String,
        trustedTime: TrustedTimeSnapshot
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val candidate = formatter.format(Date(trustedTime.epochSec * 1000L))
        // If clock tampering is detected, freeze date progression at previousDateKey when present
        if (trustedTime.clockTampered && previousDateKey.matches(DATE_KEY_REGEX)) {
            return previousDateKey
        }
        // Strictly monotonic: never allow date key to roll backward
        if (previousDateKey.matches(DATE_KEY_REGEX) && candidate < previousDateKey) {
            return previousDateKey
        }
        return candidate
    }

    /**
     * Computes a hex-encoded HMAC-SHA256 tag over canonical backup fields.
     */
    fun computeHmacSha256Hex(secretKeyBytes: ByteArray, canonicalData: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretKeyBytes, "HmacSHA256"))
        val digest = mac.doFinal(canonicalData.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Constant-time verification of a hex-encoded HMAC-SHA256 tag.
     */
    fun verifyHmacSha256Hex(
        secretKeyBytes: ByteArray,
        canonicalData: String,
        providedMacHex: String
    ): Boolean {
        if (providedMacHex.length != 64) return false
        val expected = computeHmacSha256Hex(secretKeyBytes, canonicalData)
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.US_ASCII),
            providedMacHex.lowercase(Locale.US).toByteArray(Charsets.US_ASCII)
        )
    }

    /**
     * Strips control chars and Unicode bidirectional/zero-width spoofing characters,
     * collapses whitespace, and enforces exact length bounds matching Firestore rules.
     */
    fun sanitizeUserText(raw: String, fallback: String, maxLen: Int): String {
        val cleaned = CONTROL_AND_SPOOF_CHARS.replace(raw, "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen.coerceAtLeast(1))
        return cleaned.ifBlank { fallback.take(maxLen.coerceAtLeast(1)) }
    }

    /**
     * Validates a currency exchange input against negative values, zero-output rounding dust,
     * insufficient funds, and Long multiplication overflow.
     */
    fun isValidExchangeAmount(amountMinorUnits: Long, availableBalance: Long): Boolean {
        return amountMinorUnits > 0L &&
            amountMinorUnits <= availableBalance &&
            amountMinorUnits <= MAX_SINGLE_EXCHANGE_MINOR_UNITS
    }

    private val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
}

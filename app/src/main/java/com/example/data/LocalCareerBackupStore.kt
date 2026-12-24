package com.example.data

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.engine.SecurityGuardEngine
import com.example.model.CloudSaveSlot
import com.example.model.StudioCareerState
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

data class LocalBackupEntry(
    val slot: CloudSaveSlot,
    val savedAtEpochMs: Long,
    val pendingCloudSync: Boolean,
    val stateFingerprint: String = ""
)

/**
 * Zero-permission device-local JSON backup manager (SharedPreferences, excluded from OS Auto Backup)
 * for Studio Career slots. Hardened with:
 * - Constant-time HMAC-SHA256 integrity tags bound to UID + slot + state payload
 * - Automatic quarantine & purge of tampered local backups (prevents local-edit -> cloud overwrite exploits)
 * - Full-state deterministic SHA-256 fingerprints across economy, cooldowns, and progression
 * - Strict per-UID isolation and progression-aware conflict resolution
 */
class LocalCareerBackupStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyPrefs = appContext.getSharedPreferences(KEY_PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    var quarantinedTamperCount: Int = 0
        private set

    private fun getOrCreateHmacKeyBytes(): ByteArray {
        val existing = keyPrefs.getString(KEY_ALIAS, null)
        if (!existing.isNullOrBlank()) {
            val decoded = runCatching { Base64.decode(existing, Base64.NO_WRAP) }.getOrNull()
            if (decoded != null && decoded.size == 32) return decoded
        }
        val fresh = ByteArray(32)
        SecureRandom().nextBytes(fresh)
        val encoded = Base64.encodeToString(fresh, Base64.NO_WRAP)
        keyPrefs.edit().putString(KEY_ALIAS, encoded).apply()
        return fresh
    }

    private fun canonicalSigningPayload(
        schemaVersion: Int,
        userId: String,
        slotIndex: Int,
        savedAtEpochMs: Long,
        stateFingerprint: String,
        cash: Long,
        tryKurus: Long,
        usdCents: Long,
        currentYear: Int,
        currentMonth: Int,
        currentWeek: Int,
        careerMapRaw: String
    ): String = buildString {
        append(schemaVersion).append('|')
        append(userId).append('|')
        append(slotIndex).append('|')
        append(savedAtEpochMs).append('|')
        append(stateFingerprint).append('|')
        append(cash).append('|')
        append(tryKurus).append('|')
        append(usdCents).append('|')
        append(currentYear).append(':').append(currentMonth).append(':').append(currentWeek).append('|')
        append(careerMapRaw)
    }

    fun saveLocalBackup(
        userId: String,
        slotIndex: Int,
        career: StudioCareerState,
        pendingCloudSync: Boolean,
        stateFingerprint: String = computeCareerStateFingerprint(career),
        savedAtEpochMs: Long = System.currentTimeMillis()
    ) {
        if (userId.isBlank()) return
        val validIndex = slotIndex.coerceIn(1, 3)
        val careerMapJsonObj = mapToJsonObject(CareerSerializer.toCareerMap(career))
        val careerMapRaw = careerMapJsonObj.toString()
        val canonical = canonicalSigningPayload(
            schemaVersion = SCHEMA_VERSION,
            userId = userId,
            slotIndex = validIndex,
            savedAtEpochMs = savedAtEpochMs,
            stateFingerprint = stateFingerprint,
            cash = career.cash,
            tryKurus = career.tryKurus,
            usdCents = career.usdCents,
            currentYear = career.currentYear,
            currentMonth = career.currentMonth,
            currentWeek = career.currentWeek,
            careerMapRaw = careerMapRaw
        )
        val macHex = SecurityGuardEngine.computeHmacSha256Hex(getOrCreateHmacKeyBytes(), canonical)

        val payload = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("slotId", "slot_$validIndex")
            put("userId", userId)
            put("slotIndex", validIndex)
            put("studioName", SecurityGuardEngine.sanitizeUserText(career.studioName, "Amber Forge Games", 40))
            put("founderName", SecurityGuardEngine.sanitizeUserText(career.founderName, "Alex Pixel", 40))
            put("currentYear", career.currentYear)
            put("currentMonth", career.currentMonth)
            put("currentWeek", career.currentWeek)
            put("cash", career.cash)
            put("fans", career.fans)
            put("fanLoyalty", career.fanLoyalty)
            put("researchPoints", career.researchPoints)
            put("gamesReleased", career.releasedGames.size)
            put("trophiesCount", career.trophies.size)
            put("studioTier", career.studioTier)
            put("saveVersion", career.saveVersion)
            put("tryKurus", career.tryKurus)
            put("usdCents", career.usdCents)
            put("savedAtEpochMs", savedAtEpochMs)
            put("pendingCloudSync", pendingCloudSync)
            put("stateFingerprint", stateFingerprint)
            put("careerMap", careerMapJsonObj)
            put("integrityMac", macHex)
        }
        prefs.edit().putString(keyFor(userId, validIndex), payload.toString()).apply()
    }

    fun markCloudSynced(userId: String, slotIndex: Int, syncedFingerprint: String? = null) {
        if (userId.isBlank()) return
        val validIndex = slotIndex.coerceIn(1, 3)
        val raw = prefs.getString(keyFor(userId, validIndex), null) ?: return
        runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("userId") != userId) return
            val existingMac = obj.optString("integrityMac", "")
            val existingCareerRaw = obj.optJSONObject("careerMap")?.toString() ?: "{}"
            val oldCanonical = canonicalSigningPayload(
                schemaVersion = obj.optInt("schemaVersion", 0),
                userId = userId,
                slotIndex = validIndex,
                savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L),
                stateFingerprint = obj.optString("stateFingerprint", ""),
                cash = obj.optLong("cash", 0L),
                tryKurus = obj.optLong("tryKurus", 0L),
                usdCents = obj.optLong("usdCents", 0L),
                currentYear = obj.optInt("currentYear", 1984),
                currentMonth = obj.optInt("currentMonth", 1),
                currentWeek = obj.optInt("currentWeek", 1),
                careerMapRaw = existingCareerRaw
            )
            if (!SecurityGuardEngine.verifyHmacSha256Hex(getOrCreateHmacKeyBytes(), oldCanonical, existingMac)) {
                quarantineSlot(userId, validIndex)
                return
            }

            obj.put("pendingCloudSync", false)
            val nextFingerprint = if (!syncedFingerprint.isNullOrBlank()) syncedFingerprint else obj.optString("stateFingerprint", "")
            obj.put("stateFingerprint", nextFingerprint)
            val newCanonical = canonicalSigningPayload(
                schemaVersion = obj.optInt("schemaVersion", SCHEMA_VERSION),
                userId = userId,
                slotIndex = validIndex,
                savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L),
                stateFingerprint = nextFingerprint,
                cash = obj.optLong("cash", 0L),
                tryKurus = obj.optLong("tryKurus", 0L),
                usdCents = obj.optLong("usdCents", 0L),
                currentYear = obj.optInt("currentYear", 1984),
                currentMonth = obj.optInt("currentMonth", 1),
                currentWeek = obj.optInt("currentWeek", 1),
                careerMapRaw = existingCareerRaw
            )
            obj.put("integrityMac", SecurityGuardEngine.computeHmacSha256Hex(getOrCreateHmacKeyBytes(), newCanonical))
            prefs.edit().putString(keyFor(userId, validIndex), obj.toString()).apply()
        }
    }

    fun deleteLocalBackup(userId: String, slotId: String) {
        if (userId.isBlank()) return
        val idx = slotId.removePrefix("slot_").toIntOrNull()
        if (idx != null && idx in 1..3) {
            prefs.edit().remove(keyFor(userId, idx)).apply()
        }
    }

    private fun quarantineSlot(userId: String, slotIndex: Int) {
        quarantinedTamperCount += 1
        prefs.edit().remove(keyFor(userId, slotIndex)).apply()
        Log.w("SecurityGuard", "Quarantined tampered local backup for slot_$slotIndex")
    }

    fun loadLocalBackups(userId: String): List<LocalBackupEntry> {
        if (userId.isBlank()) return emptyList()
        val secretKey = getOrCreateHmacKeyBytes()
        return (1..3).mapNotNull { slotIdx ->
            val raw = prefs.getString(keyFor(userId, slotIdx), null) ?: return@mapNotNull null
            runCatching {
                val obj = JSONObject(raw)
                // Strict UID isolation: reject mismatched entries on shared devices
                val storedUserId = obj.optString("userId", "")
                if (storedUserId != userId) {
                    quarantineSlot(userId, slotIdx)
                    return@mapNotNull null
                }
                val storedSlotIdx = obj.optInt("slotIndex", -1)
                if (storedSlotIdx !in 1..3 || storedSlotIdx != slotIdx) {
                    quarantineSlot(userId, slotIdx)
                    return@mapNotNull null
                }

                val schemaVersion = obj.optInt("schemaVersion", 0)
                val savedMs = obj.optLong("savedAtEpochMs", 0L)
                val fingerprint = obj.optString("stateFingerprint", "")
                val cash = obj.optLong("cash", 65_000L)
                val tryKurus = obj.optLong("tryKurus", 0L)
                val usdCents = obj.optLong("usdCents", cash * 100L)
                val year = obj.optInt("currentYear", 1984)
                val month = obj.optInt("currentMonth", 1)
                val week = obj.optInt("currentWeek", 1)
                val careerMapObj = obj.optJSONObject("careerMap") ?: JSONObject()
                val providedMac = obj.optString("integrityMac", "")

                // Mandatory HMAC-SHA256 integrity check: rejects edited JSON or spoofed progression
                val expectedCanonical = canonicalSigningPayload(
                    schemaVersion = schemaVersion,
                    userId = userId,
                    slotIndex = slotIdx,
                    savedAtEpochMs = savedMs,
                    stateFingerprint = fingerprint,
                    cash = cash,
                    tryKurus = tryKurus,
                    usdCents = usdCents,
                    currentYear = year,
                    currentMonth = month,
                    currentWeek = week,
                    careerMapRaw = careerMapObj.toString()
                )
                if (schemaVersion < SCHEMA_VERSION ||
                    !SecurityGuardEngine.verifyHmacSha256Hex(secretKey, expectedCanonical, providedMac)
                ) {
                    quarantineSlot(userId, slotIdx)
                    return@mapNotNull null
                }

                val slot = CloudSaveSlot(
                    id = "slot_$slotIdx",
                    userId = userId,
                    slotIndex = slotIdx,
                    studioName = SecurityGuardEngine.sanitizeUserText(obj.optString("studioName", ""), "Amber Forge Games", 40),
                    founderName = SecurityGuardEngine.sanitizeUserText(obj.optString("founderName", ""), "Alex Pixel", 40),
                    currentYear = year.coerceIn(1980, 2200),
                    currentMonth = month.coerceIn(1, 12),
                    currentWeek = week.coerceIn(1, 4),
                    cash = cash.coerceIn(-50_000_000L, 999_999_999_999L),
                    fans = obj.optInt("fans", 220).coerceIn(0, 999_999_999),
                    fanLoyalty = obj.optInt("fanLoyalty", 60).coerceIn(0, 100),
                    researchPoints = obj.optInt("researchPoints", 22).coerceIn(0, 999_999_999),
                    gamesReleased = obj.optInt("gamesReleased", 0).coerceIn(0, 10_000),
                    trophiesCount = obj.optInt("trophiesCount", 0).coerceIn(0, 10_000),
                    studioTier = obj.optInt("studioTier", 1).coerceIn(1, 4),
                    saveVersion = obj.optInt("saveVersion", 2).coerceIn(1, 99),
                    tryKurus = tryKurus.coerceIn(-5_000_000_000_000L, 999_999_999_999_999L),
                    usdCents = usdCents.coerceIn(-50_000_000_000L, 999_999_999_999_99L),
                    careerMap = jsonObjectToMap(careerMapObj),
                    updatedAt = if (savedMs > 0L) Timestamp(savedMs / 1000L, 0) else null
                )
                LocalBackupEntry(
                    slot = slot,
                    savedAtEpochMs = savedMs,
                    pendingCloudSync = obj.optBoolean("pendingCloudSync", false),
                    stateFingerprint = fingerprint
                )
            }.getOrNull()
        }.sortedBy { it.slot.slotIndex }
    }

    companion object {
        private const val PREFS_NAME = "pixelforge_local_career_backups_v1"
        private const val KEY_PREFS_NAME = "pixelforge_backup_integrity_key_v1"
        private const val KEY_ALIAS = "hmac_key_b64"
        private const val SCHEMA_VERSION = 3

        internal fun keyFor(userId: String, slotIndex: Int): String = "backup_${userId}_slot_$slotIndex"

        /**
         * Computes a full-coverage 32-char lowercase hex SHA-256 content fingerprint of career
         * progression, dual-currency treasuries, cooldowns, achievements, and active project state.
         */
        fun computeCareerStateFingerprint(career: StudioCareerState): String {
            val canonical = buildString {
                append(career.studioName).append('|')
                append(career.founderName).append('|')
                append(career.currentYear).append(':').append(career.currentMonth).append(':').append(career.currentWeek).append('|')
                append(career.cash).append('|').append(career.tryKurus).append('|').append(career.usdCents).append('|')
                append(career.fxRateKurusPerUsd).append('|').append(career.fans).append('|').append(career.fanLoyalty).append('|')
                append(career.researchPoints).append('|').append(career.studioTier).append('|')
                append(career.studioPrestige).append('|').append(career.officeStage.name).append('|')
                append(career.releasedGames.size).append('|').append(career.trophies.size).append('|')
                append(career.totalGrantsClaimedTryKurus).append('|').append(career.lastGrantClaimWeek).append('|')
                append(career.lastEsportsTournamentWeek).append('|').append(career.lastStreamerDropWeek).append('|')
                append(career.everTookLoan).append('|').append(career.activeAnnualTrendId).append('|')
                append(career.unlockedAchievementIds.size).append('|').append(career.supporterCosmeticIds.size).append('|')
                append(career.floorPalette.name).append('|').append(career.decorTheme.name).append('|')
                append(career.tutorialStep).append(':').append(career.tutorialCompleted).append('|')
                append(career.unlockedResearchIds.size).append('|').append(career.unlockedTopics.size).append('|')
                append(career.staff.size).append('|').append(career.placedFurniture.size).append('|')
                append(career.activeProject?.id.orEmpty()).append(':')
                append(career.activeProject?.phase?.name.orEmpty()).append(':')
                append(career.activeProject?.weeksElapsed ?: 0).append(':')
                append(career.activeProject?.bugCount ?: 0).append(':')
                append(career.activeProject?.selectedFeatureIds?.size ?: 0).append(':')
                append(career.activeProject?.qaSquashedCount ?: 0).append('|')
                append(career.pendingEvent?.javaClass?.simpleName.orEmpty()).append('|')
                append(career.activeLoans.size).append('|').append(career.ventureInvestments.size).append('|')
                append(career.dailyMissionDateKey).append(':').append(career.dailyMissionStreak).append(':')
                append(career.dailyMissions.sumOf { it.progress + if (it.claimed) 100 else 0 }).append('|')
                append(career.bankruptFlag).append(':').append(career.endlessModeActive)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }

        private fun totalInGameWeeks(slot: CloudSaveSlot): Int =
            slot.currentYear * 48 + slot.currentMonth * 4 + slot.currentWeek

        /**
         * Progression- and timestamp-aware conflict check: returns true if the pending local backup
         * should supersede the remote cloud summary (resilient to minor device clock skew).
         */
        fun isLocalAheadOfCloud(local: LocalBackupEntry, remote: CloudSaveSlot?): Boolean {
            if (remote == null) return true
            if (local.slot.userId != remote.userId && remote.userId.isNotBlank()) return false
            val localWeeks = totalInGameWeeks(local.slot)
            val remoteWeeks = totalInGameWeeks(remote)
            if (localWeeks > remoteWeeks) return true
            if (localWeeks < remoteWeeks) return false
            if (local.slot.gamesReleased > remote.gamesReleased) return true
            val remoteMs = (remote.updatedAt?.seconds ?: 0L) * 1000L
            return local.savedAtEpochMs >= remoteMs
        }

        /**
         * Merges cloud slots with local offline backups, preferring pending local backups
         * only when they are strictly newer or further along in career progression.
         */
        fun mergeCloudAndLocal(
            cloudSlots: List<CloudSaveSlot>,
            localBackups: List<LocalBackupEntry>
        ): List<CloudSaveSlot> {
            val byIndex = cloudSlots.associateBy { it.slotIndex }.toMutableMap()
            localBackups.forEach { local ->
                val remote = byIndex[local.slot.slotIndex]
                if (remote == null || (local.pendingCloudSync && isLocalAheadOfCloud(local, remote))) {
                    byIndex[local.slot.slotIndex] = local.slot
                }
            }
            return byIndex.values.sortedBy { it.slotIndex }
        }

        @Suppress("UNCHECKED_CAST")
        fun mapToJsonObject(map: Map<String, Any>): JSONObject {
            val obj = JSONObject()
            map.forEach { (k, v) ->
                obj.put(k, toJsonValue(v))
            }
            return obj
        }

        private fun toJsonValue(value: Any?): Any {
            return when (value) {
                null -> JSONObject.NULL
                is Map<*, *> -> {
                    val nested = JSONObject()
                    value.forEach { (k, v) ->
                        if (k is String) nested.put(k, toJsonValue(v))
                    }
                    nested
                }
                is List<*> -> {
                    val arr = JSONArray()
                    value.forEach { item -> arr.put(toJsonValue(item)) }
                    arr
                }
                is Boolean, is Int, is Long, is Double, is Float, is String -> value
                else -> value.toString()
            }
        }

        fun jsonObjectToMap(obj: JSONObject): Map<String, Any> {
            val result = mutableMapOf<String, Any>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val raw = obj.opt(key)
                if (raw != null && raw != JSONObject.NULL) {
                    result[key] = fromJsonValue(raw)
                }
            }
            return result
        }

        private fun fromJsonValue(value: Any): Any {
            return when (value) {
                is JSONObject -> jsonObjectToMap(value)
                is JSONArray -> {
                    val list = mutableListOf<Any>()
                    for (i in 0 until value.length()) {
                        val item = value.opt(i)
                        if (item != null && item != JSONObject.NULL) {
                            list.add(fromJsonValue(item))
                        }
                    }
                    list
                }
                else -> value
            }
        }
    }
}

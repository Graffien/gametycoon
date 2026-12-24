package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CareerSerializer
import com.example.data.CloudSaveRepository
import com.example.data.LocalBackupEntry
import com.example.data.LocalCareerBackupStore
import com.example.data.OperationType
import com.example.data.buildSanitizedFirestoreErrorPayload
import com.example.engine.SimulationEngine
import com.example.i18n.AppLanguage
import com.example.model.CloudSaveSlot
import com.example.model.FounderSpecialty
import com.example.model.GameGenre
import com.example.model.GameSize
import com.example.model.ReleasedGame
import com.example.model.SaveSlotPayload
import com.example.model.StudioFloorPalette
import com.example.model.TargetAudience
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityAndCloudLayerTest {

    @Test
    fun errorLogPayload_stripsEmailPiiAndPreservesDiagnostics() {
        val json = buildSanitizedFirestoreErrorPayload(
            errorMessage = "PERMISSION_DENIED: Missing or insufficient permissions.",
            operationType = OperationType.GET,
            path = "users/uid_123/saveSlotPayloads/slot_1",
            userId = "uid_123",
            emailVerified = true,
            tenantId = null,
            providerIds = listOf("google.com")
        )

        val parsed = org.json.JSONObject(json)
        val authInfo = parsed.getJSONObject("authInfo")
        val providers = authInfo.getJSONArray("providerInfo")
        assertFalse("Email field must never be logged to Logcat", authInfo.has("email"))
        assertFalse("Provider email must never be logged", providers.getJSONObject(0).has("email"))
        assertEquals("uid_123", authInfo.getString("userId"))
        assertEquals("google.com", providers.getJSONObject(0).getString("providerId"))
        assertEquals("get", parsed.getString("operationType"))
        assertEquals("users/uid_123/saveSlotPayloads/slot_1", parsed.getString("path"))
    }

    @Test
    fun hallOfFameRecordId_isAlwaysRuleSafe() {
        val game = ReleasedGame(
            id = "game/bad id?@#2026!",
            title = "Chrono Pixel",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformNames = listOf("HomePC"),
            engineName = "Basic",
            releaseYear = 1988,
            releaseMonth = 5,
            reviewScore = 9.4,
            reviews = emptyList(),
            unitsSold = 120_000L,
            totalRevenue = 4_000_000L,
            totalCost = 100_000L,
            weeksOnMarket = 12,
            onMarket = true,
            hypeAtLaunch = 80
        )

        val recordId = CloudSaveRepository.buildHallOfFameRecordId(game)
        assertTrue(recordId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
        assertTrue(recordId.length in 1..100)
    }

    @Test
    fun splitSummaryAndPayload_hydratesFullCareerStateIdentically() {
        val original = SimulationEngine.createNewCareer(
            studioName = "Amber Forge",
            founderName = "Mert",
            specialty = FounderSpecialty.MASTER_DESIGNER,
            lang = AppLanguage.TR
        ).copy(cash = 185_000L, fans = 2_450, researchPoints = 64)

        val summary = CloudSaveSlot(
            id = "slot_1",
            userId = "uid_123",
            slotIndex = 1,
            studioName = original.studioName,
            founderName = original.founderName,
            currentYear = original.currentYear,
            currentMonth = original.currentMonth,
            currentWeek = original.currentWeek,
            cash = original.cash,
            fans = original.fans,
            fanLoyalty = original.fanLoyalty,
            researchPoints = original.researchPoints,
            gamesReleased = original.releasedGames.size,
            trophiesCount = original.trophies.size,
            studioTier = original.studioTier,
            careerMap = emptyMap()
        )
        val payload = SaveSlotPayload(
            id = "slot_1",
            userId = "uid_123",
            slotIndex = 1,
            careerMap = CareerSerializer.toCareerMap(original)
        )

        val restored = CareerSerializer.fromCloudSaveSlot(summary.copy(careerMap = payload.careerMap))
        assertEquals(original.studioName, restored.studioName)
        assertEquals(original.founderName, restored.founderName)
        assertEquals(original.cash, restored.cash)
        assertEquals(original.fans, restored.fans)
        assertEquals(original.researchPoints, restored.researchPoints)
        assertEquals(original.staff.size, restored.staff.size)
        assertEquals(original.rooms.size, restored.rooms.size)
    }

    @Test
    fun backupFingerprint_isDeterministicAndDetectsStateChanges() {
        val career = SimulationEngine.createNewCareer(
            studioName = "PixelByte",
            founderName = "Ece",
            specialty = FounderSpecialty.CODE_WIZARD,
            lang = AppLanguage.TR
        )
        val fp1 = LocalCareerBackupStore.computeCareerStateFingerprint(career)
        val fp2 = LocalCareerBackupStore.computeCareerStateFingerprint(career.copy())
        val fpPaletteChanged = LocalCareerBackupStore.computeCareerStateFingerprint(
            career.copy(floorPalette = StudioFloorPalette.CYBERPUNK_16BIT)
        )
        val fpCashChanged = LocalCareerBackupStore.computeCareerStateFingerprint(
            career.copy(cash = career.cash + 5000L)
        )

        assertEquals(32, fp1.length)
        assertEquals(fp1, fp2)
        assertNotEquals(fp1, fpPaletteChanged)
        assertNotEquals(fp1, fpCashChanged)
    }

    @Test
    fun backupConflictResolution_prefersFurtherProgressionAndEnforcesUidIsolation() {
        val remoteNewerTimestamp = CloudSaveSlot(
            id = "slot_1",
            userId = "uid_alpha",
            slotIndex = 1,
            studioName = "Studio A",
            currentYear = 1986,
            currentMonth = 3,
            currentWeek = 2,
            updatedAt = Timestamp(2_000_000L, 0)
        )
        val localFurtherAhead = LocalBackupEntry(
            slot = remoteNewerTimestamp.copy(currentYear = 1987, currentMonth = 1, currentWeek = 1),
            savedAtEpochMs = 1_500_000_000L,
            pendingCloudSync = true,
            stateFingerprint = "abc123"
        )
        val localBehind = LocalBackupEntry(
            slot = remoteNewerTimestamp.copy(currentYear = 1985, currentMonth = 8, currentWeek = 4),
            savedAtEpochMs = 9_999_999_000L,
            pendingCloudSync = true,
            stateFingerprint = "def456"
        )
        val mismatchedUid = LocalBackupEntry(
            slot = remoteNewerTimestamp.copy(userId = "uid_other", currentYear = 1995),
            savedAtEpochMs = 9_999_999_000L,
            pendingCloudSync = true
        )

        assertTrue(LocalCareerBackupStore.isLocalAheadOfCloud(localFurtherAhead, remoteNewerTimestamp))
        assertFalse(LocalCareerBackupStore.isLocalAheadOfCloud(localBehind, remoteNewerTimestamp))
        assertFalse(LocalCareerBackupStore.isLocalAheadOfCloud(mismatchedUid, remoteNewerTimestamp))
    }

    @Test
    fun localBackupStore_isolatesUsersAndPersistsSyncFingerprint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalCareerBackupStore(context)
        val career = SimulationEngine.createNewCareer(
            studioName = "Retro Lab",
            founderName = "Can",
            specialty = FounderSpecialty.PIXEL_ARTISAN,
            lang = AppLanguage.TR
        )
        val fp = LocalCareerBackupStore.computeCareerStateFingerprint(career)

        store.saveLocalBackup("uid_a", 1, career, pendingCloudSync = true, stateFingerprint = fp)
        val backupsA = store.loadLocalBackups("uid_a")
        val backupsB = store.loadLocalBackups("uid_b")

        assertEquals(1, backupsA.size)
        assertTrue(backupsA[0].pendingCloudSync)
        assertEquals(fp, backupsA[0].stateFingerprint)
        assertTrue(backupsB.isEmpty())

        store.markCloudSynced("uid_a", 1, syncedFingerprint = fp)
        val syncedA = store.loadLocalBackups("uid_a")
        assertFalse(syncedA[0].pendingCloudSync)
        assertEquals(fp, syncedA[0].stateFingerprint)

        store.deleteLocalBackup("uid_a", "slot_1")
        assertTrue(store.loadLocalBackups("uid_a").isEmpty())
    }
}

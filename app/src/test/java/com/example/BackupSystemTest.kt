package com.example

import com.example.data.backup.BACKUP_FORMAT_MARKER
import com.example.data.backup.BackupArchiveV1
import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupDailyTask
import com.example.data.backup.BackupDeadline
import com.example.data.backup.BackupPreferencesPayload
import com.example.data.backup.BackupRecycleBinItem
import com.example.data.backup.BackupSelfPacedCourse
import com.example.data.backup.BackupSleepLog
import com.example.data.backup.BackupTrophy
import com.example.data.backup.BackupWaterLog
import com.example.data.backup.BackupWishlistItem
import com.example.data.backup.BackupWorkoutExercise
import com.example.data.backup.BackupWorkoutSplit
import com.example.data.backup.toBackup
import com.example.data.backup.toEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class BackupSystemTest {

    @Test
    fun `decodeAndValidate rejects arbitrary json without required NextStep header`() {
        val invalidPayloads = listOf(
            "",
            "   ",
            "{}",
            """{"hello":"world","tasks":[1,2,3]}""",
            """{"formatMarker":"other_app","schemaVersion":1}""",
            """{"formatMarker":"$BACKUP_FORMAT_MARKER","schemaVersion":99}""",
        )

        invalidPayloads.forEach { payload ->
            try {
                BackupCodec.decodeAndValidate(payload)
                fail("Expected invalid payload to throw: $payload")
            } catch (_: IllegalArgumentException) {
                // Expected rejection
            }
        }
    }

    @Test
    fun `normalizeForImport sanitizes orphans, duplicates, expired bin items, and running timers`() {
        val nowMs = 1_700_000_000_000L
        val raw = BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(
                activeSplitId = 1,
                isDeadlineBannerCollapsed = false,
            ),
            dailyTasks = listOf(
                BackupDailyTask(id = 1, title = "First", dueDateKey = "2026-12-02", isCompleted = false, createdAtEpochMs = nowMs),
                BackupDailyTask(id = 1, title = "Duplicate ID", dueDateKey = "2026-12-02", isCompleted = false, createdAtEpochMs = nowMs),
                BackupDailyTask(id = 3, title = "   ", dueDateKey = "2026-12-02", isCompleted = false, createdAtEpochMs = nowMs),
            ),
            waterLogs = listOf(
                BackupWaterLog(dateKey = "2026-12-02", checkedMask = 0xFF, updatedAtEpochMs = nowMs),
            ),
            selfPacedCourses = listOf(
                BackupSelfPacedCourse(
                    id = 1,
                    title = "Systems",
                    source = "",
                    totalModules = 0,
                    completedModules = 5,
                    totalLoggedSeconds = 120L,
                    activeStudyStartedEpochMs = nowMs - 60_000L,
                    isGraduated = false,
                ),
            ),
            workoutSplits = listOf(
                BackupWorkoutSplit(id = 1, name = "Push", sortOrder = 0, assignedDaysMask = 0b1),
                BackupWorkoutSplit(id = 1, name = "Pull", sortOrder = 1, assignedDaysMask = 0b10),
            ),
            workoutExercises = listOf(
                BackupWorkoutExercise(id = 1, splitId = 1, name = "Bench", sets = 20, reps = 200, targetWeight = "", completedSetsMask = 0xFFFF, sortOrder = 0),
                BackupWorkoutExercise(id = 2, splitId = 999, name = "Orphan", sets = 3, reps = 10, targetWeight = "20", completedSetsMask = 0, sortOrder = 1),
            ),
            sleepLogs = listOf(
                BackupSleepLog(dateKey = "2026-12-02", hours = 22f, loggedAtEpochMs = nowMs),
            ),
            recycleBinItems = listOf(
                BackupRecycleBinItem(
                    id = 1,
                    itemType = "TASK",
                    sourceSection = "TODAY",
                    title = "Expired",
                    subtitle = "",
                    payloadJson = "{}",
                    deletedAtEpochMs = nowMs - 10_000L,
                    expiresAtEpochMs = nowMs - 1L,
                ),
                BackupRecycleBinItem(
                    id = 2,
                    itemType = "TASK",
                    sourceSection = "TODAY",
                    title = "Valid",
                    subtitle = "",
                    payloadJson = "{}",
                    deletedAtEpochMs = nowMs - 1_000L,
                    expiresAtEpochMs = nowMs + 60_000L,
                ),
            ),
        )

        val preview = BackupCodec.decodeAndValidate(BackupCodec.encode(raw), nowMs = nowMs)
        val norm = preview.archive

        assertEquals(2, norm.dailyTasks.size)
        assertEquals(2, norm.dailyTasks.map { it.id }.toSet().size)
        assertEquals(0b111111, norm.waterLogs.single().checkedMask)
        assertEquals(1, norm.selfPacedCourses.single().totalModules)
        assertEquals(1, norm.selfPacedCourses.single().completedModules)
        assertEquals(180L, norm.selfPacedCourses.single().totalLoggedSeconds)
        assertNull(norm.selfPacedCourses.single().activeStudyStartedEpochMs)
        assertEquals(2, norm.workoutSplits.size)
        assertEquals(2, norm.workoutSplits.map { it.id }.toSet().size)
        assertEquals(1, norm.workoutExercises.size)
        assertEquals(12, norm.workoutExercises.single().sets)
        assertEquals(100, norm.workoutExercises.single().reps)
        assertEquals("BW", norm.workoutExercises.single().targetWeight)
        assertEquals(16f, norm.sleepLogs.single().hours, 0.01f)
        assertEquals(1, norm.recycleBinItems.size)
        assertEquals("Valid", norm.recycleBinItems.single().title)
        assertEquals(norm.totalRecords, preview.totalRecords)
    }

    @Test
    fun `stream encode and decode roundtrips all tables and UTF-8 BOM cleanly`() {
        val nowMs = 1_700_000_000_000L
        val archive = BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(
                activeSplitId = 5,
                isDeadlineBannerCollapsed = false,
                lastAutoScheduledDateKey = "2026-12-02",
            ),
            dailyTasks = listOf(
                BackupDailyTask(id = 1, title = "Streamed Task", dueDateKey = "2026-12-02", isCompleted = false, createdAtEpochMs = nowMs),
            ),
            waterLogs = listOf(
                BackupWaterLog(dateKey = "2026-12-02", checkedMask = 0b001111, updatedAtEpochMs = nowMs),
            ),
            deadlines = listOf(
                BackupDeadline(id = 2, title = "Midterm", category = "EXAM", courseCode = "CS 201", dueAtEpochMs = nowMs + 86_400_000L, alertLeadTimeDays = 3, isCompleted = false),
            ),
            selfPacedCourses = listOf(
                BackupSelfPacedCourse(id = 3, title = "Algorithms", source = "MIT", totalModules = 12, completedModules = 4, totalLoggedSeconds = 7200L, isGraduated = false),
            ),
            workoutSplits = listOf(
                BackupWorkoutSplit(id = 5, name = "Upper", sortOrder = 0, assignedDaysMask = 0b101),
            ),
            workoutExercises = listOf(
                BackupWorkoutExercise(id = 6, splitId = 5, name = "Pull-ups", sets = 4, reps = 8, targetWeight = "BW", completedSetsMask = 0b0011, sortOrder = 0),
            ),
            sleepLogs = listOf(
                BackupSleepLog(dateKey = "2026-12-02", hours = 8.0f, loggedAtEpochMs = nowMs),
            ),
            trophies = listOf(
                BackupTrophy(id = 8, title = "Built App", category = "SKILL", completedAtEpochMs = nowMs, takeawayNotes = "Shipped"),
            ),
            wishlistItems = listOf(
                BackupWishlistItem(id = 9, title = "DDIA", category = "BOOK", notes = "Ch 1-4", linkUrl = "https://example.com", createdAtEpochMs = nowMs),
            ),
            recycleBinItems = listOf(
                BackupRecycleBinItem(id = 10, itemType = "TASK", sourceSection = "TODAY", title = "Old Task", subtitle = "Task", payloadJson = "{}", deletedAtEpochMs = nowMs, expiresAtEpochMs = nowMs + 100_000L),
            ),
        )

        val baos = ByteArrayOutputStream()
        baos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        BackupCodec.encodeToStream(archive, baos)

        val rawString = baos.toString(Charsets.UTF_8.name())
        val fromText = BackupCodec.decodeAndValidate(rawString, nowMs = nowMs)
        val fromStream = BackupCodec.decodeAndValidateFromStream(ByteArrayInputStream(baos.toByteArray()), nowMs = nowMs)

        assertEquals(10, fromText.totalRecords)
        assertEquals(fromText.archive, fromStream.archive)
        assertEquals(5, fromStream.archive.preferences.activeSplitId)
        assertEquals("Streamed Task", fromStream.archive.dailyTasks.single().toEntity().toBackup().title)
    }

    @Test
    fun `legacy backup with removed physiqueEntries and vaultPin decodes cleanly`() {
        val nowMs = 1_700_000_000_000L
        val legacyJson = """
            {
              "formatMarker": "$BACKUP_FORMAT_MARKER",
              "schemaVersion": 1,
              "exportedAtEpochMs": $nowMs,
              "preferences": {"vaultPin": "4826", "activeSplitId": -1},
              "dailyTasks": [{"id": 1, "title": "Keep Me", "dueDateKey": "2026-12-02", "isCompleted": false, "createdAtEpochMs": $nowMs}],
              "physiqueEntries": [{"id": 7, "dateEpochMs": $nowMs, "weightKg": 75.0, "notes": "Legacy", "photoDataUrl": "data:image/jpeg;base64,AAAA"}],
              "recycleBinItems": [
                {"id": 1, "itemType": "PHYSIQUE_ENTRY", "sourceSection": "FITNESS", "title": "Old Photo", "subtitle": "", "payloadJson": "{}", "deletedAtEpochMs": $nowMs, "expiresAtEpochMs": ${nowMs + 100_000L}},
                {"id": 2, "itemType": "TASK", "sourceSection": "TODAY", "title": "Keep Bin Task", "subtitle": "", "payloadJson": "{}", "deletedAtEpochMs": $nowMs, "expiresAtEpochMs": ${nowMs + 100_000L}}
              ]
            }
        """.trimIndent()

        val preview = BackupCodec.decodeAndValidate(legacyJson, nowMs = nowMs)
        assertEquals(1, preview.taskCount)
        assertEquals(1, preview.recycleBinCount)
        assertEquals("Keep Bin Task", preview.archive.recycleBinItems.single().title)
        assertEquals(false, preview.archive.preferences.isWaterTrackerEnabled)
    }

    @Test
    fun `water tracker preference round-trips when enabled and deadline placeholder tags sanitize cleanly`() {
        val nowMs = 1_700_000_000_000L
        val raw = BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(
                activeSplitId = 1,
                isDeadlineBannerCollapsed = true,
                isWaterTrackerEnabled = true,
            ),
            deadlines = listOf(
                BackupDeadline(id = 1, title = "Zero Width Tag", category = "EXAM", courseCode = "\u200B\u00A0 ", dueAtEpochMs = nowMs + 86_400_000L, alertLeadTimeDays = 3, isCompleted = false),
                BackupDeadline(id = 2, title = "Placeholder Tag", category = "ASSIGNMENT", courseCode = " N/A ", dueAtEpochMs = nowMs + 86_400_000L, alertLeadTimeDays = 3, isCompleted = false),
                BackupDeadline(id = 3, title = "Valid Tag", category = "ASSIGNMENT", courseCode = "  CS   301  ", dueAtEpochMs = nowMs + 86_400_000L, alertLeadTimeDays = 3, isCompleted = false),
            ),
        )

        val preview = BackupCodec.decodeAndValidate(BackupCodec.encode(raw), nowMs = nowMs)
        assertEquals(true, preview.archive.preferences.isWaterTrackerEnabled)
        assertEquals("", preview.archive.deadlines[0].courseCode)
        assertEquals("", preview.archive.deadlines[1].courseCode)
        assertEquals("CS 301", preview.archive.deadlines[2].courseCode)
    }

    @Test
    fun `wishlist custom tags preserve cleanly while legacy prebuilt categories are stripped`() {
        val nowMs = 1_700_000_000_000L
        val legacyRaw = BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(),
            wishlistItems = listOf(
                BackupWishlistItem(id = 1, title = "Legacy Book", category = "BOOK", notes = "", createdAtEpochMs = nowMs),
                BackupWishlistItem(id = 2, title = "Custom Hardware", category = "Hardware", notes = "", createdAtEpochMs = nowMs),
            ),
        )
        val legacyPreview = BackupCodec.decodeAndValidate(BackupCodec.encode(legacyRaw), nowMs = nowMs)
        assertEquals("", legacyPreview.archive.wishlistItems[0].category)
        assertEquals("Hardware", legacyPreview.archive.wishlistItems[1].category)
        assertEquals(listOf("Hardware"), legacyPreview.archive.preferences.wishlistTags)

        val customRaw = BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(wishlistTags = listOf("Reading", "Systems")),
            wishlistItems = listOf(
                BackupWishlistItem(id = 1, title = "DDIA", category = "reading", notes = "", createdAtEpochMs = nowMs),
                BackupWishlistItem(id = 2, title = "Untagged Idea", category = "", notes = "", createdAtEpochMs = nowMs),
            ),
        )
        val customPreview = BackupCodec.decodeAndValidate(BackupCodec.encode(customRaw), nowMs = nowMs)
        assertEquals(listOf("Reading", "Systems"), customPreview.archive.preferences.wishlistTags)
        assertEquals("Reading", customPreview.archive.wishlistItems[0].category)
        assertEquals("", customPreview.archive.wishlistItems[1].category)
    }
}

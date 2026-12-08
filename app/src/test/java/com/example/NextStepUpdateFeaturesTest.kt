package com.example

import com.example.data.ai.AiActionCommand
import com.example.data.ai.AiActionParser
import com.example.data.ai.AiContextPreprocessor
import com.example.data.ai.AiContextSnapshot
import com.example.data.ai.AiDeadlineContext
import com.example.data.ai.AiWishlistContext
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.DeadlineCategory
import com.example.ui.academics.AcademicsUiState
import com.example.ui.academics.DeadlineFilter
import com.example.ui.academics.StrictDeadlineUi
import com.example.util.AcademicFormatters
import com.example.util.DeadlineUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextStepUpdateFeaturesTest {

    @Test
    fun `water tracker defaults to disabled in preferences snapshot`() {
        val snapshot = AppPreferencesSnapshot()
        assertFalse(snapshot.isWaterTrackerEnabled)
    }

    @Test
    fun `sanitizeCourseTag strips invisible unicode, blanks, and placeholder tokens`() {
        assertEquals("", AcademicFormatters.sanitizeCourseTag(null))
        assertEquals("", AcademicFormatters.sanitizeCourseTag(""))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("   "))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("\u200B\u00A0\uFEFF\u2060"))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("null"))
        assertEquals("", AcademicFormatters.sanitizeCourseTag(" N/A "))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("none"))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("-"))
        assertEquals("", AcademicFormatters.sanitizeCourseTag("undefined"))
        assertEquals("CS 301", AcademicFormatters.sanitizeCourseTag("  CS\u00A0\u00A0 301\u200B "))
    }

    @Test
    fun `ai context omits hydration when water tracker is disabled and includes it when enabled`() {
        val disabledSnapshot = AiContextSnapshot(
            todayDateKey = "2026-12-06",
            todayWeekdayName = "Sunday",
            isWaterTrackerEnabled = false,
            waterCheckedSlots = 4,
            waterLitersConsumed = 2.0f,
            waterTargetLiters = 3.0f,
        )
        val disabledMd = AiContextPreprocessor.toSortedMarkdown(disabledSnapshot)
        val disabledCompact = disabledSnapshot.toCompactPromptPayload()
        assertFalse(disabledMd.contains("Hydration:"))
        assertFalse(disabledCompact.contains("WATER:"))

        val enabledSnapshot = disabledSnapshot.copy(isWaterTrackerEnabled = true)
        val enabledMd = AiContextPreprocessor.toSortedMarkdown(enabledSnapshot)
        val enabledCompact = enabledSnapshot.toCompactPromptPayload()
        assertTrue(enabledMd.contains("- Hydration: 2.0/3.0 L (4/6)"))
        assertTrue(enabledCompact.contains("WATER:2.0/3.0L(4/6)"))
    }

    @Test
    fun `ai markdown omits course code parenthetical when deadline tag is empty or invisible`() {
        val snapshot = AiContextSnapshot(
            todayDateKey = "2026-12-06",
            todayWeekdayName = "Sunday",
            strictDeadlines = listOf(
                AiDeadlineContext(
                    id = 1,
                    title = "Submit Essay",
                    category = DeadlineCategory.ASSIGNMENT,
                    courseCode = "\u200B  ",
                    dueAtEpochMs = 1_800_000_000_000L,
                    dueAtLabel = "Dec 08 · 5:00 PM",
                    countdownLabel = "2d 0h left",
                    isAlertActive = false,
                ),
            ),
        )
        val md = AiContextPreprocessor.toSortedMarkdown(snapshot)
        assertTrue(md.contains("Submit Essay (assignment): Dec 08 · 5:00 PM [2d 0h left]"))
    }

    @Test
    fun `academics ui state filters deadlines across ALL, ACTIVE, and DONE`() {
        val items = listOf(
            StrictDeadlineUi(
                id = 1,
                title = "Active Exam",
                category = DeadlineCategory.EXAM,
                courseCode = "CS 201",
                dueAtEpochMs = 1_800_000_000_000L,
                dueDateTimeLabel = "Dec 10 · 9:00 AM",
                countdownLabel = "3d 0h left",
                alertLeadTimeDays = 3,
                urgency = DeadlineUrgency.CRITICAL_WARNING,
                isCompleted = false,
            ),
            StrictDeadlineUi(
                id = 2,
                title = "Completed Lab",
                category = DeadlineCategory.ASSIGNMENT,
                courseCode = "",
                dueAtEpochMs = 1_799_000_000_000L,
                dueDateTimeLabel = "Dec 05 · 5:00 PM",
                countdownLabel = "OVERDUE",
                alertLeadTimeDays = 2,
                urgency = DeadlineUrgency.STANDARD,
                isCompleted = true,
            ),
        )

        val allState = AcademicsUiState(deadlines = items, deadlineFilter = DeadlineFilter.ALL)
        val activeState = allState.copy(deadlineFilter = DeadlineFilter.ACTIVE)
        val doneState = allState.copy(deadlineFilter = DeadlineFilter.DONE)

        assertEquals(2, allState.filteredDeadlines.size)
        assertEquals(listOf(1), activeState.filteredDeadlines.map { it.id })
        assertEquals(listOf(2), doneState.filteredDeadlines.map { it.id })
    }

    @Test
    fun `wishlist starts with no prebuilt tags and AI formats tagged and untagged items cleanly`() {
        val snapshotPrefs = AppPreferencesSnapshot()
        assertTrue(snapshotPrefs.wishlistTags.isEmpty())
        assertEquals("", AcademicFormatters.sanitizeWishlistTag(" \u200B none "))
        assertEquals("Systems", AcademicFormatters.sanitizeWishlistTag("  Systems  "))

        val aiSnapshot = AiContextSnapshot(
            todayDateKey = "2026-12-07",
            todayWeekdayName = "Monday",
            wishlistItems = listOf(
                AiWishlistContext(id = 1, title = "Build Compiler", tag = "Systems", notes = "LLVM"),
                AiWishlistContext(id = 2, title = "Sketch UI", tag = "", notes = ""),
            ),
        )
        val md = AiContextPreprocessor.toSortedMarkdown(aiSnapshot)
        val compact = aiSnapshot.toCompactPromptPayload()
        assertTrue(md.contains("- [id:1] [Wishlist · Systems] Build Compiler — LLVM"))
        assertTrue(md.contains("- [id:2] [Wishlist] Sketch UI"))
        assertTrue(compact.contains("Build Compiler[Systems](LLVM)"))
        assertTrue(compact.contains("Sketch UI"))

        val parsed = AiActionParser.parseFullResponse(
            """
            Done.
            <<<NEXTSTEP_ACTIONS>>>
            [
              {"action":"add_wishlist_item","title":"Read Paper","tag":"Research"},
              {"action":"add_wishlist_item","title":"Untagged Idea"},
              {"action":"promote_wishlist_item","id":2,"target":"deadline","due_at":"2026-12-10 18:00"}
            ]
            <<<END_NEXTSTEP_ACTIONS>>>
            """.trimIndent(),
        )
        assertEquals(3, parsed.actions.size)
        val first = parsed.actions[0] as AiActionCommand.AddWishlistItem
        val second = parsed.actions[1] as AiActionCommand.AddWishlistItem
        val third = parsed.actions[2] as AiActionCommand.PromoteWishlistItem
        assertEquals("Research", first.tag)
        assertEquals("", second.tag)
        assertEquals("deadline", third.target)
    }
}

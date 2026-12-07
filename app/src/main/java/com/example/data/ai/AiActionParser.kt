package com.example.data.ai

import com.example.data.local.DeadlineCategory
import com.example.data.local.TrophyCategory
import com.example.data.local.WishlistCategory
import com.example.util.AcademicFormatters
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

data class ParsedAssistantReply(
    val visibleText: String,
    val actions: List<AiActionCommand>,
)

object AiActionParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Returns how many leading characters of [raw] are safe to stream visibly without risking
     * exposing [ACTION_BLOCK_START] or any partial prefix of it while tokens arrive.
     */
    fun safeVisibleLength(raw: CharSequence): Int {
        val fullIdx = raw.indexOf(ACTION_BLOCK_START)
        if (fullIdx >= 0) {
            return trimTrailingWhitespaceLength(raw, fullIdx)
        }
        val maxPrefix = (ACTION_BLOCK_START.length - 1).coerceAtMost(raw.length)
        for (len in maxPrefix downTo 1) {
            val tailStart = raw.length - len
            var matches = true
            for (i in 0 until len) {
                if (raw[tailStart + i] != ACTION_BLOCK_START[i]) {
                    matches = false
                    break
                }
            }
            if (matches) {
                return tailStart
            }
        }
        return raw.length
    }

    private fun trimTrailingWhitespaceLength(text: CharSequence, endExclusive: Int): Int {
        var end = endExclusive.coerceIn(0, text.length)
        while (end > 0 && text[end - 1].isWhitespace()) {
            end--
        }
        return end
    }

    fun parseFullResponse(raw: String): ParsedAssistantReply {
        val startIdx = raw.indexOf(ACTION_BLOCK_START)
        if (startIdx == -1) {
            return ParsedAssistantReply(
                visibleText = raw.trim(),
                actions = emptyList(),
            )
        }

        val visible = raw.substring(0, startIdx).trim()
        val afterStart = raw.substring(startIdx + ACTION_BLOCK_START.length)
        val endIdx = afterStart.indexOf(ACTION_BLOCK_END)
        val blockBody = if (endIdx >= 0) afterStart.substring(0, endIdx) else afterStart
        val actions = parseActionArray(blockBody)
        return ParsedAssistantReply(
            visibleText = visible,
            actions = actions,
        )
    }

    private fun parseActionArray(rawBlock: String): List<AiActionCommand> {
        val cleaned = stripMarkdownFence(rawBlock).trim()
        if (cleaned.isEmpty()) return emptyList()
        val jsonSlice = extractJsonArraySlice(cleaned) ?: return emptyList()
        val array = runCatching { json.parseToJsonElement(jsonSlice).jsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { elem ->
            runCatching { parseSingleAction(elem.jsonObject) }.getOrNull()
        }
    }

    private fun stripMarkdownFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutOpen = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        val closeFence = withoutOpen.lastIndexOf("```")
        return if (closeFence >= 0) withoutOpen.substring(0, closeFence).trim() else withoutOpen.trim()
    }

    private fun extractJsonArraySlice(text: String): String? {
        val firstBracket = text.indexOf('[')
        val lastBracket = text.lastIndexOf(']')
        if (firstBracket == -1 || lastBracket < firstBracket) return null
        return text.substring(firstBracket, lastBracket + 1)
    }

    private fun parseSingleAction(obj: JsonObject): AiActionCommand? {
        val type = obj.optString("action")?.lowercase(Locale.US)?.trim().orEmpty()
        return when (type) {
            "add_task" -> {
                val title = obj.optString("title")?.trim().orEmpty()
                if (title.isEmpty()) null else AiActionCommand.AddTask(
                    title = title,
                    dueDate = obj.optString("due_date") ?: obj.optString("date"),
                )
            }

            "complete_task", "toggle_task" -> AiActionCommand.CompleteTask(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
                completed = obj.optBoolean("completed") ?: true,
            )

            "edit_task", "update_task", "rename_task", "reschedule_task" -> AiActionCommand.EditTask(
                id = obj.optInt("id"),
                targetTitle = obj.optString("target_title") ?: obj.optString("old_title"),
                newTitle = obj.optString("title") ?: obj.optString("new_title"),
                dueDate = obj.optString("due_date") ?: obj.optString("date"),
            )

            "delete_task" -> AiActionCommand.DeleteAction.DeleteTask(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            "set_water" -> AiActionCommand.SetWater(
                slots = obj.optInt("slots"),
                liters = obj.optFloat("liters"),
            )

            "add_water" -> AiActionCommand.AddWater(
                slots = obj.optInt("slots"),
                liters = obj.optFloat("liters"),
            )

            "add_deadline" -> {
                val title = obj.optString("title")?.trim().orEmpty()
                if (title.isEmpty()) null else AiActionCommand.AddDeadline(
                    title = title,
                    category = parseDeadlineCategory(obj.optString("category")) ?: DeadlineCategory.ASSIGNMENT,
                    courseCode = AcademicFormatters.sanitizeCourseTag(obj.optString("course_code")),
                    dueAt = obj.optString("due_at") ?: obj.optString("due_date") ?: obj.optString("date"),
                    alertDays = (obj.optInt("alert_days") ?: 3).coerceIn(1, 30),
                )
            }

            "edit_deadline", "update_deadline" -> AiActionCommand.EditDeadline(
                id = obj.optInt("id"),
                targetTitle = obj.optString("target_title") ?: obj.optString("old_title"),
                newTitle = obj.optString("title") ?: obj.optString("new_title"),
                category = parseDeadlineCategory(obj.optString("category")),
                courseCode = if (obj.containsKey("course_code")) {
                    AcademicFormatters.sanitizeCourseTag(obj.optString("course_code"))
                } else {
                    null
                },
                dueAt = obj.optString("due_at") ?: obj.optString("due_date") ?: obj.optString("date"),
                alertDays = obj.optInt("alert_days"),
            )

            "complete_deadline" -> AiActionCommand.CompleteDeadline(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
                completed = obj.optBoolean("completed") ?: true,
            )

            "delete_deadline" -> AiActionCommand.DeleteAction.DeleteDeadline(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            "add_course" -> {
                val title = obj.optString("title")?.trim().orEmpty()
                if (title.isEmpty()) null else AiActionCommand.AddCourse(
                    title = title,
                    source = obj.optString("source")?.trim()?.ifEmpty { "YouTube" } ?: "YouTube",
                    totalModules = (obj.optInt("total_modules") ?: 10).coerceIn(1, 999),
                    completedModules = (obj.optInt("completed_modules") ?: 0).coerceAtLeast(0),
                    hours = (obj.optDouble("hours") ?: 0.0).coerceAtLeast(0.0),
                )
            }

            "edit_course", "update_course" -> AiActionCommand.EditCourse(
                id = obj.optInt("id"),
                targetTitle = obj.optString("target_title") ?: obj.optString("old_title"),
                newTitle = obj.optString("title") ?: obj.optString("new_title"),
                source = obj.optString("source"),
                totalModules = obj.optInt("total_modules"),
                completedModules = obj.optInt("completed_modules"),
            )

            "update_course_progress", "increment_course_modules" -> AiActionCommand.UpdateCourseProgress(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
                completedModules = obj.optInt("completed_modules"),
                delta = obj.optInt("delta") ?: if (type == "increment_course_modules") 1 else null,
            )

            "graduate_course", "finish_course" -> AiActionCommand.GraduateCourse(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            "delete_course" -> AiActionCommand.DeleteAction.DeleteCourse(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            "create_split", "add_split" -> {
                val name = (obj.optString("name") ?: obj.optString("title"))?.trim().orEmpty()
                if (name.isEmpty()) null else AiActionCommand.CreateSplit(
                    name = name,
                    days = obj.optStringList("days"),
                )
            }

            "edit_split", "update_split", "rename_split", "assign_split_days" -> AiActionCommand.EditSplit(
                id = obj.optInt("id"),
                targetName = obj.optString("target_name") ?: obj.optString("old_name") ?: obj.optString("target_title"),
                newName = obj.optString("name") ?: obj.optString("new_name"),
                days = if (obj.containsKey("days")) obj.optStringList("days") else null,
            )

            "delete_split" -> AiActionCommand.DeleteAction.DeleteSplit(
                id = obj.optInt("id"),
                name = obj.optString("name") ?: obj.optString("title") ?: obj.optString("target_name"),
            )

            "add_exercise" -> {
                val name = (obj.optString("name") ?: obj.optString("title"))?.trim().orEmpty()
                if (name.isEmpty()) null else AiActionCommand.AddExercise(
                    splitId = obj.optInt("split_id"),
                    splitName = obj.optString("split_name") ?: obj.optString("split"),
                    name = name,
                    sets = (obj.optInt("sets") ?: 3).coerceIn(1, 12),
                    reps = (obj.optInt("reps") ?: 10).coerceIn(1, 100),
                    targetWeight = obj.optString("target_weight")?.trim()?.ifEmpty { "BW" } ?: "BW",
                )
            }

            "edit_exercise", "update_exercise" -> AiActionCommand.EditExercise(
                id = obj.optInt("id"),
                targetName = obj.optString("target_name") ?: obj.optString("old_name"),
                splitName = obj.optString("split_name") ?: obj.optString("split"),
                newName = obj.optString("name") ?: obj.optString("new_name"),
                sets = obj.optInt("sets"),
                reps = obj.optInt("reps"),
                targetWeight = obj.optString("target_weight"),
            )

            "log_exercise_sets", "complete_exercise" -> AiActionCommand.LogExerciseSets(
                id = obj.optInt("id"),
                name = obj.optString("name") ?: obj.optString("title") ?: obj.optString("target_name"),
                splitName = obj.optString("split_name") ?: obj.optString("split"),
                completedSets = obj.optInt("completed_sets"),
                completeAll = obj.optBoolean("complete_all") ?: (type == "complete_exercise"),
            )

            "reset_split_sets" -> AiActionCommand.ResetSplitSets(
                splitId = obj.optInt("split_id") ?: obj.optInt("id"),
                splitName = obj.optString("split_name") ?: obj.optString("name") ?: obj.optString("split"),
            )

            "delete_exercise" -> AiActionCommand.DeleteAction.DeleteExercise(
                id = obj.optInt("id"),
                name = obj.optString("name") ?: obj.optString("title") ?: obj.optString("target_name"),
                splitName = obj.optString("split_name") ?: obj.optString("split"),
            )

            "log_sleep" -> {
                val hours = obj.optFloat("hours")
                if (hours == null) null else AiActionCommand.LogSleep(
                    hours = hours.coerceIn(0f, 16f),
                    date = obj.optString("date"),
                )
            }

            "add_wishlist_item", "add_wishlist" -> {
                val title = obj.optString("title")?.trim().orEmpty()
                if (title.isEmpty()) null else AiActionCommand.AddWishlistItem(
                    title = title,
                    category = parseWishlistCategory(obj.optString("category")) ?: WishlistCategory.BOOK,
                    notes = obj.optString("notes")?.trim().orEmpty(),
                    linkUrl = obj.optString("link_url")?.trim().orEmpty(),
                )
            }

            "edit_wishlist_item", "edit_wishlist", "update_wishlist_item" -> AiActionCommand.EditWishlistItem(
                id = obj.optInt("id"),
                targetTitle = obj.optString("target_title") ?: obj.optString("old_title"),
                newTitle = obj.optString("title") ?: obj.optString("new_title"),
                category = parseWishlistCategory(obj.optString("category")),
                notes = obj.optString("notes"),
                linkUrl = obj.optString("link_url"),
            )

            "promote_wishlist_item", "promote_wishlist" -> AiActionCommand.PromoteWishlistItem(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
                totalModules = (obj.optInt("total_modules") ?: 10).coerceIn(1, 999),
                dueAt = obj.optString("due_at") ?: obj.optString("due_date"),
                alertDays = (obj.optInt("alert_days") ?: 3).coerceIn(1, 30),
            )

            "delete_wishlist_item", "delete_wishlist" -> AiActionCommand.DeleteAction.DeleteWishlistItem(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            "add_trophy", "log_milestone" -> {
                val title = obj.optString("title")?.trim().orEmpty()
                if (title.isEmpty()) null else AiActionCommand.AddTrophy(
                    title = title,
                    category = parseTrophyCategory(obj.optString("category")) ?: TrophyCategory.SKILL,
                    date = obj.optString("date"),
                    notes = obj.optString("notes")?.trim().orEmpty(),
                )
            }

            "edit_trophy", "update_trophy" -> AiActionCommand.EditTrophy(
                id = obj.optInt("id"),
                targetTitle = obj.optString("target_title") ?: obj.optString("old_title"),
                newTitle = obj.optString("title") ?: obj.optString("new_title"),
                category = parseTrophyCategory(obj.optString("category")),
                date = obj.optString("date"),
                notes = obj.optString("notes"),
            )

            "delete_trophy" -> AiActionCommand.DeleteAction.DeleteTrophy(
                id = obj.optInt("id"),
                title = obj.optString("title") ?: obj.optString("target_title"),
            )

            else -> null
        }
    }

    private fun parseDeadlineCategory(raw: String?): DeadlineCategory? {
        val clean = raw?.trim()?.uppercase(Locale.US)?.replace(' ', '_')?.replace('-', '_') ?: return null
        return when (clean) {
            "EXAM" -> DeadlineCategory.EXAM
            "ASSIGNMENT", "PROJECT", "HOMEWORK" -> DeadlineCategory.ASSIGNMENT
            "CERTIFIED_COURSE", "COURSE" -> DeadlineCategory.CERTIFIED_COURSE
            else -> null
        }
    }

    private fun parseWishlistCategory(raw: String?): WishlistCategory? {
        val clean = raw?.trim()?.uppercase(Locale.US)?.replace(' ', '_')?.replace('-', '_') ?: return null
        return when (clean) {
            "BOOK" -> WishlistCategory.BOOK
            "YOUTUBE_COURSE", "YOUTUBE", "COURSE", "VIDEO" -> WishlistCategory.YOUTUBE_COURSE
            "BUILD_PROJECT", "PROJECT", "BUILD" -> WishlistCategory.BUILD_PROJECT
            else -> null
        }
    }

    private fun parseTrophyCategory(raw: String?): TrophyCategory? {
        val clean = raw?.trim()?.uppercase(Locale.US)?.replace(' ', '_')?.replace('-', '_') ?: return null
        return when (clean) {
            "COURSE" -> TrophyCategory.COURSE
            "ACADEMIC_PROJECT", "PROJECT" -> TrophyCategory.ACADEMIC_PROJECT
            "PHYSIQUE", "FITNESS" -> TrophyCategory.PHYSIQUE
            "SKILL" -> TrophyCategory.SKILL
            else -> null
        }
    }

    private fun JsonObject.optString(key: String): String? {
        val elem = this[key] ?: return null
        val content = runCatching { elem.jsonPrimitive.contentOrNull }.getOrNull() ?: return null
        return content.takeIf { it != "null" && it.isNotBlank() }
    }

    private fun JsonObject.optInt(key: String): Int? {
        val raw = optString(key) ?: return null
        return raw.toIntOrNull() ?: raw.toDoubleOrNull()?.toInt()
    }

    private fun JsonObject.optFloat(key: String): Float? {
        val raw = optString(key) ?: return null
        return raw.toFloatOrNull()
    }

    private fun JsonObject.optDouble(key: String): Double? {
        val raw = optString(key) ?: return null
        return raw.toDoubleOrNull()
    }

    private fun JsonObject.optBoolean(key: String): Boolean? {
        val raw = optString(key)?.lowercase(Locale.US) ?: return null
        return when (raw) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
    }

    private fun JsonObject.optStringList(key: String): List<String> {
        val elem = this[key] ?: return emptyList()
        return when (elem) {
            is JsonArray -> elem.mapNotNull { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull()?.trim() }
                .filter { it.isNotEmpty() }
            else -> {
                val single = runCatching { elem.jsonPrimitive.contentOrNull }.getOrNull().orEmpty()
                single.split(',', ' ', '/').map { it.trim() }.filter { it.isNotEmpty() }
            }
        }
    }
}

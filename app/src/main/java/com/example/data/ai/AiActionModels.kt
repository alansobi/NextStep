package com.example.data.ai

import com.example.data.local.DeadlineCategory
import com.example.data.local.TrophyCategory
import com.example.data.local.WishlistCategory

const val ACTION_BLOCK_START = "<<<NEXTSTEP_ACTIONS>>>"
const val ACTION_BLOCK_END = "<<<END_NEXTSTEP_ACTIONS>>>"

enum class PendingDeleteStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
}

sealed interface AiActionCommand {
    // Today: Tasks
    data class AddTask(
        val title: String,
        val dueDate: String? = null,
    ) : AiActionCommand

    data class CompleteTask(
        val id: Int? = null,
        val title: String? = null,
        val completed: Boolean = true,
    ) : AiActionCommand

    data class EditTask(
        val id: Int? = null,
        val targetTitle: String? = null,
        val newTitle: String? = null,
        val dueDate: String? = null,
    ) : AiActionCommand

    // Today: Water
    data class SetWater(
        val slots: Int? = null,
        val liters: Float? = null,
    ) : AiActionCommand

    data class AddWater(
        val slots: Int? = null,
        val liters: Float? = null,
    ) : AiActionCommand

    // Academics: Deadlines
    data class AddDeadline(
        val title: String,
        val category: DeadlineCategory = DeadlineCategory.ASSIGNMENT,
        val courseCode: String = "",
        val dueAt: String? = null,
        val alertDays: Int = 3,
    ) : AiActionCommand

    data class EditDeadline(
        val id: Int? = null,
        val targetTitle: String? = null,
        val newTitle: String? = null,
        val category: DeadlineCategory? = null,
        val courseCode: String? = null,
        val dueAt: String? = null,
        val alertDays: Int? = null,
    ) : AiActionCommand

    data class CompleteDeadline(
        val id: Int? = null,
        val title: String? = null,
        val completed: Boolean = true,
    ) : AiActionCommand

    // Academics: Self-Paced Courses
    data class AddCourse(
        val title: String,
        val source: String = "YouTube",
        val totalModules: Int = 10,
        val completedModules: Int = 0,
        val hours: Double = 0.0,
    ) : AiActionCommand

    data class EditCourse(
        val id: Int? = null,
        val targetTitle: String? = null,
        val newTitle: String? = null,
        val source: String? = null,
        val totalModules: Int? = null,
        val completedModules: Int? = null,
    ) : AiActionCommand

    data class UpdateCourseProgress(
        val id: Int? = null,
        val title: String? = null,
        val completedModules: Int? = null,
        val delta: Int? = null,
    ) : AiActionCommand

    data class GraduateCourse(
        val id: Int? = null,
        val title: String? = null,
    ) : AiActionCommand

    // Fitness: Splits & Exercises
    data class CreateSplit(
        val name: String,
        val days: List<String> = emptyList(),
    ) : AiActionCommand

    data class EditSplit(
        val id: Int? = null,
        val targetName: String? = null,
        val newName: String? = null,
        val days: List<String>? = null,
    ) : AiActionCommand

    data class AddExercise(
        val splitId: Int? = null,
        val splitName: String? = null,
        val name: String,
        val sets: Int = 3,
        val reps: Int = 10,
        val targetWeight: String = "BW",
    ) : AiActionCommand

    data class EditExercise(
        val id: Int? = null,
        val targetName: String? = null,
        val splitName: String? = null,
        val newName: String? = null,
        val sets: Int? = null,
        val reps: Int? = null,
        val targetWeight: String? = null,
    ) : AiActionCommand

    data class LogExerciseSets(
        val id: Int? = null,
        val name: String? = null,
        val splitName: String? = null,
        val completedSets: Int? = null,
        val completeAll: Boolean = false,
    ) : AiActionCommand

    data class ResetSplitSets(
        val splitId: Int? = null,
        val splitName: String? = null,
    ) : AiActionCommand

    // Fitness: Sleep
    data class LogSleep(
        val hours: Float,
        val date: String? = null,
    ) : AiActionCommand

    // Vault & Goals: Wishlist
    data class AddWishlistItem(
        val title: String,
        val category: WishlistCategory = WishlistCategory.BOOK,
        val notes: String = "",
        val linkUrl: String = "",
    ) : AiActionCommand

    data class EditWishlistItem(
        val id: Int? = null,
        val targetTitle: String? = null,
        val newTitle: String? = null,
        val category: WishlistCategory? = null,
        val notes: String? = null,
        val linkUrl: String? = null,
    ) : AiActionCommand

    data class PromoteWishlistItem(
        val id: Int? = null,
        val title: String? = null,
        val totalModules: Int = 10,
        val dueAt: String? = null,
        val alertDays: Int = 3,
    ) : AiActionCommand

    // Vault & Goals: Trophies
    data class AddTrophy(
        val title: String,
        val category: TrophyCategory = TrophyCategory.SKILL,
        val date: String? = null,
        val notes: String = "",
    ) : AiActionCommand

    data class EditTrophy(
        val id: Int? = null,
        val targetTitle: String? = null,
        val newTitle: String? = null,
        val category: TrophyCategory? = null,
        val date: String? = null,
        val notes: String? = null,
    ) : AiActionCommand

    // Destructive actions (require explicit user confirmation)
    sealed interface DeleteAction : AiActionCommand {
        data class DeleteTask(
            val id: Int? = null,
            val title: String? = null,
        ) : DeleteAction

        data class DeleteDeadline(
            val id: Int? = null,
            val title: String? = null,
        ) : DeleteAction

        data class DeleteCourse(
            val id: Int? = null,
            val title: String? = null,
        ) : DeleteAction

        data class DeleteSplit(
            val id: Int? = null,
            val name: String? = null,
        ) : DeleteAction

        data class DeleteExercise(
            val id: Int? = null,
            val name: String? = null,
            val splitName: String? = null,
        ) : DeleteAction

        data class DeleteWishlistItem(
            val id: Int? = null,
            val title: String? = null,
        ) : DeleteAction

        data class DeleteTrophy(
            val id: Int? = null,
            val title: String? = null,
        ) : DeleteAction
    }
}

data class PendingDeleteAction(
    val action: AiActionCommand.DeleteAction,
    val resolvedId: Int,
    val displayLabel: String,
    val sectionLabel: String,
)

data class AiActionBatchResult(
    val appliedSummaries: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val pendingDeletes: List<PendingDeleteAction> = emptyList(),
)

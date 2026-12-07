package com.example.ui.vault

import com.example.data.local.TrophyCategory

data class TrophyUi(
    val id: Int,
    val title: String,
    val category: TrophyCategory,
    val completedAtEpochMs: Long,
    val completedDateLabel: String,
    val takeawayNotes: String,
    val isAutomated: Boolean,
)

data class AddMilestoneModalState(
    val isOpen: Boolean = false,
    val editingTrophyId: Int? = null,
    val title: String = "",
    val category: TrophyCategory = TrophyCategory.ACADEMIC_PROJECT,
    val completedAtEpochMs: Long = System.currentTimeMillis(),
    val takeawayNotes: String = "",
)

data class VaultGoalsUiState(
    val trophies: List<TrophyUi> = emptyList(),
    val addMilestoneModal: AddMilestoneModalState = AddMilestoneModalState(),
)

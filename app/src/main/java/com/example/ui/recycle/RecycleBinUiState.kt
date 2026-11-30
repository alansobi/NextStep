package com.example.ui.recycle

import com.example.data.local.RecycleItemType
import com.example.data.local.RecycleSourceSection

enum class RecycleFilter(val section: RecycleSourceSection?) {
    ALL(null),
    TODAY(RecycleSourceSection.TODAY),
    ACADEMICS(RecycleSourceSection.ACADEMICS),
    FITNESS(RecycleSourceSection.FITNESS),
    VAULT(RecycleSourceSection.VAULT),
}

data class RecycleBinItemUi(
    val id: Int,
    val itemType: RecycleItemType,
    val sourceSection: RecycleSourceSection,
    val title: String,
    val subtitle: String,
    val deletedAgoLabel: String,
    val expiresInLabel: String,
    val isExpiringSoon: Boolean,
    val isProtectedPhysique: Boolean,
)

data class RecycleBinUiState(
    val activeFilter: RecycleFilter = RecycleFilter.ALL,
    val items: List<RecycleBinItemUi> = emptyList(),
    val totalCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val isEmptyBinDialogOpen: Boolean = false,
)

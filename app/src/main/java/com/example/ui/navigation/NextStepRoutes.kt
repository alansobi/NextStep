package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.School
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object AcademicsRoute

@Serializable
data object FitnessRoute

@Serializable
data object VaultGoalsRoute

@Serializable
data object AiRoute

@Serializable
data object RecycleBinRoute

@Serializable
data object WishlistRoute

@Serializable
data object PrivacyPolicyRoute

enum class NextStepTab(
    val route: Any,
    @StringRes val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String,
) {
    TODAY(
        route = TodayRoute,
        labelRes = R.string.tab_today,
        activeIcon = Icons.Rounded.Bolt,
        inactiveIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_today",
    ),
    ACADEMICS(
        route = AcademicsRoute,
        labelRes = R.string.tab_academics,
        activeIcon = Icons.Rounded.School,
        inactiveIcon = Icons.Outlined.School,
        testTag = "nav_tab_academics",
    ),
    FITNESS(
        route = FitnessRoute,
        labelRes = R.string.tab_fitness,
        activeIcon = Icons.Rounded.FitnessCenter,
        inactiveIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_tab_fitness",
    ),
    VAULT_GOALS(
        route = VaultGoalsRoute,
        labelRes = R.string.tab_vault_short,
        activeIcon = Icons.Rounded.Layers,
        inactiveIcon = Icons.Outlined.Layers,
        testTag = "nav_tab_vault_goals",
    ),
    AI(
        route = AiRoute,
        labelRes = R.string.tab_ai,
        activeIcon = Icons.Rounded.AutoAwesome,
        inactiveIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_ai",
    ),
}

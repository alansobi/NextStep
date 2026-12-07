package com.example.ui.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.DeadlineUrgency
import kotlin.math.roundToInt

@Composable
fun AcademicsScreen(
    viewModel: AcademicsViewModel,
    contentPadding: PaddingValues,
    onOpenVault: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is AcademicFeedbackEvent.TrophyArchived -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_archived_trophy, event.title),
                        actionLabel = context.getString(R.string.action_view_vault),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenVault()
                    }
                }

                is AcademicFeedbackEvent.ItemMovedToBin -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.feedback_moved_to_bin, event.title),
                        actionLabel = context.getString(R.string.action_view_bin),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenRecycleBin()
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        val isTabletWidth = maxWidth >= 600.dp
        val columns = if (isTabletWidth) 2 else 1
        val horizontalPad = if (isTabletWidth) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tab_academics),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.testTag("academics_header_title"),
                )

                val addInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, BorderStrong, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = addInteraction,
                            indication = ripple(bounded = true, color = AccentIndigo),
                            onClick = viewModel::openAddModal,
                        )
                        .testTag("academics_add_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_academic_entry),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isTabletWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AcademicsSegmentedToggle(
                        selectedSegment = uiState.selectedSegment,
                        onSelectSegment = viewModel::selectSegment,
                        modifier = Modifier.weight(1f),
                    )
                    AcademicsSummaryStrip(
                        uiState = uiState,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                AcademicsSegmentedToggle(
                    selectedSegment = uiState.selectedSegment,
                    onSelectSegment = viewModel::selectSegment,
                    modifier = Modifier.padding(horizontal = horizontalPad),
                )
                Spacer(modifier = Modifier.height(10.dp))
                AcademicsSummaryStrip(
                    uiState = uiState,
                    modifier = Modifier.padding(horizontal = horizontalPad),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = uiState.selectedSegment,
                transitionSpec = {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
                },
                modifier = Modifier.weight(1f),
                label = "academics_segment_content",
            ) { segment ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        bottom = 20.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (segment == AcademicsSegment.STRICT_DEADLINES) {
                        if (uiState.deadlines.isNotEmpty()) {
                            item(
                                key = "deadline_filter_bar",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                DeadlineFilterBar(
                                    selectedFilter = uiState.deadlineFilter,
                                    totalCount = uiState.deadlines.size,
                                    activeCount = uiState.deadlines.count { !it.isCompleted },
                                    doneCount = uiState.deadlines.count { it.isCompleted },
                                    onSelectFilter = viewModel::selectDeadlineFilter,
                                )
                            }
                        }

                        val displayedDeadlines = uiState.filteredDeadlines
                        if (displayedDeadlines.isEmpty()) {
                            item(
                                key = "empty_deadlines",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                val emptyRes = when {
                                    uiState.deadlines.isEmpty() -> R.string.empty_deadlines_message
                                    uiState.deadlineFilter == DeadlineFilter.DONE -> R.string.empty_deadlines_done_message
                                    uiState.deadlineFilter == DeadlineFilter.ACTIVE -> R.string.empty_deadlines_active_message
                                    else -> R.string.empty_deadlines_message
                                }
                                AcademicsEmptyCard(
                                    message = stringResource(emptyRes),
                                )
                            }
                        } else {
                            items(
                                items = displayedDeadlines,
                                key = { "deadline_${it.id}" },
                            ) { deadline ->
                                StrictDeadlineCard(
                                    item = deadline,
                                    onToggleComplete = {
                                        viewModel.toggleDeadlineCompleted(
                                            deadlineId = deadline.id,
                                            currentlyCompleted = deadline.isCompleted,
                                        )
                                    },
                                    onLongClick = { viewModel.openEditDeadlineModal(deadline) },
                                    onDelete = { viewModel.deleteDeadline(deadline.id) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    } else {
                        if (uiState.courses.isEmpty()) {
                            item(
                                key = "empty_courses",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                AcademicsEmptyCard(
                                    message = stringResource(R.string.empty_courses_message),
                                )
                            }
                        } else {
                            items(
                                items = uiState.courses,
                                key = { "course_${it.id}" },
                            ) { course ->
                                SelfPacedCourseCard(
                                    course = course,
                                    onIncrementModule = { viewModel.incrementCourseModule(course.id) },
                                    onDecrementModule = { viewModel.decrementCourseModule(course.id) },
                                    onGraduate = { viewModel.graduateCourse(course.id) },
                                    onLongClick = { viewModel.openEditCourseModal(course) },
                                    onDelete = { viewModel.deleteCourse(course.id) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = horizontalPad, vertical = 12.dp),
        ) { data ->
            Snackbar(
                containerColor = ElevatedSurface,
                contentColor = TextPrimary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, BorderStrong, RoundedCornerShape(10.dp)),
                action = {
                    data.visuals.actionLabel?.let { actionLabel ->
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentIndigoLight,
                            )
                        }
                    }
                },
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                )
            }
        }
    }

    if (uiState.addModal.isOpen) {
        AddAcademicEntrySheet(
            activeSegment = uiState.selectedSegment,
            modalState = uiState.addModal,
            onDismiss = viewModel::closeAddModal,
            onDeadlineTitleChange = viewModel::updateDeadlineTitle,
            onDeadlineCourseCodeChange = viewModel::updateDeadlineCourseCode,
            onDeadlineCategoryChange = viewModel::updateDeadlineCategory,
            onQuickOffsetHours = viewModel::applyQuickDueOffsetHours,
            onDateSelected = viewModel::updateDeadlineDateMillis,
            onTimeSelected = viewModel::updateDeadlineTime,
            onLeadDaysChange = viewModel::updateDeadlineLeadDays,
            onCourseTitleChange = viewModel::updateCourseTitle,
            onCourseSourceChange = viewModel::updateCourseSource,
            onCourseTotalModulesChange = viewModel::updateCourseTotalModules,
            onCourseCompletedModulesChange = viewModel::updateCourseCompletedModules,
            onCourseHoursLoggedChange = viewModel::updateCourseHoursLogged,
            onSubmit = viewModel::submitAddEntry,
        )
    }
}

@Composable
private fun AcademicsSummaryStrip(
    uiState: AcademicsUiState,
    modifier: Modifier = Modifier,
) {
    val noneText = stringResource(R.string.academics_stat_none)

    val stripBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF17171D), ElevatedSurface),
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBrush)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (uiState.selectedSegment == AcademicsSegment.STRICT_DEADLINES) {
            val totalCount = uiState.deadlines.size
            val doneCount = uiState.deadlines.count { it.isCompleted }
            val activeItems = uiState.deadlines.filter { !it.isCompleted }
            val alertCount = activeItems.count { it.urgency == DeadlineUrgency.CRITICAL_WARNING }
            val nextLabel = activeItems.firstOrNull()?.countdownLabel ?: noneText
            val nextColor = when (activeItems.firstOrNull()?.urgency) {
                DeadlineUrgency.CRITICAL_WARNING -> AccentRose
                DeadlineUrgency.UPCOMING_SOON -> AccentAmber
                DeadlineUrgency.STANDARD -> AccentIndigoLight
                null -> TextTertiary
            }
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_total),
                value = totalCount.toString(),
                valueColor = TextPrimary,
            )
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_done),
                value = doneCount.toString(),
                valueColor = AccentEmerald,
            )
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_alerts),
                value = alertCount.toString(),
                valueColor = if (alertCount > 0) AccentRose else AccentEmerald,
            )
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_next),
                value = nextLabel,
                valueColor = nextColor,
            )
        } else {
            val activeCourses = uiState.courses.size
            val avgProgress = if (uiState.courses.isNotEmpty()) {
                (uiState.courses.map { it.progressFraction }.average() * 100.0).roundToInt()
            } else {
                0
            }
            val anyRunning = uiState.courses.any { it.isStudyTimerRunning }
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_courses),
                value = activeCourses.toString(),
                valueColor = AccentSky,
            )
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_avg),
                value = "$avgProgress%",
                valueColor = if (avgProgress >= 100) AccentEmerald else AccentIndigoLight,
            )
            SummaryStatPill(
                label = stringResource(R.string.academics_stat_logged),
                value = uiState.courses.firstOrNull()?.hoursLoggedLabel ?: noneText,
                valueColor = if (anyRunning) AccentEmerald else AccentAmber,
            )
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TabularMetricTextStyle.copy(fontSize = 13.sp),
            color = valueColor,
        )
    }
}

@Composable
private fun AcademicsSegmentedToggle(
    selectedSegment: AcademicsSegment,
    onSelectSegment: (AcademicsSegment) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SegmentTabItem(
            label = stringResource(R.string.academics_segment_deadlines),
            selected = selectedSegment == AcademicsSegment.STRICT_DEADLINES,
            onClick = { onSelectSegment(AcademicsSegment.STRICT_DEADLINES) },
            modifier = Modifier
                .weight(1f)
                .testTag("segment_strict_deadlines"),
        )
        SegmentTabItem(
            label = stringResource(R.string.academics_segment_velocity),
            selected = selectedSegment == AcademicsSegment.SELF_PACED_VELOCITY,
            onClick = { onSelectSegment(AcademicsSegment.SELF_PACED_VELOCITY) },
            modifier = Modifier
                .weight(1f)
                .testTag("segment_self_paced_velocity"),
        )
    }
}

@Composable
private fun SegmentTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) SubtleSurface else ObsidianBackground.copy(alpha = 0f),
        label = "segment_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) TextPrimary else TextSecondary,
        label = "segment_text",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    AccentIndigoMuted,
                                    SubtleSurface.copy(alpha = 0.85f),
                                ),
                            ),
                        )
                        .border(1.dp, AccentIndigo.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun AcademicsEmptyCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DeadlineFilterBar(
    selectedFilter: DeadlineFilter,
    totalCount: Int,
    activeCount: Int,
    doneCount: Int,
    onSelectFilter: (DeadlineFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deadline_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DeadlineFilterChip(
            label = "${stringResource(R.string.deadline_filter_all)} ($totalCount)",
            selected = selectedFilter == DeadlineFilter.ALL,
            onClick = { onSelectFilter(DeadlineFilter.ALL) },
            modifier = Modifier
                .weight(1f)
                .testTag("deadline_filter_all"),
        )
        DeadlineFilterChip(
            label = "${stringResource(R.string.deadline_filter_active)} ($activeCount)",
            selected = selectedFilter == DeadlineFilter.ACTIVE,
            onClick = { onSelectFilter(DeadlineFilter.ACTIVE) },
            modifier = Modifier
                .weight(1f)
                .testTag("deadline_filter_active"),
        )
        DeadlineFilterChip(
            label = "${stringResource(R.string.deadline_filter_done)} ($doneCount)",
            selected = selectedFilter == DeadlineFilter.DONE,
            onClick = { onSelectFilter(DeadlineFilter.DONE) },
            modifier = Modifier
                .weight(1f)
                .testTag("deadline_filter_done"),
        )
    }
}

@Composable
private fun DeadlineFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) AccentIndigoMuted else ElevatedSurface
    val borderColor = if (selected) AccentIndigo.copy(alpha = 0.7f) else BorderHairline
    val textColor = if (selected) AccentIndigoLight else TextSecondary
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = AccentIndigo),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}

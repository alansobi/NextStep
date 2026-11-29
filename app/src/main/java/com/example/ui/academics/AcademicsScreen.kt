package com.example.ui.academics

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AcademicsScreen(
    viewModel: AcademicsViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tab_academics),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.testTag("academics_header_title"),
            )

            Button(
                onClick = viewModel::openAddModal,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentIndigo,
                    contentColor = TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("academics_add_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_academic_entry),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.academics_add_entry),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AcademicsSegmentedToggle(
            selectedSegment = uiState.selectedSegment,
            onSelectSegment = viewModel::selectSegment,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.selectedSegment == AcademicsSegment.STRICT_DEADLINES) {
                if (uiState.deadlines.isEmpty()) {
                    item(key = "empty_deadlines") {
                        AcademicsEmptyCard(
                            message = stringResource(R.string.empty_deadlines_message),
                        )
                    }
                } else {
                    items(
                        items = uiState.deadlines,
                        key = { "deadline_${it.id}" },
                    ) { deadline ->
                        StrictDeadlineCard(
                            item = deadline,
                            onComplete = { viewModel.completeDeadline(deadline.id) },
                        )
                    }
                }
            } else {
                if (uiState.courses.isEmpty()) {
                    item(key = "empty_courses") {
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
                            onToggleStudyTimer = { viewModel.toggleCourseStudyTimer(course.id) },
                            onGraduate = { viewModel.graduateCourse(course.id) },
                        )
                    }
                }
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
                    Modifier.border(1.dp, AccentIndigo.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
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

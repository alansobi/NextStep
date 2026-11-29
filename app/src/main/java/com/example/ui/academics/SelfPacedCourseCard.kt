package com.example.ui.academics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberMuted
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldMuted
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentIndigoMuted
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseMuted
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyMuted
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletMuted
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TabularMetricTextStyle
import com.example.ui.theme.TabularMicroTextStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun SelfPacedCourseCard(
    course: SelfPacedCourseUi,
    onIncrementModule: () -> Unit,
    onDecrementModule: () -> Unit,
    onToggleStudyTimer: () -> Unit,
    onGraduate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val metallicBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF17171D), ElevatedSurface, Color(0xFF101014)),
        )
    }
    val (sourceColor, sourceBg) = when (course.source.lowercase()) {
        "youtube" -> AccentRose to AccentRoseMuted
        "coursera" -> AccentSky to AccentSkyMuted
        "docs" -> AccentEmerald to AccentEmeraldMuted
        "udemy" -> AccentViolet to AccentVioletMuted
        "book" -> AccentAmber to AccentAmberMuted
        else -> AccentIndigoLight to AccentIndigoMuted
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            course.isStudyTimerRunning -> AccentIndigo.copy(alpha = 0.7f)
            course.isReadyToGraduate -> AccentEmerald.copy(alpha = 0.65f)
            else -> BorderHairline
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "course_card_border",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = course.progressFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "course_progress",
    )

    val progressBrush = if (course.isReadyToGraduate) {
        Brush.horizontalGradient(listOf(AccentEmerald, AccentSky))
    } else {
        Brush.horizontalGradient(listOf(AccentIndigo, AccentSky))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(metallicBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            sourceColor.copy(alpha = 0.12f),
                            sourceColor.copy(alpha = 0f),
                        ),
                        center = Offset(32.dp.toPx(), 24.dp.toPx()),
                        radius = 120.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, borderColor, cardShape)
            .padding(14.dp)
            .testTag("course_card_${course.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(sourceBg)
                        .border(1.dp, sourceColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(sourceColor),
                    )
                    Text(
                        text = course.source,
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = sourceColor,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = course.ratioLabel,
                        style = TabularMetricTextStyle,
                        color = if (course.isReadyToGraduate) AccentEmerald else AccentSky,
                        modifier = Modifier.testTag("course_ratio_${course.id}"),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.course_hours_logged, course.hoursLoggedLabel),
                        style = TabularMicroTextStyle.copy(fontSize = 10.sp),
                        color = TextSecondary,
                        modifier = Modifier.testTag("course_hours_${course.id}"),
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_course_${course.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_delete_course),
                        tint = TextTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(BorderHairline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedProgress)
                    .fillMaxHeight()
                    .background(progressBrush),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (course.completedModules > 0) {
                OutlinedButton(
                    onClick = onDecrementModule,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = TextSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("decrement_module_${course.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.course_decrement_minus_one),
                        style = TabularMetricTextStyle,
                    )
                }
            }

            OutlinedButton(
                onClick = onIncrementModule,
                enabled = course.completedModules < course.totalModules,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(
                    1.dp,
                    if (course.completedModules < course.totalModules) AccentIndigo.copy(alpha = 0.6f) else BorderHairline,
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentIndigoMuted,
                    contentColor = AccentIndigoLight,
                    disabledContainerColor = ObsidianBackground,
                    disabledContentColor = TextTertiary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("increment_module_${course.id}"),
            ) {
                Text(
                    text = stringResource(R.string.course_increment_plus_one),
                    style = TabularMetricTextStyle,
                )
            }

            OutlinedButton(
                onClick = onToggleStudyTimer,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(
                    1.dp,
                    if (course.isStudyTimerRunning) AccentIndigo else AccentSky.copy(alpha = 0.35f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (course.isStudyTimerRunning) AccentIndigoMuted else ObsidianBackground,
                    contentColor = if (course.isStudyTimerRunning) TextPrimary else AccentSky,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("study_timer_${course.id}"),
            ) {
                if (course.isStudyTimerRunning) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AccentEmerald),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = course.activeSessionLabel,
                        style = TabularMicroTextStyle,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.course_study_start),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            if (!course.isReadyToGraduate) {
                OutlinedButton(
                    onClick = onGraduate,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground,
                        contentColor = AccentEmerald,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("graduate_course_${course.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.course_graduate_manual),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        if (course.isReadyToGraduate) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onGraduate,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentEmerald,
                    contentColor = ObsidianBackground,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("graduate_course_${course.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.course_graduate_trophy),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

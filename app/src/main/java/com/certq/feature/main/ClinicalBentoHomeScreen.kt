package com.certq.feature.main

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.certq.core.domain.model.DoctorNameFormatter
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.certq.R
import com.certq.core.data.repository.ActiveDoctorState
import com.certq.core.data.repository.ActiveInstituteState
import com.certq.core.data.repository.CertificateDraftSummary
import com.certq.core.data.repository.IssuedCertificateSummary
import com.certq.core.data.repository.SetupSummaryState
import com.certq.core.designsystem.component.CertQGhostButton
import com.certq.core.designsystem.component.CertQPrimaryButton
import com.certq.core.designsystem.component.CertQStatusBadge
import com.certq.core.designsystem.component.CertQWordmark
import com.certq.core.designsystem.component.StatusBadgeTone
import com.certq.core.designsystem.theme.CertQColors
import com.certq.core.designsystem.theme.CertQElevation
import com.certq.core.designsystem.theme.CertQSpacing
import com.certq.core.designsystem.theme.CertQTheme
import com.certq.core.designsystem.theme.rememberReducedMotionEnabled
import com.certq.core.domain.model.CertificateLifecycleStatus
import com.certq.core.pdf.InstituteMediaAssetManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DashboardActivityPeriod(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
}

private val BentoCardColor = CertQColors.DarkSurface
private val BentoElevatedColor = CertQColors.DarkSurfaceVariant
private val BentoBorderColor = Color(0xFF263746)
private val EmeraldStart = Color(0xFF10B981)
private val EmeraldEnd = Color(0xFF059669)
private val BlueStart = Color(0xFF38BDF8)
private val BlueEnd = Color(0xFF0284C7)
private val RecentDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

@Composable
fun HomeScreen(
    setupState: SetupSummaryState,
    activeInstituteState: ActiveInstituteState?,
    activeDoctorState: ActiveDoctorState?,
    issuedHistory: List<IssuedCertificateSummary>,
    drafts: List<CertificateDraftSummary>,
    activePatientsCount: Int,
    onResumeSetup: () -> Unit,
    onManageInstitutes: () -> Unit,
    onManageDoctors: () -> Unit,
    onOpenPatientRegistration: () -> Unit,
    onOpenNewCertificate: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCertificateDetail: (Long) -> Unit,
    onOpenDrafts: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotionEnabled()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val animateAmbient = isResumed && !reducedMotion

    var selectedPeriod by rememberSaveable { mutableStateOf(DashboardActivityPeriod.TODAY) }
    var periodMenuExpanded by remember { mutableStateOf(false) }

    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember(issuedHistory.size) { LocalDate.now(zoneId) }
    val validIssued = remember(issuedHistory) {
        issuedHistory.filter { it.status == CertificateLifecycleStatus.ISSUED }
    }
    val periodIssuedCount = remember(validIssued, selectedPeriod, today) {
        validIssued.count { item ->
            val issueDate = Instant.ofEpochMilli(item.issuedAt).atZone(zoneId).toLocalDate()
            when (selectedPeriod) {
                DashboardActivityPeriod.TODAY -> issueDate == today
                DashboardActivityPeriod.THIS_WEEK -> !issueDate.isBefore(today.minusDays(6)) && !issueDate.isAfter(today)
                DashboardActivityPeriod.THIS_MONTH -> issueDate.year == today.year && issueDate.month == today.month
                DashboardActivityPeriod.THIS_YEAR -> issueDate.year == today.year
            }
        }
    }
    val recentIssued = remember(issuedHistory) {
        issuedHistory.sortedByDescending { it.issuedAt }.take(5)
    }

    val activeInstituteLogo: Bitmap? = remember(activeInstituteState) {
        val logoPath = (activeInstituteState as? ActiveInstituteState.Active)?.institute?.logoPath
        InstituteMediaAssetManager.decodeThumbnail(context, logoPath, maxDim = 128)
    }

    // Restrained entrance choreography (header -> hero -> actions -> stats)
    val headerAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val headerOffset = remember { Animatable(if (reducedMotion) 0f else 14f) }
    val heroAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val heroOffset = remember { Animatable(if (reducedMotion) 0f else 18f) }
    val actionsAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val actionsOffset = remember { Animatable(if (reducedMotion) 0f else 16f) }
    val statsAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            headerAlpha.snapTo(1f)
            headerOffset.snapTo(0f)
            heroAlpha.snapTo(1f)
            heroOffset.snapTo(0f)
            actionsAlpha.snapTo(1f)
            actionsOffset.snapTo(0f)
            statsAlpha.snapTo(1f)
        } else {
            launch { headerAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
            launch { headerOffset.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
            delay(45L)
            launch { heroAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch { heroOffset.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
            delay(45L)
            launch { actionsAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch { actionsOffset.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
            delay(45L)
            launch { statsAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = CertQSpacing.screenHorizontalMargin,
            end = CertQSpacing.screenHorizontalMargin,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Compact Animated CertQ Header + Live ECG Waveform (duplicate context strip removed)
        item(key = "header") {
            DashboardHeaderSection(
                animateAmbient = animateAmbient,
                modifier = Modifier.graphicsLayer {
                    alpha = headerAlpha.value
                    translationY = headerOffset.value
                },
            )
        }

        if (!setupState.isReadyToIssue) {
            item(key = "setup_banner") {
                SetupRequiredBanner(onResumeSetup = onResumeSetup)
            }
        }

        // 2. Hero Bento Tile — Active Institute & Practitioner (immediately below header)
        item(key = "active_practice") {
            ActivePracticeHeroTile(
                activeInstituteState = activeInstituteState,
                activeDoctorState = activeDoctorState,
                instituteLogo = activeInstituteLogo,
                animateAmbient = animateAmbient,
                reducedMotion = reducedMotion,
                onSwitchInstitute = onManageInstitutes,
                onSelectDoctor = onManageDoctors,
                modifier = Modifier.graphicsLayer {
                    alpha = heroAlpha.value
                    translationY = heroOffset.value
                },
            )
        }

        // 3. Primary Quick Actions — Coordinated Green & Blue Gradient Bento Grid
        item(key = "primary_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = actionsAlpha.value
                        translationY = actionsOffset.value
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrimaryGradientBentoTile(
                    icon = Icons.Rounded.PersonAdd,
                    title = "New Patient",
                    subtitle = "Register a patient",
                    gradientStart = EmeraldStart,
                    gradientEnd = EmeraldEnd,
                    subtitleColor = Color(0xFFE6FFF5),
                    animateAmbient = animateAmbient,
                    shimmerDelayMs = 0,
                    reducedMotion = reducedMotion,
                    onClick = onOpenPatientRegistration,
                    modifier = Modifier.weight(1f),
                )
                PrimaryGradientBentoTile(
                    icon = Icons.AutoMirrored.Rounded.NoteAdd,
                    title = "New Certificate",
                    subtitle = "Create a medical certificate",
                    gradientStart = BlueStart,
                    gradientEnd = BlueEnd,
                    subtitleColor = Color(0xFFE0F7FF),
                    animateAmbient = animateAmbient,
                    shimmerDelayMs = 1100,
                    reducedMotion = reducedMotion,
                    onClick = onOpenNewCertificate,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 4. Practice Activity Statistics
        item(key = "activity_stats") {
            ActivityStatisticsSection(
                selectedPeriod = selectedPeriod,
                periodMenuExpanded = periodMenuExpanded,
                onTogglePeriodMenu = { periodMenuExpanded = !periodMenuExpanded },
                onDismissPeriodMenu = { periodMenuExpanded = false },
                onSelectPeriod = {
                    selectedPeriod = it
                    periodMenuExpanded = false
                },
                periodIssuedCount = periodIssuedCount,
                totalIssuedCount = validIssued.size,
                pendingDraftsCount = drafts.size,
                totalPatientsCount = activePatientsCount,
                reducedMotion = reducedMotion,
                onOpenDrafts = onOpenDrafts,
                onOpenHistory = onOpenHistory,
                modifier = Modifier.graphicsLayer { alpha = statsAlpha.value },
            )
        }

        // 5. Recently Issued Certificates (up to 5 + View All)
        item(key = "recently_issued") {
            RecentlyIssuedSection(
                recentIssued = recentIssued,
                zoneId = zoneId,
                reducedMotion = reducedMotion,
                onViewAll = onOpenHistory,
                onOpenCertificateDetail = onOpenCertificateDetail,
                onOpenNewCertificate = onOpenNewCertificate,
            )
        }
    }
}

@Composable
private fun DashboardHeaderSection(
    animateAmbient: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CertQWordmark(style = MaterialTheme.typography.headlineMedium)
            LiveEcgWaveformBadge(animateAmbient = animateAmbient)
        }
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = CertQColors.DarkMutedText,
        )
    }
}

@Composable
private fun LiveEcgWaveformBadge(
    animateAmbient: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase = if (!animateAmbient) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "ecgWave")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ecgPhase",
        )
        animatedPhase
    }

    Box(
        modifier = modifier
            .height(22.dp)
            .width(64.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(CertQColors.DarkPrimaryContainer.copy(alpha = 0.65f))
            .border(0.8.dp, CertQColors.DarkInteractiveAccent.copy(alpha = 0.30f), RoundedCornerShape(11.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val mid = h * 0.54f
            val path = Path().apply {
                moveTo(0f, mid)
                lineTo(w * 0.22f, mid)
                lineTo(w * 0.30f, mid - h * 0.16f)
                lineTo(w * 0.38f, mid + h * 0.14f)
                lineTo(w * 0.48f, mid - h * 0.44f)
                lineTo(w * 0.58f, mid + h * 0.32f)
                lineTo(w * 0.66f, mid)
                lineTo(w * 0.78f, mid - h * 0.12f)
                lineTo(w * 0.86f, mid)
                lineTo(w, mid)
            }
            drawPath(
                path = path,
                color = CertQColors.DarkInteractiveAccent.copy(alpha = 0.40f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            if (animateAmbient) {
                val sweepX = phase * w
                drawCircle(
                    color = CertQColors.DarkInteractiveAccent,
                    radius = 2.2.dp.toPx(),
                    center = Offset(sweepX, mid),
                )
            }
        }
    }
}

@Composable
private fun ActivePracticeHeroTile(
    activeInstituteState: ActiveInstituteState?,
    activeDoctorState: ActiveDoctorState?,
    instituteLogo: Bitmap?,
    animateAmbient: Boolean,
    reducedMotion: Boolean,
    onSwitchInstitute: () -> Unit,
    onSelectDoctor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = CertQTheme.colors
    val isReady = activeInstituteState is ActiveInstituteState.Active &&
        activeDoctorState is ActiveDoctorState.Active

    // Subtle logo entrance scale
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    LaunchedEffect(instituteLogo, reducedMotion) {
        if (reducedMotion) {
            logoScale.snapTo(1f)
        } else {
            logoScale.snapTo(0.90f)
            logoScale.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 360f))
        }
    }

    // Restrained green breathing dot when ready & resumed
    val readyDotAlpha = if (isReady && animateAmbient) {
        val transition = rememberInfiniteTransition(label = "readyBreath")
        val alpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "readyDotAlpha",
        )
        alpha
    } else {
        1f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = BentoCardColor,
        shadowElevation = CertQElevation.subtle,
        border = BorderStroke(1.dp, BentoBorderColor),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        },
                    ) {
                        if (instituteLogo != null) {
                            Image(
                                bitmap = instituteLogo.asImageBitmap(),
                                contentDescription = "Institute logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CertQColors.DarkPrimaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalHospital,
                                    contentDescription = null,
                                    tint = CertQColors.DarkInteractiveAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelLarge,
                            color = CertQColors.DarkInteractiveAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Institute & Practitioner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CertQColors.DarkOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isReady) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { alpha = readyDotAlpha }
                                .clip(CircleShape)
                                .background(EmeraldStart),
                        )
                    }
                    CertQStatusBadge(
                        label = if (isReady) "Ready" else "Action Needed",
                        tone = if (isReady) StatusBadgeTone.ENABLED else StatusBadgeTone.DISABLED,
                    )
                }
            }

            HorizontalDivider(color = BentoBorderColor.copy(alpha = 0.75f))

            AnimatedContent(
                targetState = Pair(activeInstituteState, activeDoctorState),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 8 }) togetherWith
                            fadeOut(tween(140))
                    }
                },
                label = "activePracticeContent",
            ) { (instState, docState) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (instState) {
                        is ActiveInstituteState.Active -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = instState.institute.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CertQColors.DarkOnSurface,
                                )
                                val addressSummary = instState.institute.address.ifBlank { "Address not configured" }
                                Text(
                                    text = "$addressSummary · ${instState.departments.size} department(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CertQColors.DarkMutedText,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BentoElevatedColor.copy(alpha = 0.65f),
                                border = BorderStroke(0.8.dp, BentoBorderColor),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    when (docState) {
                                        is ActiveDoctorState.Active -> {
                                            Text(
                                                text = "${DoctorNameFormatter.formatDisplayName(docState.doctor.fullName)} · ${docState.doctor.qualification}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CertQColors.DarkOnSurface,
                                            )
                                            val subLine = buildList {
                                                docState.doctor.specialization?.takeIf { it.isNotBlank() }?.let(::add)
                                                docState.department?.name?.takeIf { it.isNotBlank() }?.let { add("Dept: $it") }
                                            }.joinToString(" · ")
                                            if (subLine.isNotEmpty()) {
                                                Text(
                                                    text = subLine,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CertQColors.DarkMutedText,
                                                )
                                            }
                                        }
                                        is ActiveDoctorState.Unavailable -> {
                                            Text(
                                                text = docState.reason,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ext.onWarningSurface,
                                            )
                                        }
                                        ActiveDoctorState.NoneSelected -> {
                                            Text(
                                                text = "No active doctor selected for this institute.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CertQColors.DarkMutedText,
                                            )
                                        }
                                        ActiveDoctorState.NoDoctors, null -> {
                                            Text(
                                                text = "No doctors registered yet.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CertQColors.DarkMutedText,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CompactActionChip(
                                    icon = Icons.Rounded.SwapHoriz,
                                    label = "Switch Institute",
                                    reducedMotion = reducedMotion,
                                    onClick = onSwitchInstitute,
                                    modifier = Modifier.weight(1f),
                                )
                                CompactActionChip(
                                    icon = Icons.Rounded.Badge,
                                    label = "Select Doctor",
                                    reducedMotion = reducedMotion,
                                    onClick = onSelectDoctor,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        is ActiveInstituteState.Unavailable -> {
                            Text(
                                text = "Previously selected institute is archived or unavailable. Switch to an active institute.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.onWarningSurface,
                            )
                            CompactActionChip(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Switch Institute",
                                reducedMotion = reducedMotion,
                                onClick = onSwitchInstitute,
                            )
                        }

                        ActiveInstituteState.NoneSelected -> {
                            Text(
                                text = "No active institute selected.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CertQColors.DarkMutedText,
                            )
                            CompactActionChip(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Select Institute",
                                reducedMotion = reducedMotion,
                                onClick = onSwitchInstitute,
                            )
                        }

                        ActiveInstituteState.NoInstitutes, null -> {
                            Text(
                                text = "No institutes configured yet. Add an institute to start issuing certificates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CertQColors.DarkMutedText,
                            )
                            CompactActionChip(
                                icon = Icons.Rounded.LocalHospital,
                                label = "Add Institute",
                                reducedMotion = reducedMotion,
                                onClick = onSwitchInstitute,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactActionChip(
    icon: ImageVector,
    label: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "chipScale",
    )
    val bg by animateColorAsState(
        targetValue = if (pressed) CertQColors.DarkPrimaryContainer else BentoElevatedColor,
        animationSpec = tween(160),
        label = "chipBg",
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (pressed) CertQColors.DarkInteractiveAccent.copy(alpha = 0.45f) else BentoBorderColor,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CertQColors.DarkInteractiveAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = CertQColors.DarkOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrimaryGradientBentoTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    gradientStart: Color,
    gradientEnd: Color,
    subtitleColor: Color,
    animateAmbient: Boolean,
    shimmerDelayMs: Int,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "primaryTileScale",
    )
    val highlightAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.16f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "primaryTileHighlight",
    )

    // Slow, low-amplitude gradient sheen only while Home is resumed & reduced-motion is off
    val shimmerProgress = if (animateAmbient) {
        val transition = rememberInfiniteTransition(label = "cardShimmer_$title")
        val p by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, delayMillis = shimmerDelayMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmerX",
        )
        p
    } else {
        -1f
    }

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 116.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = gradientStart.copy(alpha = 0.20f),
                spotColor = gradientEnd.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(Brush.linearGradient(colors = listOf(gradientStart, gradientEnd)))
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                contentDescription = "$title, $subtitle"
            },
    ) {
        if (shimmerProgress in -0.35f..1.35f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val x = size.width * shimmerProgress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.11f),
                            Color.Transparent,
                        ),
                        start = Offset(x - size.width * 0.35f, 0f),
                        end = Offset(x + size.width * 0.35f, size.height),
                    ),
                )
            }
        }

        if (highlightAlpha > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.White.copy(alpha = highlightAlpha)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CertQColors.DarkOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ActivityStatisticsSection(
    selectedPeriod: DashboardActivityPeriod,
    periodMenuExpanded: Boolean,
    onTogglePeriodMenu: () -> Unit,
    onDismissPeriodMenu: () -> Unit,
    onSelectPeriod: (DashboardActivityPeriod) -> Unit,
    periodIssuedCount: Int,
    totalIssuedCount: Int,
    pendingDraftsCount: Int,
    totalPatientsCount: Int,
    reducedMotion: Boolean,
    onOpenDrafts: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Practice Activity",
                style = MaterialTheme.typography.titleLarge,
                color = CertQColors.DarkOnSurface,
            )
            Box {
                val periodBg by animateColorAsState(
                    targetValue = if (periodMenuExpanded) CertQColors.DarkPrimaryContainer else BentoElevatedColor,
                    animationSpec = tween(160),
                    label = "periodPillBg",
                )
                Surface(
                    onClick = onTogglePeriodMenu,
                    shape = RoundedCornerShape(16.dp),
                    color = periodBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (periodMenuExpanded) CertQColors.DarkInteractiveAccent.copy(alpha = 0.5f) else BentoBorderColor,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = selectedPeriod.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = CertQColors.DarkInteractiveAccent,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Select activity period",
                            tint = CertQColors.DarkInteractiveAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = periodMenuExpanded,
                    onDismissRequest = onDismissPeriodMenu,
                ) {
                    DashboardActivityPeriod.entries.forEach { period ->
                        DropdownMenuItem(
                            text = { Text(period.label) },
                            onClick = { onSelectPeriod(period) },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatBentoTile(
                label = "Issued (${selectedPeriod.label})",
                value = periodIssuedCount,
                icon = Icons.Rounded.EventAvailable,
                accent = CertQColors.DarkInteractiveAccent,
                reducedMotion = reducedMotion,
                onClick = onOpenHistory,
                modifier = Modifier.weight(1f),
            )
            StatBentoTile(
                label = "Total Issued",
                value = totalIssuedCount,
                icon = Icons.Rounded.CheckCircle,
                accent = EmeraldStart,
                reducedMotion = reducedMotion,
                onClick = onOpenHistory,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatBentoTile(
                label = "Pending Drafts",
                value = pendingDraftsCount,
                icon = Icons.Rounded.Drafts,
                accent = CertQColors.DarkWarningText,
                reducedMotion = reducedMotion,
                onClick = onOpenDrafts,
                modifier = Modifier.weight(1f),
            )
            StatBentoTile(
                label = "Patients",
                value = totalPatientsCount,
                icon = Icons.Rounded.People,
                accent = CertQColors.DarkAltAccent,
                reducedMotion = reducedMotion,
                onClick = null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatBentoTile(
    label: String,
    value: Int,
    icon: ImageVector,
    accent: Color,
    reducedMotion: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && onClick != null && pressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "statTileScale",
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(18.dp),
        color = BentoCardColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (onClick != null && pressed) accent.copy(alpha = 0.45f) else BentoBorderColor,
        ),
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = CertQColors.DarkMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                    } else {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                    }
                },
                label = "statCount_$label",
            ) { targetCount ->
                Text(
                    text = targetCount.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = CertQColors.DarkOnSurface,
                )
            }
        }
    }
}

@Composable
private fun RecentlyIssuedSection(
    recentIssued: List<IssuedCertificateSummary>,
    zoneId: ZoneId,
    reducedMotion: Boolean,
    onViewAll: () -> Unit,
    onOpenCertificateDetail: (Long) -> Unit,
    onOpenNewCertificate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recently Issued",
                style = MaterialTheme.typography.titleLarge,
                color = CertQColors.DarkOnSurface,
            )
            CertQGhostButton(text = "View All", onClick = onViewAll)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = BentoCardColor,
            border = BorderStroke(1.dp, BentoBorderColor),
        ) {
            if (recentIssued.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CertQColors.DarkPrimaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = CertQColors.DarkInteractiveAccent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = "No certificates issued yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = CertQColors.DarkOnSurface,
                    )
                    Text(
                        text = "Your issued certificates will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CertQColors.DarkMutedText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CertQPrimaryButton(
                        text = "New Certificate",
                        leadingIcon = Icons.AutoMirrored.Rounded.NoteAdd,
                        onClick = onOpenNewCertificate,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    recentIssued.forEachIndexed { index, item ->
                        val dateText = remember(item.issuedAt) {
                            Instant.ofEpochMilli(item.issuedAt)
                                .atZone(zoneId)
                                .toLocalDate()
                                .format(RecentDateFormatter)
                        }
                        RecentCertificateRow(
                            item = item,
                            index = index,
                            dateText = dateText,
                            reducedMotion = reducedMotion,
                            onClick = { onOpenCertificateDetail(item.id) },
                        )
                        if (index < recentIssued.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.6.dp,
                                color = BentoBorderColor.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentCertificateRow(
    item: IssuedCertificateSummary,
    index: Int,
    dateText: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val rowAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val rowOffset = remember { Animatable(if (reducedMotion) 0f else 12f) }
    LaunchedEffect(item.id, reducedMotion) {
        if (reducedMotion) {
            rowAlpha.snapTo(1f)
            rowOffset.snapTo(0f)
        } else {
            delay((index * 40L).coerceAtMost(160L))
            launch { rowAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
            launch { rowOffset.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.985f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.74f, stiffness = 420f),
        label = "recentRowScale",
    )
    val rowBg by animateColorAsState(
        targetValue = if (pressed) BentoElevatedColor.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(150),
        label = "recentRowBg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = CertQSpacing.minTouchTarget)
            .graphicsLayer {
                alpha = rowAlpha.value
                translationY = rowOffset.value
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(rowBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = CertQColors.DarkInteractiveAccent),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CertQColors.DarkPrimaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = CertQColors.DarkInteractiveAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.certificateType.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = CertQColors.DarkOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.patientName} · $dateText",
                style = MaterialTheme.typography.bodySmall,
                color = CertQColors.DarkMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.status != CertificateLifecycleStatus.ISSUED) {
            CertQStatusBadge(
                label = item.status.label,
                tone = StatusBadgeTone.DISABLED,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open certificate",
            tint = CertQColors.DarkMutedText,
            modifier = Modifier.size(18.dp),
        )
    }
}

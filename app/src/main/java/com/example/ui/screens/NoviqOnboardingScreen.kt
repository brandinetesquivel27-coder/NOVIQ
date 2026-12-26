package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.i18n.NoviqCopy
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.StudyLanguage
import com.example.data.repository.VisualVariant
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.SoftReliefSurface
import kotlinx.coroutines.delay

private data class OnboardingGuidePage(
    val badge: String,
    val title: String,
    val subtitle: String,
    val highlights: List<String>,
    val icon: ImageVector,
    @DrawableRes val imageResId: Int?,
    val isFinalReadyStep: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoviqOnboardingScreen(
    studentName: String,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    initialStep: Int = 0,
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val copy = remember(studyLanguage) { NoviqCopy.forLanguage(studyLanguage) }

    val pages = remember(studentName, copy) {
        listOf(
            OnboardingGuidePage(
                badge = copy.tourStep1Badge,
                title = copy.tourStep1Title,
                subtitle = copy.tourStep1Subtitle,
                highlights = listOf("Chat paso a paso", "Pizarra: Mat · Fís · Quím", "Cámara y retos IA"),
                icon = Icons.Rounded.School,
                imageResId = R.drawable.img_guide_tutor_chat
            ),
            OnboardingGuidePage(
                badge = copy.tourStep2Badge,
                title = copy.tourStep2Title,
                subtitle = copy.tourStep2Subtitle,
                highlights = listOf("Ondas sonoras en vivo", "5 perfiles de voz", "Subtítulos en tiempo real"),
                icon = Icons.Rounded.GraphicEq,
                imageResId = R.drawable.img_guide_voice_waves
            ),
            OnboardingGuidePage(
                badge = copy.tourStep3Badge,
                title = copy.tourStep3Title,
                subtitle = copy.tourStep3Subtitle,
                highlights = listOf("Calendario y rachas", "Tonos destacados y Pixel", "Copia en la nube de Google"),
                icon = Icons.Rounded.CalendarMonth,
                imageResId = R.drawable.img_guide_progress_streak
            ),
            OnboardingGuidePage(
                badge = copy.tourFinalBadge,
                title = copy.tourFinalTitle,
                subtitle = "$studentName · ${copy.tourFinalSubtitle}",
                highlights = listOf("Todo configurado", "Pizarra STEM", "Estabilidad v17.6.5"),
                icon = Icons.Rounded.CheckCircle,
                imageResId = null,
                isFinalReadyStep = true
            )
        )
    }

    var currentStep by remember { mutableIntStateOf(initialStep.coerceIn(0, pages.lastIndex)) }
    var slideDirection by remember { mutableIntStateOf(1) }
    var entranceVisible by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(Unit) {
        entranceVisible = true
    }

    val isLast = currentStep == pages.lastIndex

    // Block going backwards on the final screen
    BackHandler(enabled = isLast) {
        // Intentionally locked on final confirmation step
    }
    BackHandler(enabled = !isLast && currentStep > 0) {
        haptics.tap()
        slideDirection = -1
        currentStep -= 1
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val rotationDeg: Float
    val heroFloatDp: Float
    if (reduceMotion) {
        rotationDeg = 0f
        heroFloatDp = 0f
    } else {
        val inf = rememberInfiniteTransition(label = "onboarding_halo_rot")
        val r by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "halo_deg"
        )
        val floatY by inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_float"
        )
        rotationDeg = r
        heroFloatDp = floatY
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("noviq_onboarding_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 580.dp)
                .fillMaxSize()
        ) {
            // Top step progress indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = copy.tourHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.indices.forEach { idx ->
                        val active = idx == currentStep
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "onboarding_dot_width_$idx"
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) primaryColor else primaryColor.copy(alpha = 0.24f),
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isLast || idx == pages.lastIndex) {
                                    haptics.tap()
                                    slideDirection = if (idx >= currentStep) 1 else -1
                                    currentStep = idx
                                }
                        ) {}
                    }
                }
            }

            // Animated Guide Cards / Ready Celebration
            AnimatedVisibility(
                visible = entranceVisible,
                enter = fadeIn(tween(340)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val enter = slideInHorizontally(
                                initialOffsetX = { if (slideDirection >= 0) it / 3 else -it / 3 },
                                animationSpec = spring(
                                    dampingRatio = 0.84f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(300)) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                            )
                            val exit = slideOutHorizontally(
                                targetOffsetX = { if (slideDirection >= 0) -it / 4 else it / 4 },
                                animationSpec = tween(210, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(180))
                            enter togetherWith exit
                        }
                    },
                    label = "onboarding_page_transition",
                    modifier = Modifier.fillMaxSize()
                ) { stepIndex ->
                    val page = pages[stepIndex]
                    var revealedChars by remember(stepIndex, reduceMotion) {
                        mutableIntStateOf(
                            if (!page.isFinalReadyStep || reduceMotion) page.title.length else 0
                        )
                    }
                    LaunchedEffect(stepIndex, reduceMotion) {
                        if (page.isFinalReadyStep && !reduceMotion) {
                            haptics.celebrate()
                            for (i in 1..page.title.length) {
                                delay(22L)
                                revealedChars = i
                            }
                        } else {
                            revealedChars = page.title.length
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (page.isFinalReadyStep) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(174.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(156.dp)
                                        .graphicsLayer { rotationZ = rotationDeg }
                                ) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                primaryColor.copy(alpha = 0.30f),
                                                tertiaryColor.copy(alpha = 0.16f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.minDimension * 0.56f
                                    )
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(
                                                primaryColor,
                                                tertiaryColor,
                                                Color(0xFF38BDF8),
                                                primaryColor
                                            )
                                        ),
                                        radius = size.minDimension * 0.42f,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                BreathingNoviqLogo(
                                    variant = visualVariant,
                                    iconStyle = iconStyle,
                                    reduceMotion = reduceMotion,
                                    size = 80.dp,
                                    cornerRadius = 24.dp
                                )
                            }
                        } else if (page.imageResId != null) {
                            SoftReliefSurface(
                                shape = RoundedCornerShape(26.dp),
                                elevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .graphicsLayer { translationY = heroFloatDp.dp.toPx() }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = page.imageResId),
                                        contentDescription = page.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color(0xFF060916).copy(alpha = 0.52f)
                                                    )
                                                )
                                            )
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = primaryColor.copy(alpha = 0.88f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = page.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = page.badge,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (page.isFinalReadyStep) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primaryColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = page.badge,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                }
                            }
                        }

                        val displayedTitle = if (page.isFinalReadyStep) {
                            page.title.take(revealedChars.coerceIn(0, page.title.length))
                        } else {
                            page.title
                        }
                        Text(
                            text = displayedTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 34.sp),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag(
                                if (page.isFinalReadyStep) "onboarding_ready_title"
                                else "onboarding_step_title_$stepIndex"
                            )
                        )

                        Text(
                            text = page.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            page.highlights.forEach { chip ->
                                AssistChip(
                                    onClick = { haptics.tap() },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(chip, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }
            }

            // Bottom Expressive Floating Navigation Dock — HIDE "Anterior" on the final screen
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isLast) Arrangement.Center else Arrangement.SpaceBetween
                ) {
                    if (!isLast) {
                        if (currentStep > 0) {
                            TextButton(
                                onClick = {
                                    haptics.tap()
                                    slideDirection = -1
                                    currentStep -= 1
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(copy.backButton, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    haptics.tap()
                                    slideDirection = 1
                                    currentStep = pages.lastIndex
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(copy.tourSkip, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) {
                                haptics.confirm()
                                onFinishOnboarding()
                            } else {
                                haptics.pageFlip()
                                slideDirection = 1
                                currentStep += 1
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .then(if (isLast) Modifier.fillMaxWidth() else Modifier)
                            .height(50.dp)
                            .testTag(if (isLast) "onboarding_finish_button" else "onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLast) copy.startStudyingCta else copy.nextButton,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

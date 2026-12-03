package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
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
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.SoftReliefSurface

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
    initialStep: Int = 0,
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val pages = remember(studentName) {
        listOf(
            OnboardingGuidePage(
                badge = "Paso 1 · Tutor Inteligente",
                title = "Aprende paso a paso y en Pizarra",
                subtitle = "Pregunta por texto o foto en Matemática, Ciencia y Tecnología, Física y Comunicación. Usa las pizarras interactivas para experimentar al instante.",
                highlights = listOf("Paso a paso o Pistas", "Pizarra interactiva STEM", "Refuerzo hasta 200 preguntas"),
                icon = Icons.Rounded.School,
                imageResId = R.drawable.img_guide_tutor_chat
            ),
            OnboardingGuidePage(
                badge = "Paso 2 · Voz en vivo",
                title = "Conversa con Noviq usando tu voz",
                subtitle = "Activa Voz en vivo con ondas sonoras adaptativas o di «Hey Noviq» para practicar explicaciones orales y resolver dudas sin escribir.",
                highlights = listOf("Ondas sonoras en vivo", "5 perfiles de voz", "Subtítulos en tiempo real"),
                icon = Icons.Rounded.GraphicEq,
                imageResId = R.drawable.img_guide_voice_waves
            ),
            OnboardingGuidePage(
                badge = "Paso 3 · Progreso y Personalización",
                title = "Sigue tu racha diaria en tu calendario",
                subtitle = "Revisa tus días activos por mes y año en un calendario personalizable, desbloquea logros y escucha los 10 tonos oficiales de Noviq en Configuración.",
                highlights = listOf("Calendario y rachas", "Tonos de Noviq descargables", "Respaldo seguro en Drive"),
                icon = Icons.Rounded.CalendarMonth,
                imageResId = R.drawable.img_guide_progress_streak
            ),
            OnboardingGuidePage(
                badge = "Noviq v17.6.3 Onyx",
                title = "Todo listo, Noviq está listo para usarse",
                subtitle = "Hola, $studentName. Tu espacio de estudio ya está configurado con guías interactivas, seguimiento de racha y tutor paso a paso.",
                highlights = listOf("Todo configurado", "Listo para secundaria", "Estabilidad Android 11+"),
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

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val rotationDeg = if (reduceMotion) {
        0f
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
        r
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("noviq_onboarding_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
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
                    text = "Cómo usar Noviq",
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
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) primaryColor else primaryColor.copy(alpha = 0.24f),
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 26.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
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
                enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.94f),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val enter = slideInHorizontally(
                                initialOffsetX = { if (slideDirection >= 0) it / 4 else -it / 4 },
                                animationSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(260)) + scaleIn(initialScale = 0.95f)
                            val exit = slideOutHorizontally(
                                targetOffsetX = { if (slideDirection >= 0) -it / 5 else it / 5 },
                                animationSpec = tween(200)
                            ) + fadeOut(tween(180))
                            enter togetherWith exit
                        }
                    },
                    label = "onboarding_page_transition",
                    modifier = Modifier.fillMaxSize()
                ) { stepIndex ->
                    val page = pages[stepIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (page.isFinalReadyStep) {
                            // Celebratory "Todo listo, Noviq está listo para usarse" Hero
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(152.dp)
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
                                    size = 76.dp,
                                    cornerRadius = 22.dp
                                )
                            }
                        } else if (page.imageResId != null) {
                            SoftReliefSurface(
                                shape = RoundedCornerShape(26.dp),
                                elevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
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

                        Text(
                            text = page.title,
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

            // Bottom Expressive Floating Navigation Dock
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentStep > 0) {
                        TextButton(
                            onClick = {
                                haptics.tap()
                                slideDirection = -1
                                currentStep -= 1
                            },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Anterior", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        TextButton(
                            onClick = {
                                haptics.tap()
                                slideDirection = 1
                                currentStep = pages.lastIndex
                            },
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text("Saltar", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    val isLast = currentStep == pages.lastIndex
                    Button(
                        onClick = {
                            if (isLast) {
                                haptics.confirm()
                                onFinishOnboarding()
                            } else {
                                haptics.tap()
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
                            .height(50.dp)
                            .testTag(if (isLast) "onboarding_finish_button" else "onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLast) "Comenzar a estudiar" else "Siguiente",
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

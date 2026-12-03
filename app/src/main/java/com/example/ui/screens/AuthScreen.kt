package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.auth.AuthDiagnosticError
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.findActivity
import com.example.data.auth.handleGoogleSignInActivityResult
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.StudyLanguage
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ActiveStudentAccount(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String? = null
)

private val PixelEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticFeedbackEnabled: Boolean = true,
    fontScale: Float = 1.0f,
    highContrastEnabled: Boolean = false,
    fontStyleId: String = BundledFontStyle.NOVIQ_MODERNO.id,
    activeAccount: ActiveStudentAccount?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onEnterStudySpace: () -> Unit,
    onEnterAsGuest: () -> Unit = onEnterStudySpace,
    onSelectStudyLanguage: (StudyLanguage) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleHapticFeedback: (Boolean) -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit = {},
    onSelectFontScale: (Float) -> Unit = {},
    onToggleHighContrast: (Boolean) -> Unit = {},
    onSelectFontStyleId: (String) -> Unit = {},
    onAskNoviq: () -> Unit = onEnterStudySpace,
    onNewChat: () -> Unit = onEnterStudySpace,
    onOpenLibrary: () -> Unit = onEnterStudySpace,
    onOpenImages: () -> Unit = onEnterStudySpace,
    onOpenLimits: () -> Unit = onEnterStudySpace,
    onOpenActivity: () -> Unit = onEnterStudySpace,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hostContext = remember(context) { context.findActivity() ?: context }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(hostContext) {
        runCatching { CredentialManager.create(hostContext) }.getOrNull()
    }
    val haptics = LocalNoviqHaptics.current
    val isDark = LocalIsDarkTheme.current

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(activeAccount == null) }
    var isLaunchingGoogleAuth by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var diagnosticError by remember { mutableStateOf<AuthDiagnosticError?>(null) }
    var pendingFallbackDiagnostic by remember { mutableStateOf<AuthDiagnosticError?>(null) }

    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAccessibilityPanel by remember { mutableStateOf(false) }
    var accountPickerStatus by remember { mutableStateOf<String?>(null) }

    // Smooth Pixel-like staggered entrance
    var showHero by remember { mutableStateOf(reduceMotion) }
    var showHeadline by remember { mutableStateOf(reduceMotion) }
    var showControls by remember { mutableStateOf(reduceMotion) }

    // Expanding water-drop animation when pressing "Empezar con Google"
    val waterDropProgress = remember { Animatable(0f) }

    LaunchedEffect(isLaunchingGoogleAuth, reduceMotion) {
        if (isLaunchingGoogleAuth && !reduceMotion) {
            while (isLaunchingGoogleAuth) {
                waterDropProgress.snapTo(0f)
                waterDropProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                )
            }
        } else {
            waterDropProgress.snapTo(0f)
        }
    }

    val latestOnAuthSuccess by rememberUpdatedState(onAuthSuccess)

    val completeAuthTransition: (ActiveStudentAccount) -> Unit = { account ->
        scope.launch {
            errorMessage = null
            diagnosticError = null
            pendingFallbackDiagnostic = null
            accountPickerStatus = "Cuenta ${account.displayName} verificada · Iniciando Noviq…"
            if (!reduceMotion && isLaunchingGoogleAuth) {
                delay(240L)
            }
            isLoading = false
            isLaunchingGoogleAuth = false
            latestOnAuthSuccess(account)
        }
    }

    val fallbackSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val priorDiag = pendingFallbackDiagnostic
        pendingFallbackDiagnostic = null
        handleGoogleSignInActivityResult(
            context = hostContext,
            resultCode = result.resultCode,
            resultData = result.data,
            priorAttemptDiagnostic = priorDiag,
            onAuthSuccess = completeAuthTransition,
            onAuthError = { diag ->
                accountPickerStatus = null
                isLoading = false
                isLaunchingGoogleAuth = false
                errorMessage = "${diag.code}: ${diag.message}"
                diagnosticError = diag
            },
            onAuthCancelled = {
                accountPickerStatus = null
                isLoading = false
                isLaunchingGoogleAuth = false
            },
            scope = scope
        )
    }

    val dynamicTaglines = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val periodGreeting = when {
            hour < 12 -> "¡Buenos días!"
            hour < 19 -> "¡Buenas tardes!"
            else -> "¡Buenas noches!"
        }
        listOf(
            "$periodGreeting Tu tutor personal listo para guiarte paso a paso.",
            "Razonamiento claro en Matemática, Física, CyT y Comunicación.",
            "Pregunta por texto, cámara, esquemas visuales o voz en vivo."
        )
    }
    var taglineIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            while (true) {
                delay(4200)
                taglineIndex = (taglineIndex + 1) % dynamicTaglines.size
            }
        }
    }

    LaunchedEffect(Unit) {
        showHero = true
        if (!reduceMotion) delay(90)
        showHeadline = true
        if (!reduceMotion) delay(110)
        showControls = true

        if (activeAccount == null && !isLoading) {
            attemptAutoSignIn(
                context = hostContext,
                credentialManager = credentialManager,
                onAuthSuccess = { account ->
                    isCheckingSession = false
                    completeAuthTransition(account)
                },
                onUnauthenticated = {
                    isCheckingSession = false
                },
                scope = scope
            )
        } else {
            isCheckingSession = false
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle diagonal corner accents framing centered content
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = size.height
            val w = size.width
            drawLine(
                color = primaryColor.copy(alpha = if (isDark) 0.34f else 0.25f),
                start = Offset(0f, h * 0.87f),
                end = Offset(w * 0.22f, h),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = tertiaryColor.copy(alpha = if (isDark) 0.24f else 0.18f),
                start = Offset(w * 0.78f, h),
                end = Offset(w, h * 0.87f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Scrollable Centered Hero + Headline + Interactive Controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .progressiveEdgeMask(topFadeDp = 22.dp, bottomFadeDp = 28.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                // 1. Pixel Scalloped Glowing Concentric Halo with Zoom-In + Water-Drop Ripple Effect
                AnimatedVisibility(
                    visible = showHero,
                    enter = fadeIn(tween(360, easing = PixelEaseOut)) + scaleIn(
                        initialScale = if (reduceMotion) 1f else 0.88f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    PixelScallopedNoviqHero(
                        visualVariant = visualVariant,
                        iconStyle = iconStyle,
                        reduceMotion = reduceMotion,
                        primaryColor = primaryColor,
                        tertiaryColor = tertiaryColor,
                        isZoomingIn = isLaunchingGoogleAuth,
                        waterDropProgress = waterDropProgress.value
                    )
                }

                // 2. Centered expressive welcome headline + rotating tagline
                AnimatedVisibility(
                    visible = showHeadline,
                    enter = fadeIn(tween(340, easing = PixelEaseOut)) + slideInVertically(
                        initialOffsetY = { if (reduceMotion) 0 else it / 4 },
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_headline),
                            style = MaterialTheme.typography.displaySmall.copy(
                                lineHeight = 42.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        AnimatedContent(
                            targetState = dynamicTaglines[taglineIndex],
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    (fadeIn(tween(280)) + slideInVertically { it / 5 }) togetherWith fadeOut(tween(180))
                                }
                            },
                            label = "welcome_dynamic_tagline"
                        ) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. Centered Language Selector (Español Latinoamérica) + Expanded Accessibility Menu + Account Status
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(tween(320, easing = PixelEaseOut)) + slideInVertically(
                        initialOffsetY = { if (reduceMotion) 0 else it / 6 },
                        animationSpec = tween(320, easing = PixelEaseOut)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row 1: Planet Language Selector defaulting / prioritizing Español (Latinoamérica)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.44f else 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptics.tap()
                                            showLanguagePicker = !showLanguagePicker
                                        }
                                        .testTag("welcome_language_row")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryColor.copy(alpha = 0.18f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Language,
                                                contentDescription = "Idioma de estudio",
                                                tint = primaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Idioma · ${studyLanguage.label}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (studyLanguage != StudyLanguage.ES_LATAM) {
                                            Text(
                                                text = "Toca para cambiar a Español (Latinoamérica)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = primaryColor,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (showLanguagePicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showLanguagePicker) "Contraer idiomas" else "Elegir idioma",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showLanguagePicker,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                    ) {
                                        StudyLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = studyLanguage == lang,
                                                onClick = {
                                                    haptics.tap()
                                                    onSelectStudyLanguage(lang)
                                                    showLanguagePicker = false
                                                },
                                                label = {
                                                    Text(
                                                        text = lang.label,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                modifier = Modifier.testTag("welcome_lang_${lang.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Row 2: Expanded Accessibility & Comfort Menu
                        val fontScaleLabel = when {
                            fontScale <= 0.94f -> "Compacto"
                            fontScale >= 1.24f -> "Extra grande"
                            fontScale >= 1.10f -> "Grande"
                            else -> "Normal"
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.44f else 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptics.tap()
                                            showAccessibilityPanel = !showAccessibilityPanel
                                        }
                                        .testTag("welcome_accessibility_row")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryColor.copy(alpha = 0.18f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccessibilityNew,
                                                contentDescription = "Menú de accesibilidad",
                                                tint = primaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Accesibilidad y lectura",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = buildString {
                                                append(themeMode.label)
                                                append(" · Texto ")
                                                append(fontScaleLabel)
                                                if (highContrastEnabled) append(" · Alto contraste")
                                                if (hapticFeedbackEnabled && haptics.hasVibrator) append(" · Vibración")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showAccessibilityPanel) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showAccessibilityPanel) "Contraer accesibilidad" else "Expandir accesibilidad",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showAccessibilityPanel,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp)
                                            .testTag("welcome_accessibility_panel"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // 1. Visual Theme Mode
                                        Text(
                                            text = "Tema visual",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ThemeMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = themeMode == mode,
                                                    onClick = {
                                                        haptics.tap()
                                                        onSelectThemeMode(mode)
                                                    },
                                                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("a11y_theme_${mode.name.lowercase()}")
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                        // 2. Text Size Presets
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FormatSize,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Tamaño de texto",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                        val scalePresets = listOf(
                                            0.90f to "Compacto",
                                            1.00f to "Normal",
                                            1.15f to "Grande",
                                            1.30f to "Extra"
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                        ) {
                                            scalePresets.forEach { (presetScale, label) ->
                                                val isSelected = kotlin.math.abs(fontScale - presetScale) < 0.04f
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = {
                                                        haptics.tap()
                                                        onSelectFontScale(presetScale)
                                                    },
                                                    label = { Text(label, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier.testTag("a11y_scale_${label.lowercase()}")
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                        // 3. Readable Typography Presets
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.TextFields,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Estilo de lectura",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                        val fontOptions = listOf(
                                            BundledFontStyle.NOVIQ_MODERNO.id to "Moderno",
                                            BundledFontStyle.FRIENDLY_ROUNDED.id to "Lectura fácil",
                                            BundledFontStyle.TECH_MONO.id to "Fórmulas"
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            fontOptions.forEach { (id, label) ->
                                                FilterChip(
                                                    selected = fontStyleId == id,
                                                    onClick = {
                                                        haptics.tap()
                                                        onSelectFontStyleId(id)
                                                    },
                                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("a11y_font_${id.lowercase()}")
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                        // 4. High Contrast Switch
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Contrast,
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "Alto contraste",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Refuerza bordes, texto y botones para mayor claridad",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = highContrastEnabled,
                                                onCheckedChange = { enabled ->
                                                    haptics.tap()
                                                    onToggleHighContrast(enabled)
                                                },
                                                modifier = Modifier.testTag("a11y_high_contrast_switch")
                                            )
                                        }

                                        // 5. Tactile Vibration Switch
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Vibration,
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "Vibración en botones",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = haptics.motorDescription,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = hapticFeedbackEnabled,
                                                onCheckedChange = { enabled ->
                                                    onToggleHapticFeedback(enabled)
                                                    if (enabled) haptics.confirm()
                                                },
                                                enabled = haptics.hasVibrator,
                                                modifier = Modifier.testTag("a11y_haptic_switch")
                                            )
                                        }

                                        // 6. Reduce Animations Switch
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Reducir animaciones",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Transiciones simples y menos movimiento en pantalla",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = reduceMotion,
                                                onCheckedChange = {
                                                    haptics.tap()
                                                    onToggleReduceMotion(it)
                                                },
                                                modifier = Modifier.testTag("a11y_reduce_motion_switch")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isLoading && accountPickerStatus != null,
                            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_account_selection_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.4.dp,
                                        color = primaryColor
                                    )
                                    Text(
                                        text = accountPickerStatus.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        // Active Student Account Card + Quick Shortcuts when signed in
                        if (activeAccount != null) {
                            SoftReliefSurface(
                                shape = RoundedCornerShape(24.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                elevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = primaryColor,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = activeAccount.displayName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                if (!activeAccount.photoUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = activeAccount.photoUrl,
                                                        contentDescription = "Avatar de ${activeAccount.displayName}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Cuenta Google activa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = primaryColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = activeAccount.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (!activeAccount.email.isNullOrBlank()) {
                                                Text(
                                                    text = activeAccount.email,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AssistChip(
                                            onClick = { haptics.tap(); onAskNoviq() },
                                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Preguntar a Noviq") },
                                            modifier = Modifier.testTag("auth_quick_ask_noviq")
                                        )
                                        AssistChip(
                                            onClick = { haptics.tap(); onNewChat() },
                                            leadingIcon = { Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Nuevo chat") },
                                            modifier = Modifier.testTag("auth_quick_new_chat")
                                        )
                                        AssistChip(
                                            onClick = { haptics.tap(); onOpenLibrary() },
                                            leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Biblioteca") },
                                            modifier = Modifier.testTag("auth_quick_library")
                                        )
                                        AssistChip(
                                            onClick = { haptics.tap(); onOpenImages() },
                                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Imágenes") },
                                            modifier = Modifier.testTag("auth_quick_images")
                                        )
                                        AssistChip(
                                            onClick = { haptics.tap(); onOpenLimits() },
                                            leadingIcon = { Icon(Icons.Rounded.DataUsage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Límites de uso") },
                                            modifier = Modifier.testTag("auth_quick_limits")
                                        )
                                        AssistChip(
                                            onClick = { haptics.tap(); onOpenActivity() },
                                            leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Actividad") },
                                            modifier = Modifier.testTag("auth_quick_activity")
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Centered Pixel-style Expressive Floating Pill Bottom Dock
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    if (activeAccount != null) {
                        TextButton(
                            onClick = {
                                haptics.tap()
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "Cambiar cuenta",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }
                        Button(
                            onClick = {
                                haptics.confirm()
                                onEnterStudySpace()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("enter_study_space_button")
                        ) {
                            Text(
                                text = "Empezar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        TextButton(
                            onClick = {
                                haptics.tap()
                                onEnterAsGuest()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("enter_as_guest_button")
                        ) {
                            Text(
                                text = "Modo invitado",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }
                        Button(
                            onClick = {
                                haptics.confirm()
                                errorMessage = null
                                diagnosticError = null
                                pendingFallbackDiagnostic = null
                                isLaunchingGoogleAuth = true
                                accountPickerStatus = "Selecciona tu cuenta de Google para continuar…"
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = hostContext,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = completeAuthTransition,
                                    onAuthError = { diag ->
                                        accountPickerStatus = null
                                        isLoading = false
                                        isLaunchingGoogleAuth = false
                                        errorMessage = "${diag.code}: ${diag.message}"
                                        diagnosticError = diag
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        accountPickerStatus = null
                                        isLoading = false
                                        isLaunchingGoogleAuth = false
                                    },
                                    onLaunchFallbackIntent = { pendingIntent, priorDiag ->
                                        pendingFallbackDiagnostic = priorDiag
                                        runCatching {
                                            fallbackSignInLauncher.launch(
                                                IntentSenderRequest.Builder(pendingIntent).build()
                                            )
                                        }.onFailure { err ->
                                            pendingFallbackDiagnostic = null
                                            accountPickerStatus = null
                                            isLoading = false
                                            isLaunchingGoogleAuth = false
                                            val diag = AuthDiagnosticError(
                                                code = "INTENT_SENDER_FAILED",
                                                title = "No se pudo abrir el selector",
                                                message = "El selector alternativo de Google no pudo iniciarse en este dispositivo.",
                                                technicalDetail = err.localizedMessage ?: err.javaClass.simpleName
                                            )
                                            errorMessage = "${diag.code}: ${diag.message}"
                                            diagnosticError = diag
                                        }
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.4.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Empezar con Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        diagnosticError?.let { diag ->
            AlertDialog(
                onDismissRequest = { diagnosticError = null },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text(
                        text = diag.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "Código: ${diag.code}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = diag.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = diag.technicalDetail,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            diagnosticError = null
                            haptics.tap()
                            errorMessage = null
                            pendingFallbackDiagnostic = null
                            isLaunchingGoogleAuth = true
                            accountPickerStatus = "Reintentando verificación con Google…"
                            isLoading = true
                            onGoogleSignInClicked(
                                context = hostContext,
                                credentialManager = credentialManager,
                                onAuthSuccess = completeAuthTransition,
                                onAuthError = { nextDiag ->
                                    accountPickerStatus = null
                                    isLoading = false
                                    isLaunchingGoogleAuth = false
                                    errorMessage = "${nextDiag.code}: ${nextDiag.message}"
                                    diagnosticError = nextDiag
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    accountPickerStatus = null
                                    isLoading = false
                                    isLaunchingGoogleAuth = false
                                },
                                onLaunchFallbackIntent = { pendingIntent, prior ->
                                    pendingFallbackDiagnostic = prior
                                    runCatching {
                                        fallbackSignInLauncher.launch(
                                            IntentSenderRequest.Builder(pendingIntent).build()
                                        )
                                    }.onFailure { err ->
                                        pendingFallbackDiagnostic = null
                                        accountPickerStatus = null
                                        isLoading = false
                                        isLaunchingGoogleAuth = false
                                        diagnosticError = AuthDiagnosticError(
                                            code = "INTENT_SENDER_FAILED",
                                            title = "Error al reintentar selector",
                                            message = err.localizedMessage ?: "No se pudo abrir el selector de cuentas.",
                                            technicalDetail = err.javaClass.simpleName
                                        )
                                    }
                                }
                            )
                        },
                        modifier = Modifier.testTag("auth_error_retry_button")
                    ) {
                        Text("Reintentar")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(diag.toFormattedDetail()))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Copiar")
                        }
                        OutlinedButton(
                            onClick = {
                                diagnosticError = null
                                onEnterAsGuest()
                            }
                        ) {
                            Text("Invitado")
                        }
                    }
                },
                modifier = Modifier.testTag("auth_error_diagnostic_dialog")
            )
        }
    }
}

/**
 * Google Pixel-inspired expressive concentric wavy scalloped halo with lighting glow,
 * zoom-in ("acercamiento") and expanding water-drop ripple ("efecto de gota") when launched.
 */
@Composable
private fun PixelScallopedNoviqHero(
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    primaryColor: Color,
    tertiaryColor: Color,
    isZoomingIn: Boolean = false,
    waterDropProgress: Float = 0f
) {
    val speedMult = LocalLiquidGlassConfig.current.animationSpeed.durationMultiplier
    val effectiveReduce = reduceMotion || LocalLiquidGlassConfig.current.motionLevel == MotionLevel.REDUCED

    val rotationDeg = if (effectiveReduce) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "pixel_scalloped_ring")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (26000 * speedMult).toInt().coerceIn(12000, 48000),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_rotation"
        )
        rot
    }

    val pulse = if (effectiveReduce) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "pixel_glow_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (2800 * speedMult).toInt().coerceIn(1400, 4800)),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
        anim
    }

    val heroZoom by animateFloatAsState(
        targetValue = when {
            effectiveReduce -> 1f
            isZoomingIn -> 1.18f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pixel_hero_zoom_in"
    )

    val ringPath1 = remember { Path() }
    val ringPath2 = remember { Path() }
    val ringPath3 = remember { Path() }
    val arcPath1 = remember { Path() }
    val arcPath2 = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(258.dp)
            .testTag("welcome_scalloped_hero"),
        contentAlignment = Alignment.Center
    ) {
        // Water-drop ripple rings expanding smoothly from the emblem on launch
        if (!effectiveReduce && waterDropProgress > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.50f
                val cy = size.height * 0.46f
                val maxR = size.minDimension * 0.72f
                for (waveIndex in 0 until 3) {
                    val phase = (waterDropProgress - waveIndex * 0.22f).coerceIn(0f, 1f)
                    if (phase > 0.02f) {
                        val radius = size.minDimension * 0.16f + maxR * phase
                        val fade = (1f - phase).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF38BDF8).copy(alpha = 0.22f * fade),
                                    primaryColor.copy(alpha = 0.10f * fade)
                                ),
                                center = Offset(cx, cy),
                                radius = radius
                            ),
                            center = Offset(cx, cy),
                            radius = radius
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.62f * fade),
                            center = Offset(cx, cy),
                            radius = radius,
                            style = Stroke(width = (3.4f - 1.6f * phase).dp.toPx())
                        )
                    }
                }
            }
        }

        // Rotating glowing scalloped concentric wave rings (centered with zoom-in)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDeg
                    scaleX = heroZoom
                    scaleY = heroZoom
                }
        ) {
            val cx = size.width * 0.50f
            val cy = size.height * 0.46f
            val baseR = size.minDimension * 0.41f

            // Ambient lighting glow inside the scalloped circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.24f * pulse),
                        tertiaryColor.copy(alpha = 0.14f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * 1.35f
                ),
                center = Offset(cx, cy),
                radius = baseR * 1.35f
            )

            buildScallopedRingPath(ringPath1, cx, cy, baseR, amp = baseR * 0.055f, lobes = 12)
            buildScallopedRingPath(ringPath2, cx, cy, baseR * 0.94f, amp = baseR * 0.048f, lobes = 12)
            buildScallopedRingPath(ringPath3, cx, cy, baseR * 0.88f, amp = baseR * 0.041f, lobes = 12)

            drawPath(
                path = ringPath1,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.88f),
                        tertiaryColor.copy(alpha = 0.88f),
                        Color(0xFF38BDF8).copy(alpha = 0.78f),
                        primaryColor.copy(alpha = 0.88f)
                    ),
                    center = Offset(cx, cy)
                ),
                style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ringPath2,
                color = primaryColor.copy(alpha = 0.48f + 0.20f * pulse),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ringPath3,
                color = tertiaryColor.copy(alpha = 0.34f + 0.16f * pulse),
                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Sweeping Pixel-style double horizon curve under the halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.90f

            arcPath1.reset()
            arcPath1.moveTo(-w * 0.06f, horizonY + 18.dp.toPx())
            arcPath1.quadraticTo(w * 0.50f, horizonY - 44.dp.toPx(), w * 1.06f, horizonY + 18.dp.toPx())
            drawPath(
                path = arcPath1,
                brush = Brush.horizontalGradient(
                    listOf(
                        primaryColor.copy(alpha = 0.25f),
                        primaryColor.copy(alpha = 0.78f),
                        tertiaryColor.copy(alpha = 0.65f),
                        primaryColor.copy(alpha = 0.25f)
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            arcPath2.reset()
            arcPath2.moveTo(-w * 0.04f, horizonY + 28.dp.toPx())
            arcPath2.quadraticTo(w * 0.50f, horizonY - 34.dp.toPx(), w * 1.04f, horizonY + 28.dp.toPx())
            drawPath(
                path = arcPath2,
                color = primaryColor.copy(alpha = 0.35f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Breathing Noviq logo centered smoothly with gentle floating motion + launch zoom
        Box(
            modifier = Modifier
                .padding(bottom = 14.dp)
                .graphicsLayer {
                    translationY = if (effectiveReduce) 0f else (pulse - 0.5f) * -10f
                    scaleX = heroZoom
                    scaleY = heroZoom
                },
            contentAlignment = Alignment.Center
        ) {
            BreathingNoviqLogo(
                variant = visualVariant,
                iconStyle = iconStyle,
                reduceMotion = reduceMotion,
                size = 78.dp,
                cornerRadius = 22.dp
            )
        }
    }
}

private fun buildScallopedRingPath(
    path: Path,
    cx: Float,
    cy: Float,
    radius: Float,
    amp: Float,
    lobes: Int
) {
    path.reset()
    val steps = 144
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
        val r = radius + amp * sin(lobes * theta)
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

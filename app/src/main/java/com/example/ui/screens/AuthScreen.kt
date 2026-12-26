package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.i18n.NoviqCopy
import com.example.data.auth.AuthDiagnosticError
import com.example.data.auth.AuthDiagnosticException
import com.example.data.auth.GoogleOAuthSessionSpec
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.buildGoogleOAuthSessionSpec
import com.example.data.auth.completeGoogleSignInWithWebIdToken
import com.example.data.auth.findActivity
import com.example.data.auth.signOutUser
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.StudyLanguage
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.ui.components.AuroraDynamicBackdropCanvas
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.ExpressiveMotion
import com.example.ui.components.GoogleOAuthWebDialog
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.NoviqOriginalEmblemVector
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.components.rememberRetainedValue
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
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
private val SecondaryGrades = com.example.data.model.AcademicTrack.ALL_GRADE_OPTIONS
private val StandardSections = listOf("A", "B", "C", "D", "E", "F")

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
    initialGrade: String = "3° Secundaria",
    initialSection: String = "A",
    welcomeSetupCompleted: Boolean = false,
    activeAccount: ActiveStudentAccount?,
    onAuthSuccess: (ActiveStudentAccount) -> Unit,
    onEnterStudySpace: () -> Unit,
    onEnterAsGuest: () -> Unit = onEnterStudySpace,
    onSaveGradeAndSection: (String, String) -> Unit = { _, _ -> },
    onCompleteWelcomeSetup: () -> Unit = {},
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
    useAmbientParentBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hostContext = remember(context) { context.findActivity() ?: context }
    val scope = rememberCoroutineScope()
    val haptics = LocalNoviqHaptics.current
    val isDark = LocalIsDarkTheme.current
    val copy = remember(studyLanguage) { NoviqCopy.forLanguage(studyLanguage) }

    // 0 = Bienvenida (Empezar only), 1 = Grado/Sección, 2 = Idioma, 3 = Accesibilidad, 4 = Google/Invitado, 5 = Configurado
    var wizardStep by rememberSaveable(welcomeSetupCompleted) {
        mutableIntStateOf(if (welcomeSetupCompleted) 4 else 0)
    }
    var slideDirection by remember { mutableIntStateOf(1) }

    var selectedGrade by rememberSaveable(initialGrade) {
        mutableStateOf(initialGrade.ifBlank { "3° Secundaria" })
    }
    var selectedSection by rememberSaveable(initialSection) {
        mutableStateOf(initialSection.ifBlank { "A" })
    }
    var customSectionText by rememberSaveable {
        mutableStateOf(if (initialSection in StandardSections) "" else initialSection)
    }
    var chosenGuestMode by rememberSaveable { mutableStateOf(false) }
    var showGuestNoticeDialog by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var isLaunchingGoogleAuth by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var diagnosticError by remember { mutableStateOf<AuthDiagnosticError?>(null) }
    var activeOAuthSpec by remember { mutableStateOf<GoogleOAuthSessionSpec?>(null) }
    var accountPickerStatus by remember { mutableStateOf<String?>(null) }

    val latestOnAuthSuccess by rememberUpdatedState(onAuthSuccess)

    BackHandler(enabled = wizardStep in 1..4) {
        haptics.tap()
        slideDirection = -1
        wizardStep -= 1
    }

    val completeAuthTransition: (ActiveStudentAccount) -> Unit = { account ->
        scope.launch {
            errorMessage = null
            diagnosticError = null
            activeOAuthSpec = null
            chosenGuestMode = false
            accountPickerStatus = "Cuenta ${account.displayName} verificada · Iniciando Noviq…"
            if (!reduceMotion && isLaunchingGoogleAuth) {
                delay(220L)
            }
            isLoading = false
            isLaunchingGoogleAuth = false
            onSaveGradeAndSection(selectedGrade, selectedSection)
            latestOnAuthSuccess(account)
            if (!welcomeSetupCompleted) {
                slideDirection = 1
                wizardStep = 5
            }
        }
    }

    val startWebGoogleOAuth: () -> Unit = {
        errorMessage = null
        diagnosticError = null
        val state = UUID.randomUUID().toString()
        val nonce = UUID.randomUUID().toString()
        val specResult = buildGoogleOAuthSessionSpec(
            context = hostContext,
            state = state,
            nonce = nonce
        )
        specResult.onSuccess { spec ->
            isLaunchingGoogleAuth = true
            isLoading = true
            accountPickerStatus = "Abre tu cuenta de Google en acceso web OAuth 2.0…"
            activeOAuthSpec = spec
        }.onFailure { err ->
            val diag = (err as? AuthDiagnosticException)?.diagnostic ?: AuthDiagnosticError(
                code = "OAUTH_CONFIG_ERROR",
                title = "Error de configuración OAuth",
                message = err.localizedMessage ?: "No se pudo preparar la URL de acceso web de Google.",
                technicalDetail = err.javaClass.simpleName
            )
            accountPickerStatus = null
            isLoading = false
            isLaunchingGoogleAuth = false
            errorMessage = "${diag.code}: ${diag.message}"
            diagnosticError = diag
        }
    }

    LaunchedEffect(Unit) {
        if (activeAccount == null && !isLoading) {
            attemptAutoSignIn(
                onAuthSuccess = { account ->
                    completeAuthTransition(account)
                },
                onUnauthenticated = { }
            )
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("auth_welcome_root"),
        contentAlignment = Alignment.Center
    ) {
        if (!useAmbientParentBackground) {
            FluidGeometricStudyBackdrop(
                reduceMotion = reduceMotion,
                primaryColor = primaryColor,
                tertiaryColor = tertiaryColor,
                isDark = isDark
            )
        }

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 580.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top wizard step indicator on Steps 1..5
            AnimatedVisibility(visible = wizardStep in 1..5) {
                WizardStepProgressHeader(
                    currentStep = wizardStep,
                    totalSteps = 5,
                    primaryColor = primaryColor
                )
            }

            // Main Animated Step Body
            AnimatedContent(
                targetState = wizardStep,
                transitionSpec = {
                    ExpressiveMotion.sharedAxisHorizontal<Int>(
                        forward = slideDirection >= 0,
                        reduceMotion = reduceMotion
                    )
                },
                label = "welcome_wizard_step_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { step ->
                when (step) {
                    0 -> {
                        // Screen 1: Bienvenida — Netflix-style dynamic N + speech bubble + 3 dots (NO frame, NO guest button)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                        ) {
                            NetflixDynamicNoviqHero(
                                reduceMotion = reduceMotion,
                                primaryColor = primaryColor,
                                tertiaryColor = tertiaryColor
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) {
                                        Color(0xFF0A162E).copy(alpha = 0.68f)
                                    } else {
                                        Color.White.copy(alpha = 0.82f)
                                    },
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "NOVIQ · v17.6.5",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }

                                Text(
                                    text = copy.welcomeHeadline,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        lineHeight = 42.sp,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag("welcome_headline_text")
                                )

                                Text(
                                    text = copy.welcomeSubtitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    1 -> {
                        // Step 1 of 5: Grado y Sección (Nivel fijo: Secundaria)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val isUni = com.example.data.model.AcademicTrack.isUniAdmission(selectedGrade)
                            WizardStepTitleBlock(
                                icon = Icons.Rounded.School,
                                title = copy.stepGradeTitle,
                                subtitle = if (isUni) {
                                    "Nivel universitario y preparación preuniversitaria con tutor Catedrático"
                                } else {
                                    "${copy.stepGradeSubtitle} · CNEB MINEDU Perú"
                                },
                                badgeText = if (isUni) "UNI · Catedrático" else copy.secondaryFixedLabel,
                                primaryColor = primaryColor
                            )

                            SoftReliefSurface(
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = copy.gradeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        SecondaryGrades.forEach { grade ->
                                            FilterChip(
                                                selected = selectedGrade == grade,
                                                onClick = {
                                                    haptics.tap()
                                                    selectedGrade = grade
                                                    onSaveGradeAndSection(selectedGrade, selectedSection)
                                                },
                                                label = { Text(grade, fontWeight = FontWeight.SemiBold) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("wizard_grade_${grade.take(1)}")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                    Text(
                                        text = copy.sectionLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        StandardSections.forEach { sec ->
                                            FilterChip(
                                                selected = selectedSection == sec && customSectionText.isBlank(),
                                                onClick = {
                                                    haptics.tap()
                                                    customSectionText = ""
                                                    selectedSection = sec
                                                    onSaveGradeAndSection(selectedGrade, selectedSection)
                                                },
                                                label = { Text(sec, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("wizard_section_$sec")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = customSectionText,
                                        onValueChange = { raw ->
                                            val clean = raw.uppercase().take(8)
                                            customSectionText = clean
                                            if (clean.isNotBlank()) {
                                                selectedSection = clean
                                                onSaveGradeAndSection(selectedGrade, selectedSection)
                                            }
                                        },
                                        label = { Text(copy.customSectionPlaceholder) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_custom_section_input")
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // Step 2 of 5: Idioma (Español, Português, English) with animated displacement slider
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            WizardStepTitleBlock(
                                icon = Icons.Rounded.Language,
                                title = copy.stepLanguageTitle,
                                subtitle = copy.stepLanguageSubtitle,
                                badgeText = studyLanguage.label,
                                primaryColor = primaryColor
                            )

                            val langMeta = mapOf(
                                StudyLanguage.ES_LATAM to ("ES" to "Tutorías, Pizarra y Voz en español claro"),
                                StudyLanguage.PT_BR to ("PT" to "Aulas, Lousa e Voz em português"),
                                StudyLanguage.EN to ("EN" to "Tutoring, Whiteboard & Voice in English")
                            )
                            val languages = StudyLanguage.entries
                            val selectedLangIdx = languages.indexOf(studyLanguage).coerceAtLeast(0)
                            val itemHeight = 84.dp
                            val itemGap = 12.dp
                            val indicatorY by animateDpAsState(
                                targetValue = (itemHeight + itemGap) * selectedLangIdx,
                                animationSpec = if (reduceMotion) {
                                    tween(0)
                                } else {
                                    spring(
                                        dampingRatio = 0.76f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                },
                                label = "wizard_lang_indicator_y"
                            )

                            Box(modifier = Modifier.fillMaxWidth()) {
                                // Smoothly sliding Glassmorphism active highlight track
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = primaryColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                    border = BorderStroke(2.dp, primaryColor),
                                    modifier = Modifier
                                        .offset(y = indicatorY)
                                        .fillMaxWidth()
                                        .height(itemHeight)
                                ) {}

                                Column(verticalArrangement = Arrangement.spacedBy(itemGap)) {
                                    languages.forEach { lang ->
                                        val selected = studyLanguage == lang
                                        val (code, desc) = langMeta[lang] ?: (lang.name to lang.promptHint)
                                        val contentShiftX by animateDpAsState(
                                            targetValue = if (selected) 6.dp else 0.dp,
                                            animationSpec = if (reduceMotion) tween(0) else spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "wizard_lang_shift_${lang.name}"
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = if (selected) {
                                                Color.Transparent
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.56f else 0.84f)
                                            },
                                            border = if (selected) {
                                                null
                                            } else {
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(itemHeight)
                                                .clip(RoundedCornerShape(24.dp))
                                                .clickable {
                                                    haptics.confirm()
                                                    scope.launch { NoviqAudioFeedback.playPixelSparkTone() }
                                                    onSelectStudyLanguage(lang)
                                                }
                                                .testTag("welcome_lang_${lang.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .offset(x = contentShiftX)
                                                    .padding(horizontal = 18.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) primaryColor else primaryColor.copy(alpha = 0.15f),
                                                    modifier = Modifier.size(46.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = code,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else primaryColor
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = lang.label,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = desc,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                AnimatedVisibility(
                                                    visible = selected,
                                                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.7f),
                                                    exit = fadeOut(tween(120))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = primaryColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // Step 3 of 5: Accesibilidad y lectura
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WizardStepTitleBlock(
                                icon = Icons.Rounded.AccessibilityNew,
                                title = copy.stepA11yTitle,
                                subtitle = copy.stepA11ySubtitle,
                                badgeText = themeMode.label,
                                primaryColor = primaryColor
                            )

                            SoftReliefSurface(
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_accessibility_panel")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Tema visual",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        maxItemsInEachRow = 2,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ThemeMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = themeMode == mode,
                                                onClick = {
                                                    haptics.tap()
                                                    onSelectThemeMode(mode)
                                                },
                                                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("a11y_theme_${mode.name.lowercase()}")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                        Text("Tamaño de texto", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = primaryColor)
                                    }
                                    val scalePresets = listOf(0.90f to "Compacto", 1.00f to "Normal", 1.15f to "Grande", 1.30f to "Extra")
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                        Text("Estilo de lectura", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = primaryColor)
                                    }
                                    val fontOptions = listOf(
                                        BundledFontStyle.NOVIQ_MODERNO.id to "Moderno",
                                        BundledFontStyle.FRIENDLY_ROUNDED.id to "Lectura fácil",
                                        BundledFontStyle.TECH_MONO.id to "Fórmulas"
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        fontOptions.forEach { (id, label) ->
                                            FilterChip(
                                                selected = fontStyleId == id,
                                                onClick = {
                                                    haptics.tap()
                                                    onSelectFontStyleId(id)
                                                },
                                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                modifier = Modifier.weight(1f).testTag("a11y_font_${id.lowercase()}")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Contrast, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                            Column {
                                                Text("Alto contraste", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                Text("Refuerza bordes y legibilidad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Switch(
                                            checked = highContrastEnabled,
                                            onCheckedChange = { enabled -> haptics.tap(); onToggleHighContrast(enabled) },
                                            modifier = Modifier.testTag("a11y_high_contrast_switch")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                            Column {
                                                Text("Vibración háptica", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                Text(haptics.motorDescription, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Switch(
                                            checked = hapticFeedbackEnabled,
                                            onCheckedChange = { enabled ->
                                                onToggleHapticFeedback(enabled)
                                                if (enabled) haptics.confirm()
                                            },
                                            modifier = Modifier.testTag("a11y_haptic_switch")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Reducir animaciones", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            Text("Transiciones simples para máxima fluidez", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = reduceMotion,
                                            onCheckedChange = { haptics.tap(); onToggleReduceMotion(it) },
                                            modifier = Modifier.testTag("a11y_reduce_motion_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        // Step 4 of 5: Google Sign-In OR Guest Mode (ONLY step with Guest button)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                        ) {
                            WizardStepTitleBlock(
                                icon = Icons.Rounded.PersonOutline,
                                title = copy.stepAuthTitle,
                                subtitle = copy.stepAuthSubtitle,
                                badgeText = "$selectedGrade · $selectedSection",
                                primaryColor = primaryColor
                            )

                            AnimatedVisibility(visible = isLoading && accountPickerStatus != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth().testTag("auth_account_selection_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                                    ) {
                                        NoviqFluidLoader(reduceMotion = reduceMotion, size = 20.dp)
                                        Text(
                                            text = accountPickerStatus.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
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
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(shape = CircleShape, color = primaryColor, modifier = Modifier.size(44.dp)) {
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
                                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Cuenta Google activa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = primaryColor,
                                                    fontWeight = FontWeight.Bold
                                                )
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
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onAskNoviq() },
                                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Preguntar a Noviq") },
                                                modifier = Modifier.testTag("auth_quick_ask_noviq")
                                            )
                                            AssistChip(
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onNewChat() },
                                                leadingIcon = { Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Nuevo chat") },
                                                modifier = Modifier.testTag("auth_quick_new_chat")
                                            )
                                            AssistChip(
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onOpenLibrary() },
                                                leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Biblioteca") },
                                                modifier = Modifier.testTag("auth_quick_library")
                                            )
                                            AssistChip(
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onOpenImages() },
                                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Imágenes") },
                                                modifier = Modifier.testTag("auth_quick_images")
                                            )
                                            AssistChip(
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onOpenLimits() },
                                                leadingIcon = { Icon(Icons.Rounded.DataUsage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Límites de uso") },
                                                modifier = Modifier.testTag("auth_quick_limits")
                                            )
                                            AssistChip(
                                                onClick = { haptics.tap(); onCompleteWelcomeSetup(); onOpenActivity() },
                                                leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Actividad") },
                                                modifier = Modifier.testTag("auth_quick_activity")
                                            )
                                        }
                                    }
                                }
                            } else {
                                SoftReliefSurface(
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Sincroniza tu historial y copia en la nube de Google o prueba Noviq como invitado local.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = {
                                                haptics.confirm()
                                                startWebGoogleOAuth()
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("google_sign_in_button")
                                        ) {
                                            if (isLoading) {
                                                NoviqFluidLoader(reduceMotion = reduceMotion, size = 20.dp)
                                            } else {
                                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(copy.googleSignInCta, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                haptics.pageFlip()
                                                chosenGuestMode = true
                                                onSaveGradeAndSection(selectedGrade, selectedSection)
                                                showGuestNoticeDialog = true
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("enter_as_guest_button")
                                        ) {
                                            Text(copy.guestModeCta, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Step 5 of 5: Confirmation ("Tu Noviq está configurado" + animated logo + Comenzar)
                        LaunchedEffect(Unit) {
                            haptics.celebrate()
                            NoviqAudioFeedback.playPixelSparkTone()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                        ) {
                            Box(
                                modifier = Modifier.size(168.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val rot = if (reduceMotion) 0f else {
                                    val inf = rememberInfiniteTransition(label = "ready_ring_rot")
                                    val deg by inf.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
                                        label = "ready_deg"
                                    )
                                    deg
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = rot }
                                ) {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(primaryColor, tertiaryColor, Color(0xFF38BDF8), primaryColor)
                                        ),
                                        radius = size.minDimension * 0.44f,
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                BreathingNoviqLogo(
                                    variant = visualVariant,
                                    iconStyle = iconStyle,
                                    reduceMotion = reduceMotion,
                                    size = 92.dp,
                                    cornerRadius = 26.dp
                                )
                            }

                            Text(
                                text = copy.stepReadyTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("wizard_configured_title")
                            )

                            Text(
                                text = copy.stepReadySubtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { haptics.tap() },
                                    label = { Text("$selectedGrade · $selectedSection") }
                                )
                                AssistChip(
                                    onClick = { haptics.tap() },
                                    label = { Text(studyLanguage.label) }
                                )
                                AssistChip(
                                    onClick = { haptics.tap() },
                                    label = {
                                        Text(
                                            activeAccount?.displayName
                                                ?: if (chosenGuestMode) copy.guestModeCta else copy.secondaryFixedLabel
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Expressive Floating Pill Bottom Dock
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
                    horizontalArrangement = if (wizardStep == 0 || wizardStep == 5) {
                        Arrangement.Center
                    } else {
                        Arrangement.SpaceBetween
                    }
                ) {
                    when (wizardStep) {
                        0 -> {
                            // ONLY "Empezar" on Screen 1 — NO guest button
                            Button(
                                onClick = {
                                    haptics.pageFlip()
                                    scope.launch { NoviqAudioFeedback.playPixelSparkTone() }
                                    slideDirection = 1
                                    wizardStep = 1
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("welcome_start_button")
                            ) {
                                Text(
                                    text = copy.startButton,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        1, 2, 3 -> {
                            TextButton(
                                onClick = {
                                    haptics.tap()
                                    slideDirection = -1
                                    wizardStep -= 1
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wizard_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(copy.backButton, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    haptics.pageFlip()
                                    if (wizardStep == 1) {
                                        onSaveGradeAndSection(selectedGrade, selectedSection)
                                    }
                                    slideDirection = 1
                                    wizardStep += 1
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("wizard_next_button")
                            ) {
                                Text(copy.nextButton, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        4 -> {
                            if (activeAccount != null) {
                                TextButton(
                                    onClick = {
                                        haptics.tap()
                                        signOutUser(scope = scope, onSignOutComplete = onSignedOut)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(copy.switchAccountCta, fontWeight = FontWeight.SemiBold, color = primaryColor)
                                }
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        onSaveGradeAndSection(selectedGrade, selectedSection)
                                        if (!welcomeSetupCompleted) {
                                            slideDirection = 1
                                            wizardStep = 5
                                        } else {
                                            onEnterStudySpace()
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("enter_study_space_button")
                                ) {
                                    Text(copy.continueSignedInCta, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        haptics.tap()
                                        slideDirection = -1
                                        wizardStep = 3
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wizard_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.backButton, fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    text = "Paso 4 de 5",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }

                        else -> {
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onSaveGradeAndSection(selectedGrade, selectedSection)
                                    onCompleteWelcomeSetup()
                                    if (chosenGuestMode && activeAccount == null) {
                                        onEnterAsGuest()
                                    } else {
                                        onEnterStudySpace()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("welcome_finish_button")
                            ) {
                                Text(copy.startStudyingCta, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        val retainedDiagnostic = rememberRetainedValue(diagnosticError)
        NoviqAnimatedDialog(
            visible = diagnosticError != null,
            onDismissRequest = { diagnosticError = null },
            reduceMotion = reduceMotion,
            icon = {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            title = {
                Text(
                    retainedDiagnostic?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val diag = retainedDiagnostic
                if (diag != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                text = "Código: ${diag.code}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(diag.message, style = MaterialTheme.typography.bodyMedium)
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                            Text(
                                text = diag.technicalDetail,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        diagnosticError = null
                        haptics.tap()
                        startWebGoogleOAuth()
                    },
                    modifier = Modifier.testTag("auth_error_retry_button")
                ) { Text("Reintentar") }
            },
            dismissButton = {
                val diag = retainedDiagnostic
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            if (diag != null) clipboard.setText(AnnotatedString(diag.toFormattedDetail()))
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Copiar")
                    }
                    OutlinedButton(
                        onClick = {
                            diagnosticError = null
                            chosenGuestMode = true
                            onSaveGradeAndSection(selectedGrade, selectedSection)
                            onCompleteWelcomeSetup()
                            onEnterAsGuest()
                        }
                    ) { Text("Invitado") }
                }
            },
            modifier = Modifier.testTag("auth_error_diagnostic_dialog")
        )

        activeOAuthSpec?.let { spec ->
            GoogleOAuthWebDialog(
                spec = spec,
                onIdTokenReceived = { idToken ->
                    activeOAuthSpec = null
                    accountPickerStatus = "Validando acceso con Firebase…"
                    completeGoogleSignInWithWebIdToken(
                        idToken = idToken,
                        onAuthSuccess = completeAuthTransition,
                        onAuthError = { diag ->
                            accountPickerStatus = null
                            isLoading = false
                            isLaunchingGoogleAuth = false
                            errorMessage = "${diag.code}: ${diag.message}"
                            diagnosticError = diag
                        },
                        scope = scope
                    )
                },
                onError = { diag ->
                    activeOAuthSpec = null
                    accountPickerStatus = null
                    isLoading = false
                    isLaunchingGoogleAuth = false
                    errorMessage = "${diag.code}: ${diag.message}"
                    diagnosticError = diag
                },
                onCancelled = {
                    activeOAuthSpec = null
                    accountPickerStatus = null
                    isLoading = false
                    isLaunchingGoogleAuth = false
                }
            )
        }

        NoviqAnimatedDialog(
            visible = showGuestNoticeDialog,
            onDismissRequest = { showGuestNoticeDialog = false },
            reduceMotion = reduceMotion,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoviqLogoBadge(
                        variant = visualVariant,
                        iconStyle = iconStyle,
                        reduceMotion = reduceMotion,
                        size = 36.dp,
                        cornerRadius = 10.dp
                    )
                    Text("Seguridad y Modo Invitado")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Nuestros servicios están respaldados por Google. Al usar sus modelos de lenguaje más avanzados, priorizamos la seguridad de las claves, por lo cual limitamos solamente a funciones que el usuario vaya a usar muy pocas veces o son las que más usa, pero en el modo invitado, cuando no quiere guardar nada en su dispositivo.\n\nLa gran mayoría de las opciones están bloqueadas por seguridad, ya que las cuentas de Google ofrecen mayor seguridad en comparación con el modo invitado o anónimo. Esperamos su comprensión.\n\nAtentamente, el equipo de Noviq.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.FilledTonalButton(
                    onClick = {
                        showGuestNoticeDialog = false
                        if (!welcomeSetupCompleted) {
                            slideDirection = 1
                            wizardStep = 5
                        } else {
                            onCompleteWelcomeSetup()
                            onEnterAsGuest()
                        }
                    },
                    modifier = Modifier.testTag("guest_notice_confirm_button")
                ) {
                    Text("Comprendo y entrar como invitado")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showGuestNoticeDialog = false
                        startWebGoogleOAuth()
                    },
                    modifier = Modifier.testTag("guest_notice_oauth_button")
                ) {
                    Text("Iniciar sesión con Google")
                }
            }
        )
    }
}

@Composable
private fun WizardStepProgressHeader(
    currentStep: Int,
    totalSteps: Int,
    primaryColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "NOVIQ · $currentStep/$totalSteps",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = primaryColor
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (step in 1..totalSteps) {
                val active = step == currentStep
                val done = step < currentStep
                val w by animateDpAsState(
                    targetValue = if (active) 28.dp else 10.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "wizard_dot_$step"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        active -> primaryColor
                        done -> primaryColor.copy(alpha = 0.55f)
                        else -> primaryColor.copy(alpha = 0.22f)
                    },
                    modifier = Modifier.height(8.dp).width(w)
                ) {}
            }
        }
    }
}

@Composable
private fun WizardStepTitleBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    primaryColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isDark) Color(0xFF0B1C3D).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = primaryColor, modifier = Modifier.size(28.dp))
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isDark) Color(0xFF0B1C3D).copy(alpha = 0.74f) else Color.White.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.32f))
        ) {
            AnimatedContent(
                targetState = badgeText,
                transitionSpec = {
                    ExpressiveMotion.sharedAxisHorizontal<String>(forward = true, reduceMotion = false)
                },
                label = "wizard_badge_slide"
            ) { currentBadge ->
                Text(
                    text = currentBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
        )
    }
}

/**
 * Unframed Netflix-style kinetic entrance for the official NOVIQ isotipo:
 * chunky rounded "N" fused with Q speech-bubble & 3 dots, animated via vector path trace,
 * morph reveal, shimmer sweep, and live dot wave without static frame borders.
 */
@Composable
private fun NetflixDynamicNoviqHero(
    reduceMotion: Boolean,
    primaryColor: Color,
    tertiaryColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    val emblemColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val entrance = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            entrance.snapTo(1f)
        } else {
            entrance.snapTo(0f)
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = PixelEaseOut)
            )
        }
    }

    val pulse = if (reduceMotion) 0.5f else {
        val inf = rememberInfiniteTransition(label = "netflix_hero_pulse")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse_val"
        )
        p
    }

    Box(
        modifier = Modifier
            .size(216.dp)
            .testTag("welcome_scalloped_hero")
            .graphicsLayer {
                val t = entrance.value
                val scale = if (reduceMotion) 1f else (1.36f - 0.36f * t) * (0.985f + 0.03f * pulse)
                scaleX = scale
                scaleY = scale
                alpha = t.coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val t = entrance.value

            // Kinetic outer expanding light rays (unframed)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.32f * t),
                        tertiaryColor.copy(alpha = 0.16f * t),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.55f
                ),
                center = Offset(cx, cy),
                radius = w * 0.55f
            )

            // Pixel corner sparkles
            val sparkOffsets = listOf(
                Offset(w * 0.14f, h * 0.22f),
                Offset(w * 0.86f, h * 0.24f),
                Offset(w * 0.82f, h * 0.78f),
                Offset(w * 0.18f, h * 0.76f)
            )
            sparkOffsets.forEachIndexed { idx, pos ->
                val sz = (5.dp.toPx() + (idx % 2) * 2.dp.toPx()) * (0.65f + 0.35f * pulse)
                drawRect(
                    color = if (idx % 2 == 0) primaryColor else tertiaryColor,
                    topLeft = Offset(pos.x - sz / 2f, pos.y - sz / 2f),
                    size = Size(sz, sz),
                    alpha = 0.74f * t
                )
            }
        }

        NoviqOriginalEmblemVector(
            color = emblemColor,
            accentColor = primaryColor,
            dotColor = emblemColor,
            shadowColor = if (isDark) primaryColor.copy(alpha = 0.28f) else primaryColor.copy(alpha = 0.18f),
            shadowOffsetDp = 2.5.dp,
            animateEntrance = true,
            animateLoop = !reduceMotion,
            isThinking = true,
            reduceMotion = reduceMotion,
            enableGlowAura = true,
            enableShimmerSweep = true,
            contentDescriptionText = "Isotipo oficial animado de NOVIQ",
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        )
    }
}

@Composable
private fun FluidGeometricStudyBackdrop(
    reduceMotion: Boolean,
    primaryColor: Color,
    tertiaryColor: Color,
    isDark: Boolean
) {
    val auroraPhase = if (reduceMotion) 0f else {
        val trans = rememberInfiniteTransition(label = "auth_aurora")
        val valAnim by trans.animateFloat(
            initialValue = 0f,
            targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
            label = "aurora_phase"
        )
        valAnim
    }

    AuroraDynamicBackdropCanvas(
        phase = auroraPhase,
        isDark = isDark,
        primary = primaryColor,
        tertiary = tertiaryColor,
        isModerate = false,
        modifier = Modifier.fillMaxSize()
    )
}

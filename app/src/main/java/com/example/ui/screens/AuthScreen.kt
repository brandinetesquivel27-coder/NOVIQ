package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.example.data.model.SubjectArea
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.GeminiAttributionPill
import com.example.ui.components.SoftReliefSurface
import java.util.Calendar

data class ActiveStudentAccount(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    activeAccount: ActiveStudentAccount?,
    onAuthSuccess: () -> Unit,
    onEnterStudySpace: () -> Unit,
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
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(activeAccount == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Staggered smooth Compose appearance transitions for Logo, "Bienvenido a NOVIQ", and Actions
    var showLogo by remember { mutableStateOf(reduceMotion) }
    var showWelcomeTitle by remember { mutableStateOf(reduceMotion) }
    var showCard by remember { mutableStateOf(reduceMotion) }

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
                kotlinx.coroutines.delay(4200)
                taglineIndex = (taglineIndex + 1) % dynamicTaglines.size
            }
        }
    }

    LaunchedEffect(Unit) {
        showLogo = true
        if (!reduceMotion) kotlinx.coroutines.delay(130)
        showWelcomeTitle = true
        if (!reduceMotion) kotlinx.coroutines.delay(140)
        showCard = true

        if (activeAccount == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingSession = false
                    onAuthSuccess()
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedVisibility(
                visible = showLogo,
                enter = fadeIn(tween(420)) + scaleIn(
                    initialScale = if (reduceMotion) 1f else 0.82f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                )
            ) {
                BreathingNoviqLogo(
                    variant = visualVariant,
                    iconStyle = iconStyle,
                    reduceMotion = reduceMotion,
                    size = 90.dp,
                    cornerRadius = 26.dp
                )
            }

            AnimatedVisibility(
                visible = showWelcomeTitle,
                enter = fadeIn(tween(380)) + slideInVertically(
                    initialOffsetY = { if (reduceMotion) 0 else it / 4 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.welcome_headline),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    AnimatedContent(
                        targetState = dynamicTaglines[taglineIndex],
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(320)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(220))
                            }
                        },
                        label = "welcome_dynamic_tagline"
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    GeminiAttributionPill()
                }
            }

            AnimatedVisibility(
                visible = showCard,
                enter = fadeIn(tween(340)) + slideInVertically(
                    initialOffsetY = { if (reduceMotion) 0 else it / 8 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(28.dp),
                        elevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(15.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.auth_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SubjectArea.entries.forEach { subject ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = subject.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            FeatureRow(
                                icon = Icons.Rounded.School,
                                title = "Explicaciones paso a paso",
                                subtitle = "Razonamiento guiado, fotos con cámara y esquemas visuales."
                            )
                            FeatureRow(
                                icon = Icons.Rounded.RecordVoiceOver,
                                title = "Conversación de voz en español",
                                subtitle = "Repasa hablando de forma natural con voces adaptadas."
                            )
                            FeatureRow(
                                icon = Icons.Rounded.Shield,
                                title = "Historial y cupo automático",
                                subtitle = "Tu cuenta sincroniza tus chats, biblioteca y escalado inteligente."
                            )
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
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = activeAccount,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                            }
                        },
                        label = "auth_account_state"
                    ) { account ->
                        if (account != null) {
                            SoftReliefSurface(
                                shape = RoundedCornerShape(24.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                elevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = account.displayName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                if (!account.photoUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = account.photoUrl,
                                                        contentDescription = "Avatar de ${account.displayName}",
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
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Cuenta Google activa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = account.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (!account.email.isNullOrBlank()) {
                                                Text(
                                                    text = account.email,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Accesos rápidos",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AssistChip(
                                            onClick = onAskNoviq,
                                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Preguntar a Noviq") },
                                            modifier = Modifier.testTag("auth_quick_ask_noviq")
                                        )
                                        AssistChip(
                                            onClick = onNewChat,
                                            leadingIcon = { Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Nuevo chat") },
                                            modifier = Modifier.testTag("auth_quick_new_chat")
                                        )
                                        AssistChip(
                                            onClick = onOpenLibrary,
                                            leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Biblioteca") },
                                            modifier = Modifier.testTag("auth_quick_library")
                                        )
                                        AssistChip(
                                            onClick = onOpenImages,
                                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Imágenes") },
                                            modifier = Modifier.testTag("auth_quick_images")
                                        )
                                        AssistChip(
                                            onClick = onOpenLimits,
                                            leadingIcon = { Icon(Icons.Rounded.DataUsage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Límites de uso") },
                                            modifier = Modifier.testTag("auth_quick_limits")
                                        )
                                        AssistChip(
                                            onClick = onOpenActivity,
                                            leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Actividad") },
                                            modifier = Modifier.testTag("auth_quick_activity")
                                        )
                                    }

                                    Button(
                                        onClick = onEnterStudySpace,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("enter_study_space_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.enter_study_space),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cambiar de cuenta")
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        }
                                    )
                                },
                                enabled = !isLoading && !isCheckingSession,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isLoading || isCheckingSession) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.size(10.dp))
                                    Text(
                                        text = stringResource(R.string.sign_in_google),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.auth_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

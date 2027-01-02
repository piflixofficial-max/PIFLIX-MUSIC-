package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.MotionTokens
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.PiFlixWordmark
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.LoginMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SubmitVisualState {
    IDLE,
    LOADING,
    SUCCESS
}

@Composable
fun LoginScreen(
    authState: AuthUiState,
    isDarkTheme: Boolean = true,
    onToggleTheme: (() -> Unit)? = null,
    onLogin: (String, String) -> Unit,
    onSetMode: (LoginMode) -> Unit = {},
    onRegister: (String, String) -> Unit = { _, _ -> },
    onForgotPassword: (String) -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val colors = PiFlixTheme.colors

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val unauth = authState as? AuthUiState.Unauthenticated
    val isSubmitting = unauth?.isSubmitting == true
    val errorMsg = unauth?.errorMessage
    val successMsg = unauth?.successMessage
    val mode = unauth?.mode ?: LoginMode.LOGIN

    var transientSuccessCheck by remember { mutableStateOf(false) }
    LaunchedEffect(successMsg) {
        if (!successMsg.isNullOrBlank()) {
            transientSuccessCheck = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(950L)
            transientSuccessCheck = false
        } else {
            transientSuccessCheck = false
        }
    }

    val buttonState = when {
        authState is AuthUiState.Authenticated || transientSuccessCheck -> SubmitVisualState.SUCCESS
        isSubmitting -> SubmitVisualState.LOADING
        else -> SubmitVisualState.IDLE
    }

    BackHandler(enabled = mode != LoginMode.LOGIN && buttonState == SubmitVisualState.IDLE) {
        onSetMode(LoginMode.LOGIN)
    }

    val errorShakeX = remember { Animatable(0f) }
    LaunchedEffect(errorMsg) {
        if (!errorMsg.isNullOrBlank() && !reduceMotion) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val offsets = listOf(-14f, 12f, -8f, 6f, -3f, 0f)
            offsets.forEach { target ->
                errorShakeX.animateTo(target, tween(42, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .imePadding()
    ) {
        if (authState is AuthUiState.Checking) {
            CheckingSessionView(
                reduceMotion = reduceMotion,
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        // Staggered spring entrance drivers for logo, tagline, pills, link, CTA, and footer
        val logoAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val taglineAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val userFieldAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val passFieldAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val forgotAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val ctaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
        val footerAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }

        LaunchedEffect(reduceMotion) {
            val drivers = listOf(logoAnim, taglineAnim, userFieldAnim, passFieldAnim, forgotAnim, ctaAnim, footerAnim)
            if (reduceMotion) {
                drivers.forEach { it.snapTo(1f) }
                return@LaunchedEffect
            }
            val delays = listOf(0L, 55L, 110L, 165L, 210L, 255L, 305L)
            drivers.forEachIndexed { index, anim ->
                launch {
                    delay(delays[index])
                    anim.animateTo(1f, MotionTokens.EntranceSpring)
                }
            }
        }

        val density = LocalDensity.current
        val liftPx = with(density) { 18.dp.toPx() }
        val submitAction = {
            if (buttonState == SubmitVisualState.IDLE) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                when (mode) {
                    LoginMode.LOGIN -> onLogin(username, password)
                    LoginMode.REGISTER -> onRegister(username, password)
                    LoginMode.FORGOT_PASSWORD -> onForgotPassword(username)
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isWide = maxWidth >= 720.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Minimal top utility bar: back arrow on Request Access / Reset Password + Theme toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (mode != LoginMode.LOGIN) {
                        IconButton(
                            onClick = { onSetMode(LoginMode.LOGIN) },
                            enabled = buttonState == SubmitVisualState.IDLE,
                            modifier = Modifier.testTag("login_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to sign in",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    if (onToggleTheme != null) {
                        PiFlixThemeSwitch(isDark = isDarkTheme, onToggle = onToggleTheme)
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp, vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally)
                    ) {
                        BrandLockupHeader(
                            mode = mode,
                            centered = false,
                            iconSize = 58.dp,
                            wordmarkHeight = 46.dp,
                            logoProgress = logoAnim.value,
                            taglineProgress = taglineAnim.value,
                            liftPx = liftPx,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 380.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 380.dp)
                                .verticalScroll(rememberScrollState())
                                .graphicsLayer {
                                    translationX = errorShakeX.value
                                }
                        ) {
                            MinimalPillLoginForm(
                                mode = mode,
                                username = username,
                                password = password,
                                passwordVisible = passwordVisible,
                                buttonState = buttonState,
                                errorMsg = errorMsg,
                                successMsg = successMsg,
                                reduceMotion = reduceMotion,
                                userProgress = userFieldAnim.value,
                                passProgress = passFieldAnim.value,
                                forgotProgress = forgotAnim.value,
                                ctaProgress = ctaAnim.value,
                                footerProgress = footerAnim.value,
                                liftPx = liftPx,
                                onUsernameChange = { username = it },
                                onPasswordChange = { password = it },
                                onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                onSetMode = {
                                    focusManager.clearFocus()
                                    onSetMode(it)
                                },
                                onMoveFocusDown = { focusManager.moveFocus(FocusDirection.Down) },
                                onSubmit = submitAction
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 400.dp)
                                .padding(bottom = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BrandLockupHeader(
                                mode = mode,
                                centered = true,
                                iconSize = 52.dp,
                                wordmarkHeight = 40.dp,
                                logoProgress = logoAnim.value,
                                taglineProgress = taglineAnim.value,
                                liftPx = liftPx,
                                reduceMotion = reduceMotion
                            )

                            Spacer(modifier = Modifier.height(44.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = errorShakeX.value
                                    }
                            ) {
                                MinimalPillLoginForm(
                                    mode = mode,
                                    username = username,
                                    password = password,
                                    passwordVisible = passwordVisible,
                                    buttonState = buttonState,
                                    errorMsg = errorMsg,
                                    successMsg = successMsg,
                                    reduceMotion = reduceMotion,
                                    userProgress = userFieldAnim.value,
                                    passProgress = passFieldAnim.value,
                                    forgotProgress = forgotAnim.value,
                                    ctaProgress = ctaAnim.value,
                                    footerProgress = footerAnim.value,
                                    liftPx = liftPx,
                                    onUsernameChange = { username = it },
                                    onPasswordChange = { password = it },
                                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                    onSetMode = {
                                        focusManager.clearFocus()
                                        onSetMode(it)
                                    },
                                    onMoveFocusDown = { focusManager.moveFocus(FocusDirection.Down) },
                                    onSubmit = submitAction
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandLockupHeader(
    mode: LoginMode,
    centered: Boolean,
    iconSize: Dp,
    wordmarkHeight: Dp,
    logoProgress: Float,
    taglineProgress: Float,
    liftPx: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.graphicsLayer {
                alpha = logoProgress.coerceIn(0f, 1f)
                val s = 0.92f + 0.08f * logoProgress
                scaleX = s
                scaleY = s
                translationY = (1f - logoProgress) * liftPx * 0.8f
            }
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 0.75.dp,
                        color = if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.borderHighlight.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.piflix_icon_card),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize()
                )
            }

            PiFlixWordmark(
                height = wordmarkHeight,
                tint = colors.wordmarkTint
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(MotionTokens.ReducedFadeMs)) togetherWith fadeOut(tween(MotionTokens.ReducedFadeMs))
                } else {
                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                        (fadeOut(tween(120)) +
                            slideOutVertically(tween(120)) { -it / 5 })
                }
            },
            label = "loginTaglineMode",
            modifier = Modifier.graphicsLayer {
                alpha = taglineProgress.coerceIn(0f, 1f)
                translationY = (1f - taglineProgress) * liftPx * 0.65f
            }
        ) { currentMode ->
            Text(
                text = when (currentMode) {
                    LoginMode.LOGIN -> stringResource(R.string.brand_tagline)
                    LoginMode.REGISTER -> "Request listener access"
                    LoginMode.FORGOT_PASSWORD -> "Reset your password"
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = colors.textPrimary,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            )
        }
    }
}

@Composable
private fun MinimalPillLoginForm(
    mode: LoginMode,
    username: String,
    password: String,
    passwordVisible: Boolean,
    buttonState: SubmitVisualState,
    errorMsg: String?,
    successMsg: String?,
    reduceMotion: Boolean,
    userProgress: Float,
    passProgress: Float,
    forgotProgress: Float,
    ctaProgress: Float,
    footerProgress: Float,
    liftPx: Float,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onSetMode: (LoginMode) -> Unit,
    onMoveFocusDown: () -> Unit,
    onSubmit: () -> Unit
) {
    val colors = PiFlixTheme.colors
    val pillShape = RoundedCornerShape(50)
    val fieldsEnabled = buttonState == SubmitVisualState.IDLE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = if (reduceMotion) tween(MotionTokens.ReducedFadeMs)
                else spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val pillFieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.cardSurface,
            unfocusedContainerColor = colors.cardSurface,
            disabledContainerColor = colors.cardSurface.copy(alpha = 0.65f),
            focusedBorderColor = colors.textPrimary,
            unfocusedBorderColor = if (colors.isDark) Color.Transparent else colors.borderHighlight.copy(alpha = 0.30f),
            disabledBorderColor = Color.Transparent,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            disabledTextColor = colors.textMuted,
            focusedLeadingIconColor = colors.textPrimary,
            unfocusedLeadingIconColor = colors.textMuted,
            focusedPlaceholderColor = colors.textDim,
            unfocusedPlaceholderColor = colors.textMuted,
            cursorColor = colors.textPrimary
        )

        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.username_label),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(20.dp)
                )
            },
            singleLine = true,
            enabled = fieldsEnabled,
            colors = pillFieldColors,
            shape = pillShape,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = if (mode == LoginMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { onMoveFocusDown() },
                onDone = { onSubmit() }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    alpha = userProgress.coerceIn(0f, 1f)
                    translationY = (1f - userProgress) * liftPx
                }
                .testTag("login_username_input")
        )

        AnimatedVisibility(
            visible = mode != LoginMode.FORGOT_PASSWORD,
            enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = passProgress.coerceIn(0f, 1f)
                        translationY = (1f - passProgress) * liftPx
                    }
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.password_label),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(20.dp)
                        )
                    },
                    singleLine = true,
                    enabled = fieldsEnabled,
                    colors = pillFieldColors,
                    shape = pillShape,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = onTogglePasswordVisible,
                            enabled = fieldsEnabled,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .defaultMinSize(48.dp, 48.dp)
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmit() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("login_password_input")
                )
            }
        }

        // Right-aligned Forgot password link directly beneath password pill
        if (mode == LoginMode.LOGIN) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = forgotProgress.coerceIn(0f, 1f)
                        translationY = (1f - forgotProgress) * (liftPx * 0.6f)
                    },
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = fieldsEnabled) { onSetMode(LoginMode.FORGOT_PASSWORD) }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Forgot password?",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = colors.textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        } else {
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Inline feedback banners (flat hairline style)
        AnimatedVisibility(
            visible = !errorMsg.isNullOrBlank(),
            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(100))
        ) {
            Column {
                StatusBanner(
                    message = errorMsg.orEmpty(),
                    tint = colors.accentCrimson,
                    isError = true
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AnimatedVisibility(
            visible = !successMsg.isNullOrBlank(),
            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(100))
        ) {
            Column {
                StatusBanner(
                    message = successMsg.orEmpty(),
                    tint = colors.accentGreen,
                    isError = false
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Dark monochrome morphing pill CTA button (capsule -> spinner circle -> checkmark circle)
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = ctaProgress.coerceIn(0f, 1f)
                translationY = (1f - ctaProgress) * liftPx
                val s = 0.94f + 0.06f * ctaProgress
                scaleX = s
                scaleY = s
            }
        ) {
            MorphingSubmitPillButton(
                mode = mode,
                state = buttonState,
                reduceMotion = reduceMotion,
                onClick = onSubmit
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Clean centered footer switch link directly beneath the pill button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = footerProgress.coerceIn(0f, 1f)
                    translationY = (1f - footerProgress) * (liftPx * 0.6f)
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (mode) {
                LoginMode.LOGIN -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = fieldsEnabled) { onSetMode(LoginMode.REGISTER) }
                            .padding(horizontal = 10.dp)
                            .testTag("login_mode_register")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "New user? ",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textMuted
                            )
                            Text(
                                text = "Request access",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
                LoginMode.REGISTER -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = fieldsEnabled) { onSetMode(LoginMode.LOGIN) }
                            .padding(horizontal = 10.dp)
                            .testTag("login_mode_signin")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Already have an account? ",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textMuted
                            )
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
                LoginMode.FORGOT_PASSWORD -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = fieldsEnabled) { onSetMode(LoginMode.LOGIN) }
                            .padding(horizontal = 10.dp)
                            .testTag("login_mode_signin")
                    ) {
                        Text(
                            text = "Back to Sign In",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingSubmitPillButton(
    mode: LoginMode,
    state: SubmitVisualState,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val colors = PiFlixTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val isCompact = state != SubmitVisualState.IDLE
    val buttonWidth by animateDpAsState(
        targetValue = if (isCompact) 54.dp else 224.dp,
        animationSpec = if (reduceMotion) tween(MotionTokens.ReducedFadeMs)
        else spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "loginPillWidth"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && state == SubmitVisualState.IDLE && !reduceMotion) 0.96f else 1f,
        animationSpec = MotionTokens.TactileSpring,
        label = "loginPillPressScale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (state == SubmitVisualState.SUCCESS) colors.accentGreen else colors.textPrimary,
        animationSpec = tween(if (reduceMotion) MotionTokens.ReducedFadeMs else 220, easing = FastOutSlowInEasing),
        label = "loginPillContainerColor"
    )
    val contentColor = if (state == SubmitVisualState.SUCCESS) Color.White else colors.canvasBg

    Surface(
        onClick = onClick,
        enabled = state == SubmitVisualState.IDLE,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .width(buttonWidth)
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("login_submit_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = state to mode,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(MotionTokens.ReducedFadeMs)) togetherWith fadeOut(tween(MotionTokens.ReducedFadeMs))
                    } else {
                        fadeIn(tween(170, delayMillis = 50)) togetherWith fadeOut(tween(110))
                    }
                },
                label = "loginPillInnerState"
            ) { (visual, currentMode) ->
                when (visual) {
                    SubmitVisualState.IDLE -> Text(
                        text = when (currentMode) {
                            LoginMode.LOGIN -> "LOGIN"
                            LoginMode.REGISTER -> "REQUEST ACCESS"
                            LoginMode.FORGOT_PASSWORD -> "RESET PASSWORD"
                        },
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        ),
                        color = contentColor
                    )
                    SubmitVisualState.LOADING -> CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    SubmitVisualState.SUCCESS -> AnimatedCheckmark(
                        color = contentColor,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedCheckmark(
    color: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
    }

    Canvas(modifier = modifier) {
        val fullPath = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.82f, size.height * 0.28f)
        }
        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val drawPath = Path()
        measure.getSegment(0f, measure.length * progress.value, drawPath, true)
        drawPath(
            path = drawPath,
            color = color,
            style = Stroke(
                width = 2.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun StatusBanner(
    message: String,
    tint: Color,
    isError: Boolean
) {
    Surface(
        color = tint.copy(alpha = 0.09f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                color = tint,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CheckingSessionView(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            alpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.graphicsLayer { this.alpha = alpha.value }
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(0.75.dp, colors.borderHighlight, RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.piflix_icon_card),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        PiFlixWordmark(height = 44.dp, tint = colors.wordmarkTint)
        Spacer(modifier = Modifier.height(22.dp))
        CircularProgressIndicator(
            color = colors.textPrimary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(26.dp)
        )
    }
}

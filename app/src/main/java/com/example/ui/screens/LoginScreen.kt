package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.PiFlixWordmark
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkDimInk
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkLiveGreen
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurfaceCard
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightInk
import com.example.ui.theme.LightMutedInk
import com.example.ui.theme.LightOutline
import com.example.ui.theme.PiFlixCopperHover
import com.example.ui.theme.PiFlixCrimson
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.LoginMode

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
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val unauth = authState as? AuthUiState.Unauthenticated
    val isSubmitting = unauth?.isSubmitting == true
    val errorMsg = unauth?.errorMessage
    val successMsg = unauth?.successMessage
    val mode = unauth?.mode ?: LoginMode.LOGIN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .imePadding()
    ) {
        // Subtle architectural dot grid on the warm ivory upper stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 22.dp.toPx()
            val dotRadius = 1.35.dp.toPx()
            var y = stepPx * 0.5f
            while (y < size.height) {
                var x = stepPx * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = LightOutline,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    x += stepPx
                }
                y += stepPx
            }
        }

        if (authState is AuthUiState.Checking) {
            AnimatedEntranceItem(
                index = 0,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.piflix_icon_card),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, LightOutline, RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PiFlixWordmark(height = 46.dp, tint = LightInk)
                    Spacer(modifier = Modifier.height(22.dp))
                    CircularProgressIndicator(color = PiFlixCrimson)
                }
            }
            return@Box
        }

        val density = LocalDensity.current
        val logoProgress = remember { Animatable(0f) }
        val sheetProgress = remember { Animatable(0f) }
        val formHeaderProgress = remember { Animatable(0f) }
        val formFieldsProgress = remember { Animatable(0f) }
        val formCtaProgress = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            launch {
                logoProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(90)
                sheetProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = 220f
                    )
                )
            }
            launch {
                delay(200)
                formHeaderProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(260)
                formFieldsProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(330)
                formCtaProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slideDistancePx = with(density) { (maxHeight * 0.72f).toPx().coerceAtLeast(360f) }
            val fieldLiftPx = with(density) { 22.dp.toPx() }
            val logoLiftPx = with(density) { 18.dp.toPx() }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Upper Light Ivory Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.36f)
                        .defaultMinSize(minHeight = 168.dp)
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    if (onToggleTheme != null) {
                        Box(modifier = Modifier.align(Alignment.TopEnd)) {
                            PiFlixThemeSwitch(isDark = isDarkTheme, onToggle = onToggleTheme)
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                val p = logoProgress.value
                                alpha = p
                                val s = 0.90f + 0.10f * p
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * logoLiftPx
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.piflix_icon_card),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, LightOutline, RoundedCornerShape(14.dp))
                            )
                            PiFlixWordmark(height = 38.dp, tint = LightInk)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your music. Your flow.",
                            style = MaterialTheme.typography.labelLarge,
                            color = LightMutedInk
                        )
                    }
                }

                // Lower Opaque Obsidian Rounded Sheet sliding cleanly up from below
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.64f)
                        .graphicsLayer {
                            val p = sheetProgress.value
                            translationY = (1f - p) * slideDistancePx
                            alpha = (p * 1.4f).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxSize(),
                        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                        color = DarkBackground,
                        border = BorderStroke(1.dp, DarkOutline)
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                            .animateContentSize(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AnimatedContent(
                                targetState = mode,
                                transitionSpec = {
                                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                                        (fadeOut(tween(150)) +
                                            slideOutVertically(tween(150)) { -it / 5 })
                                },
                                label = "loginModeHeading",
                                modifier = Modifier.graphicsLayer {
                                    val p = formHeaderProgress.value
                                    alpha = p
                                    translationY = (1f - p) * fieldLiftPx
                                }
                            ) { currentMode ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val heading = buildAnnotatedString {
                                        when (currentMode) {
                                            LoginMode.LOGIN -> {
                                                withStyle(SpanStyle(color = DarkMutedInk, fontWeight = FontWeight.Normal)) {
                                                    append("Welcome ")
                                                }
                                                withStyle(SpanStyle(color = DarkInk, fontWeight = FontWeight.Bold)) {
                                                    append("back")
                                                }
                                            }
                                            LoginMode.REGISTER -> {
                                                withStyle(SpanStyle(color = DarkMutedInk, fontWeight = FontWeight.Normal)) {
                                                    append("Request ")
                                                }
                                                withStyle(SpanStyle(color = DarkInk, fontWeight = FontWeight.Bold)) {
                                                    append("access")
                                                }
                                            }
                                            LoginMode.FORGOT_PASSWORD -> {
                                                withStyle(SpanStyle(color = DarkMutedInk, fontWeight = FontWeight.Normal)) {
                                                    append("Reset ")
                                                }
                                                withStyle(SpanStyle(color = DarkInk, fontWeight = FontWeight.Bold)) {
                                                    append("password")
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = heading,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 30.sp,
                                            lineHeight = 36.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = when (currentMode) {
                                            LoginMode.LOGIN -> "Sign in to stream your personal Pflix Music library."
                                            LoginMode.REGISTER -> "Submit your account details to request listener access."
                                            LoginMode.FORGOT_PASSWORD -> "Enter your username to send a password reset request."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkMutedInk
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            val pillFieldColors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkSurfaceCard,
                                unfocusedContainerColor = DarkSurfaceCard,
                                disabledContainerColor = DarkSurfaceCard,
                                focusedBorderColor = PiFlixCrimson,
                                unfocusedBorderColor = DarkOutline,
                                disabledBorderColor = DarkOutline,
                                focusedTextColor = DarkInk,
                                unfocusedTextColor = DarkInk,
                                disabledTextColor = DarkMutedInk,
                                focusedLeadingIconColor = PiFlixCrimson,
                                unfocusedLeadingIconColor = DarkDimInk,
                                focusedPlaceholderColor = DarkDimInk,
                                unfocusedPlaceholderColor = DarkMutedInk,
                                cursorColor = PiFlixCrimson
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val p = formFieldsProgress.value
                                        alpha = p
                                        translationY = (1f - p) * fieldLiftPx
                                    }
                            ) {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.username_label),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    singleLine = true,
                                    enabled = !isSubmitting,
                                    colors = pillFieldColors,
                                    shape = CircleShape,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        capitalization = KeyboardCapitalization.None,
                                        autoCorrectEnabled = false,
                                        imeAction = if (mode == LoginMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                        onDone = {
                                            if (!isSubmitting) {
                                                focusManager.clearFocus()
                                                if (mode == LoginMode.FORGOT_PASSWORD) {
                                                    onForgotPassword(username)
                                                }
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_username_input")
                                )

                                AnimatedVisibility(
                                    visible = mode != LoginMode.FORGOT_PASSWORD,
                                    enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
                                ) {
                                    Column {
                                        Spacer(modifier = Modifier.height(14.dp))

                                        OutlinedTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            placeholder = {
                                                Text(
                                                    text = stringResource(R.string.password_label),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            enabled = !isSubmitting,
                                            colors = pillFieldColors,
                                            shape = CircleShape,
                                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = { passwordVisible = !passwordVisible },
                                                    modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                        tint = DarkMutedInk
                                                    )
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    if (!isSubmitting) {
                                                        focusManager.clearFocus()
                                                        if (mode == LoginMode.REGISTER) {
                                                            onRegister(username, password)
                                                        } else {
                                                            onLogin(username, password)
                                                        }
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_password_input")
                                        )
                                    }
                                }
                            }

                            if (mode == LoginMode.LOGIN) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Text(
                                        text = "Forgot password?",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PiFlixCopperHover,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetMode(LoginMode.FORGOT_PASSWORD) }
                                            .padding(horizontal = 8.dp, vertical = 14.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            AnimatedVisibility(
                                visible = !errorMsg.isNullOrBlank(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    Surface(
                                        color = DarkSurfaceCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, PiFlixCrimson),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = errorMsg.orEmpty(),
                                            color = PiFlixCrimson,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }

                            AnimatedVisibility(
                                visible = !successMsg.isNullOrBlank(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    Surface(
                                        color = DarkSurfaceCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, DarkLiveGreen),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = successMsg.orEmpty(),
                                            color = DarkLiveGreen,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    when (mode) {
                                        LoginMode.LOGIN -> onLogin(username, password)
                                        LoginMode.REGISTER -> onRegister(username, password)
                                        LoginMode.FORGOT_PASSWORD -> onForgotPassword(username)
                                    }
                                },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PiFlixCrimson,
                                    contentColor = Color.White,
                                    disabledContainerColor = DarkOutline,
                                    disabledContentColor = DarkMutedInk
                                ),
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .graphicsLayer {
                                        val p = formCtaProgress.value
                                        alpha = p
                                        translationY = (1f - p) * fieldLiftPx
                                        val s = 0.96f + 0.04f * p
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .testTag("login_submit_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Please wait...",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                } else {
                                    Text(
                                        text = when (mode) {
                                            LoginMode.LOGIN -> "Sign In"
                                            LoginMode.REGISTER -> "Request Access"
                                            LoginMode.FORGOT_PASSWORD -> "Reset Password"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        // Bottom Mode Switch Footer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (mode) {
                                LoginMode.LOGIN -> {
                                    Text(
                                        text = "New to Pflix Music? ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkMutedInk
                                    )
                                    Text(
                                        text = "Request Access",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DarkInk,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetMode(LoginMode.REGISTER) }
                                            .padding(horizontal = 4.dp, vertical = 14.dp)
                                    )
                                }
                                LoginMode.REGISTER, LoginMode.FORGOT_PASSWORD -> {
                                    Text(
                                        text = "Already have an account? ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkMutedInk
                                    )
                                    Text(
                                        text = "Sign In",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DarkInk,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetMode(LoginMode.LOGIN) }
                                            .padding(horizontal = 4.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

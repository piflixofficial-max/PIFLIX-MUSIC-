package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.ClayPanel
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.PiFlixWordmark
import com.example.ui.components.TerminalBadge
import com.example.ui.theme.PiFlixTheme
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
    val colors = PiFlixTheme.colors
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
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        colors.accentCopper.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                        colors.canvasBg
                    ),
                    radius = 1250f
                )
            )
            .safeDrawingPadding()
            .imePadding()
    ) {
        if (onToggleTheme != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                PiFlixThemeSwitch(isDark = isDarkTheme, onToggle = onToggleTheme)
            }
        }

        if (authState is AuthUiState.Checking) {
            AnimatedEntranceItem(
                index = 0,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PiFlixWordmark(height = 52.dp)
                    Spacer(modifier = Modifier.height(20.dp))
                    CircularProgressIndicator(color = colors.accentCrimson)
                }
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedEntranceItem(index = 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.piflix_icon_card),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    PiFlixWordmark(height = 46.dp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedEntranceItem(index = 1) {
                ClayPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                    ) {
                        // Top accent bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(colors.accentCrimson, colors.accentCopperBright)
                                    )
                                )
                        )

                        Column(modifier = Modifier.padding(24.dp)) {
                            // Title based on mode
                            Text(
                                text = when (mode) {
                                    LoginMode.LOGIN -> "Sign In"
                                    LoginMode.REGISTER -> "Request Access"
                                    LoginMode.FORGOT_PASSWORD -> "Forgot Password"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.backgroundDeep,
                                unfocusedContainerColor = colors.backgroundDeep,
                                focusedBorderColor = colors.accentPrimary,
                                unfocusedBorderColor = colors.borderHighlight,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedLabelColor = colors.accentPrimary,
                                unfocusedLabelColor = colors.textMuted,
                                cursorColor = colors.accentPrimary
                            )

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text(stringResource(R.string.username_label)) },
                                singleLine = true,
                                enabled = !isSubmitting,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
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

                            if (mode != LoginMode.FORGOT_PASSWORD) {
                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.password_label)) },
                                    singleLine = true,
                                    enabled = !isSubmitting,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = null,
                                                tint = colors.textMuted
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

                            AnimatedVisibility(
                                visible = !errorMsg.isNullOrBlank(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    TerminalBadge(
                                        text = errorMsg.orEmpty(),
                                        accent = colors.accentCrimson,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !successMsg.isNullOrBlank(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    TerminalBadge(
                                        text = successMsg.orEmpty(),
                                        accent = Color(0xFF4CAF50),
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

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
                                    containerColor = colors.accentCrimson,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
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
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                } else {
                                    Text(
                                        text = when (mode) {
                                            LoginMode.LOGIN -> "Sign In"
                                            LoginMode.REGISTER -> "Request Access"
                                            LoginMode.FORGOT_PASSWORD -> "Reset Password"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Mode switching links
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when (mode) {
                                    LoginMode.LOGIN -> {
                                        Row(modifier = Modifier.padding(4.dp)) {
                                            Text(
                                                text = "New user? ",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textMuted
                                            )
                                            Text(
                                                text = "Request Access",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.accentPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { onSetMode(LoginMode.REGISTER) }
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Forgot password?",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.accentPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .clickable { onSetMode(LoginMode.FORGOT_PASSWORD) }
                                        )
                                    }
                                    LoginMode.REGISTER, LoginMode.FORGOT_PASSWORD -> {
                                        Row(modifier = Modifier.padding(4.dp)) {
                                            Text(
                                                text = "Already have an account? ",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textMuted
                                            )
                                            Text(
                                                text = "Sign In",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.accentPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { onSetMode(LoginMode.LOGIN) }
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
}

package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PasswordStrengthIndicator
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.viewmodel.LenoViewModel

enum class OnboardingStep {
    WELCOME_GOOGLE,
    FINISH_PROFILE,
    LOGIN,
    FORGOT_PASSWORD
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AuthScreen(
    viewModel: LenoViewModel,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var currentStep by remember { mutableStateOf(OnboardingStep.WELCOME_GOOGLE) }

    // New cloud profile customization (after Google Sign-In)
    var fullNameInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("") }
    var showStatePickerDialog by remember { mutableStateOf(false) }
    var generatedLinoId by remember { mutableStateOf("") }
    var signedInUserSnapshot by remember { mutableStateOf<com.example.data.entity.UserEntity?>(null) }
    var suggestedUsernames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingSuggestions by remember { mutableStateOf(false) }
    var isCheckingUsername by remember { mutableStateOf(false) }
    var usernameAvailabilityError by remember { mutableStateOf<String?>(null) }
    var usernameIsAvailable by remember { mutableStateOf(false) }

    // Login screen inputs (for returning legacy password / recovery users)
    var loginIdentifierInput by remember { mutableStateOf("") }
    var loginPasswordInput by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Account recovery inputs
    var recoverIdentifierInput by remember { mutableStateOf("") }
    var recoverHintInput by remember { mutableStateOf("") }
    var recoverNewPasswordInput by remember { mutableStateOf("") }
    var recoverPasswordVisible by remember { mutableStateOf(false) }

    // Legal dialog
    var showLegalDialog by remember { mutableStateOf(false) }

    // Common states
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    fun handleGoogleFirebaseUser(firebaseUser: com.google.firebase.auth.FirebaseUser) {
        viewModel.completeGoogleSignInWithStatus(firebaseUser) { result, isNewAccount ->
            viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
            isLoading = false
            if (result.isSuccess) {
                val user = result.getOrNull()
                if (isNewAccount && user != null) {
                    signedInUserSnapshot = user
                    fullNameInput = user.displayName
                    selectedState = user.stateLocation
                    generatedLinoId = user.linoId
                    errorMessage = null
                    val isOwnerBootstrap = user.username.equals("officialjaiby", ignoreCase = true)
                    usernameInput = if (isOwnerBootstrap) user.username else ""
                    suggestedUsernames = emptyList()
                    isLoadingSuggestions = !isOwnerBootstrap
                    isCheckingUsername = false
                    usernameAvailabilityError = null
                    usernameIsAvailable = isOwnerBootstrap
                    currentStep = OnboardingStep.FINISH_PROFILE
                    if (!isOwnerBootstrap) {
                        viewModel.suggestAvailableUsernames(
                            displayName = user.displayName,
                            email = user.googleEmail.ifBlank { user.email },
                            excludeUserId = user.userId,
                            count = 2
                        ) { list ->
                            suggestedUsernames = list
                            isLoadingSuggestions = false
                        }
                    }
                } else {
                    Toast.makeText(context, "Signed in with Google ✓", Toast.LENGTH_SHORT).show()
                    onAuthSuccess()
                }
            } else {
                errorMessage = result.exceptionOrNull()?.message ?: "Failed to complete Google sign-in."
            }
        }
    }

    fun launchBrowserGoogleSignIn() {
        if (!com.example.util.NetworkUtils.isNetworkAvailable(context)) {
            errorMessage = "No internet connection detected. Please connect to mobile data or Wi-Fi to continue with Google."
            return
        }
        isLoading = true
        errorMessage = null
        viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = false)
        com.example.util.GoogleAuthHelper.launchGoogleSignInViaBrowser(
            context = context,
            scope = coroutineScope,
            onBeforeFirebaseSignIn = {
                viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = true)
            },
            onSignInAborted = {
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
            },
            onAuthSuccess = { firebaseUser -> handleGoogleFirebaseUser(firebaseUser) },
            onAuthError = { errMsg ->
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                isLoading = false
                errorMessage = errMsg
            },
            onAuthCancelled = {
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                isLoading = false
                errorMessage = "Browser Google Sign-In was closed before finishing. Please try again."
            }
        )
    }

    fun launchRealGoogleSignIn() {
        if (!com.example.util.NetworkUtils.isNetworkAvailable(context)) {
            errorMessage = "No internet connection detected. Please connect to mobile data or Wi-Fi to continue with Google."
            return
        }
        isLoading = true
        errorMessage = null
        viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = false)
        com.example.util.GoogleAuthHelper.launchGoogleSignIn(
            context = context,
            scope = coroutineScope,
            onBeforeFirebaseSignIn = {
                viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = true)
            },
            onSignInAborted = {
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
            },
            onAuthSuccess = { firebaseUser -> handleGoogleFirebaseUser(firebaseUser) },
            onAuthError = { errMsg ->
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                isLoading = false
                errorMessage = errMsg
            },
            onAuthCancelled = {
                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                isLoading = false
            },
            onAuthCancelledWithReason = { reason ->
                errorMessage = if (reason.isBlank()) {
                    "Google's popup closed before finishing. Tap \"Sign in with Google in Browser\" below to continue."
                } else {
                    "Google's popup closed ($reason). Tap \"Sign in with Google in Browser\" below to continue."
                }
            }
        )
    }

    LaunchedEffect(currentStep, usernameInput, signedInUserSnapshot?.userId) {
        if (currentStep != OnboardingStep.FINISH_PROFILE) return@LaunchedEffect
        val clean = usernameInput.trim().removePrefix("@").lowercase()
        if (clean.isBlank()) {
            isCheckingUsername = false
            usernameAvailabilityError = null
            usernameIsAvailable = false
            return@LaunchedEffect
        }
        if (clean.length < 3) {
            isCheckingUsername = false
            usernameIsAvailable = false
            usernameAvailabilityError = "Username must be at least 3 characters."
            return@LaunchedEffect
        }
        if (!clean.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
            isCheckingUsername = false
            usernameIsAvailable = false
            usernameAvailabilityError = "Use only letters, numbers, underscores (_) or periods (.)."
            return@LaunchedEffect
        }
        isCheckingUsername = true
        usernameAvailabilityError = null
        usernameIsAvailable = false
        kotlinx.coroutines.delay(350L)
        viewModel.checkUsernameAvailable(
            username = clean,
            excludeUserId = signedInUserSnapshot?.userId
        ) { res ->
            if (usernameInput.trim().removePrefix("@").lowercase() == clean) {
                isCheckingUsername = false
                if (res.isSuccess) {
                    usernameIsAvailable = true
                    usernameAvailabilityError = null
                } else {
                    usernameIsAvailable = false
                    usernameAvailabilityError = res.exceptionOrNull()?.message ?: "Username is already taken."
                }
            }
        }
    }

    BackHandler(enabled = currentStep != OnboardingStep.WELCOME_GOOGLE && !isLoading) {
        errorMessage = null
        when (currentStep) {
            OnboardingStep.LOGIN -> currentStep = OnboardingStep.WELCOME_GOOGLE
            OnboardingStep.FORGOT_PASSWORD -> currentStep = OnboardingStep.LOGIN
            OnboardingStep.FINISH_PROFILE -> {
                viewModel.logout {
                    signedInUserSnapshot = null
                    usernameInput = ""
                    suggestedUsernames = emptyList()
                    currentStep = OnboardingStep.WELCOME_GOOGLE
                }
            }
            OnboardingStep.WELCOME_GOOGLE -> Unit
        }
    }



    // Automatic safety watchdog to guarantee loading spinner never hangs indefinitely
    LaunchedEffect(isLoading) {
        if (isLoading) {
            kotlinx.coroutines.delay(20000)
            if (isLoading) {
                isLoading = false
                if (errorMessage == null) {
                    errorMessage = "Unable to connect to server. Please check your internet connection."
                }
            }
        }
    }

    val brandOrange = MaterialTheme.colorScheme.primary
    val brandBg = MaterialTheme.colorScheme.background
    val inputBg = MaterialTheme.colorScheme.surfaceVariant
    val inputBorder = MaterialTheme.colorScheme.outlineVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val isSmallScreenAuth = com.example.util.isSmallScreen()
    val authTitleSize = if (isSmallScreenAuth) 22.sp else 28.sp
    val authTitleLineHeight = if (isSmallScreenAuth) 28.sp else 34.sp
    val authTitleSpacer = if (isSmallScreenAuth) 18.dp else 32.dp
    val authButtonHeight = if (isSmallScreenAuth) 50.dp else 58.dp

    val isDarkAuthBg = LocalLenoDarkTheme.current
    val authGlowColor = LenoPrimary.copy(alpha = if (isDarkAuthBg) 0.16f else 0.10f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brandBg)
            .drawBehind {
                val glowCenter = Offset(size.width * 0.5f, size.height * 0.14f)
                val glowRadius = size.minDimension * 0.72f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(authGlowColor, Color.Transparent),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = com.example.util.MaxFormWidth)
                .imePadding()
                .padding(horizontal = if (isSmallScreenAuth) 16.dp else 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ==========================================
            // TOP BAR: LINO LOGO & NAVIGATION
            // ==========================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                // Back button in secondary flows
                if (currentStep == OnboardingStep.LOGIN ||
                    currentStep == OnboardingStep.FORGOT_PASSWORD
                ) {
                    IconButton(
                        onClick = {
                            errorMessage = null
                            currentStep = when (currentStep) {
                                OnboardingStep.LOGIN -> OnboardingStep.WELCOME_GOOGLE
                                OnboardingStep.FORGOT_PASSWORD -> OnboardingStep.LOGIN
                                else -> OnboardingStep.WELCOME_GOOGLE
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Leno Logo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_official_leno_avatar),
                        contentDescription = "Leno Logo",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "LENO",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = textPrimary,
                        letterSpacing = 3.sp
                    )
                }

                // Quick Light/Dark mode toggle button in low-light environments
                val isDarkAuth = LocalLenoDarkTheme.current
                IconButton(
                    onClick = { viewModel.toggleLightDarkTheme(isDarkAuth) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .testTag("auth_theme_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isDarkAuth) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkAuth) "Switch to light mode" else "Switch to dark mode",
                        tint = if (isDarkAuth) MaterialTheme.colorScheme.secondary else textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // ==========================================
            // MIDDLE: ONE QUESTION & ONE INPUT
            // ==========================================
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "step_content"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        when (step) {
                            // -------------------------------------------------------------
                            // WELCOME: LENO APP BENEFITS & GOOGLE SIGN-IN
                            // -------------------------------------------------------------
                            OnboardingStep.WELCOME_GOOGLE -> {
                                Text(
                                    text = "One account for everything",
                                    fontSize = authTitleSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = authTitleLineHeight
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "One account for your Classes, Chat, and Community. Sign in with Google to create or restore your Leno account. Every friend, student, and teacher can find and message you right away.",
                                    fontSize = 14.5.sp,
                                    color = textSecondary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 21.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = inputBg.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, inputBorder.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        val highlights = listOf(
                                            "Classes" to "Learn with your class",
                                            "Chat" to "Talk with classmates",
                                            "Community" to "Meet people like you"
                                        )
                                        val checkTint = if (isDarkAuthBg) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            brandOrange
                                        }
                                        highlights.forEach { (featureTitle, featureDesc) ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = checkTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = buildAnnotatedString {
                                                        withStyle(
                                                            SpanStyle(
                                                                fontWeight = FontWeight.Bold,
                                                                color = textPrimary
                                                            )
                                                        ) {
                                                            append(featureTitle)
                                                        }
                                                        withStyle(
                                                            SpanStyle(
                                                                color = textSecondary
                                                            )
                                                        ) {
                                                            append(" — $featureDesc")
                                                        }
                                                    },
                                                    fontSize = 14.sp,
                                                    lineHeight = 20.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // -------------------------------------------------------------
                            // CHOOSE USERNAME AFTER FIRST GOOGLE SIGN-IN
                            // -------------------------------------------------------------
                            OnboardingStep.FINISH_PROFILE -> {
                                val isOwnerBootstrap = signedInUserSnapshot?.username.equals("officialjaiby", ignoreCase = true)

                                Text(
                                    text = "Choose your username",
                                    fontSize = authTitleSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = authTitleLineHeight
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Pick how friends, students, and teachers find you on Leno. You'll get your Leno ID right after.",
                                    fontSize = 14.sp,
                                    color = textSecondary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { raw ->
                                        if (!isOwnerBootstrap) {
                                            usernameInput = raw.removePrefix("@").lowercase().replace(" ", "")
                                            errorMessage = null
                                        }
                                    },
                                    enabled = !isOwnerBootstrap,
                                    label = { Text("Username") },
                                    placeholder = {
                                        Text(
                                            text = "e.g. amina_bello",
                                            color = textSecondary
                                        )
                                    },
                                    leadingIcon = {
                                        Text(
                                            text = "@",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        when {
                                            isCheckingUsername -> {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = brandOrange
                                                )
                                            }
                                            usernameIsAvailable -> {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Username available",
                                                    tint = if (isDarkAuthBg) MaterialTheme.colorScheme.secondary else brandOrange,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            usernameAvailabilityError != null -> {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = "Username unavailable",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    },
                                    isError = usernameAvailabilityError != null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("step2_username_input")
                                )

                                // Live availability status
                                val cleanTyped = usernameInput.trim().removePrefix("@").lowercase()
                                if (cleanTyped.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .testTag("username_availability_status"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val statusText = when {
                                            isCheckingUsername -> "Checking availability..."
                                            usernameIsAvailable -> "@$cleanTyped is available"
                                            usernameAvailabilityError != null -> usernameAvailabilityError!!
                                            else -> ""
                                        }
                                        val statusColor = when {
                                            isCheckingUsername -> textSecondary
                                            usernameIsAvailable -> if (isDarkAuthBg) MaterialTheme.colorScheme.secondary else brandOrange
                                            usernameAvailabilityError != null -> MaterialTheme.colorScheme.error
                                            else -> textSecondary
                                        }
                                        if (statusText.isNotBlank()) {
                                            Text(
                                                text = statusText,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = statusColor
                                            )
                                        }
                                    }
                                }

                                // 1-2 Pre-checked username suggestions
                                if (!isOwnerBootstrap && (isLoadingSuggestions || suggestedUsernames.isNotEmpty())) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Suggested usernames",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textSecondary,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                        if (isLoadingSuggestions) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = inputBg.copy(alpha = 0.65f),
                                                border = BorderStroke(1.dp, inputBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = brandOrange
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = "Finding available usernames...",
                                                        fontSize = 13.sp,
                                                        color = textSecondary
                                                    )
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("username_suggestions_row"),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                suggestedUsernames.take(2).forEachIndexed { index, suggestion ->
                                                    val isSelected = cleanTyped == suggestion.lowercase()
                                                    val activeChipColor = if (isDarkAuthBg) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        brandOrange
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            usernameInput = suggestion
                                                            errorMessage = null
                                                        },
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isSelected) {
                                                            activeChipColor.copy(alpha = 0.16f)
                                                        } else {
                                                            inputBg
                                                        },
                                                        border = BorderStroke(
                                                            width = if (isSelected) 1.5.dp else 1.dp,
                                                            color = if (isSelected) activeChipColor else inputBorder
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("username_suggestion_$index")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.Center
                                                        ) {
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = activeChipColor,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                            }
                                                            Text(
                                                                text = "@$suggestion",
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (isSelected) activeChipColor else textPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = fullNameInput,
                                    onValueChange = {
                                        fullNameInput = it
                                        errorMessage = null
                                    },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("step1_fullname_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Surface(
                                    onClick = { showStatePickerDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = inputBg,
                                    border = BorderStroke(1.dp, inputBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("finish_profile_state_picker")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = "Nigerian State",
                                            tint = brandOrange,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = selectedState.ifBlank { "Select State in Nigeria (optional)" },
                                            color = if (selectedState.isNotBlank()) textPrimary else textSecondary,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (selectedState.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = textSecondary
                                        )
                                    }
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = errorMessage!!,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // -------------------------------------------------------------
                            // LOGIN (RETURNING USERS)
                            // -------------------------------------------------------------
                            OnboardingStep.LOGIN -> {
                                Text(
                                    text = "Welcome back",
                                    fontSize = authTitleSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(if (isSmallScreenAuth) 16.dp else 24.dp))

                                OutlinedTextField(
                                    value = loginIdentifierInput,
                                    onValueChange = {
                                        loginIdentifierInput = it
                                        errorMessage = null
                                    },
                                    placeholder = {
                                        Text(
                                            "Username, Leno ID, or Recovery Email",
                                            fontSize = 15.sp,
                                            color = textSecondary
                                        )
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    ),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .testTag("login_identifier_input")
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = loginPasswordInput,
                                    onValueChange = {
                                        loginPasswordInput = it
                                        errorMessage = null
                                    },
                                    placeholder = {
                                        Text(
                                            "Password",
                                            fontSize = 17.sp,
                                            color = textSecondary
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { loginPasswordVisible = !loginPasswordVisible },
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (loginPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (loginPasswordVisible) "Hide password" else "Show password",
                                                tint = textSecondary
                                            )
                                        }
                                    },
                                    visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    textStyle = TextStyle(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    ),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (loginIdentifierInput.isBlank() || loginPasswordInput.isBlank()) {
                                                errorMessage = "Please enter both Username/Leno ID and password."
                                                return@KeyboardActions
                                            }
                                            if (loginPasswordInput.length < 4) {
                                                errorMessage = "Password must be at least 4 characters."
                                                return@KeyboardActions
                                            }
                                            isLoading = true
                                            errorMessage = null
                                            viewModel.loginWithLino(
                                                identifier = loginIdentifierInput.trim(),
                                                password = loginPasswordInput.trim()
                                            ) { res ->
                                                isLoading = false
                                                if (res.isSuccess) {
                                                    onAuthSuccess()
                                                } else {
                                                    errorMessage = res.exceptionOrNull()?.message ?: "Login failed. Check your credentials."
                                                }
                                            }
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .testTag("login_password_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary,
                                        modifier = Modifier
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                errorMessage = null
                                                recoverIdentifierInput = loginIdentifierInput
                                                currentStep = OnboardingStep.FORGOT_PASSWORD
                                            }
                                            .testTag("forgot_password_button")
                                    )
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = errorMessage!!,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )

                                    val cleanId = loginIdentifierInput.trim().removePrefix("@")
                                    val isCredentialErr = errorMessage!!.contains("Incorrect", ignoreCase = true) ||
                                            errorMessage!!.contains("expired", ignoreCase = true) ||
                                            errorMessage!!.contains("invalid", ignoreCase = true) ||
                                            errorMessage!!.contains("password", ignoreCase = true)
                                    if (isCredentialErr && cleanId.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = {
                                                errorMessage = null
                                                recoverIdentifierInput = cleanId
                                                currentStep = OnboardingStep.FORGOT_PASSWORD
                                            }
                                        ) {
                                            Text(
                                                text = "Reset password for @$cleanId →",
                                                color = textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // -------------------------------------------------------------
                            // FORGOT PASSWORD / ACCOUNT RECOVERY
                            // -------------------------------------------------------------
                            OnboardingStep.FORGOT_PASSWORD -> {
                                Text(
                                    text = "Recover Account",
                                    fontSize = authTitleSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Reset password for your existing account",
                                    fontSize = 14.sp,
                                    color = textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                OutlinedTextField(
                                    value = recoverIdentifierInput,
                                    onValueChange = {
                                        recoverIdentifierInput = it
                                        errorMessage = null
                                    },
                                    placeholder = {
                                        Text(
                                            "Username, Leno ID, or Recovery Email",
                                            fontSize = 15.sp,
                                            color = textSecondary
                                        )
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    ),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp)
                                        .testTag("recover_identifier_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = recoverHintInput,
                                    onValueChange = {
                                        recoverHintInput = it
                                        errorMessage = null
                                    },
                                    placeholder = {
                                        Text(
                                            "Recovery Code (REC-...) or Recovery Email *",
                                            fontSize = 14.sp,
                                            color = textSecondary
                                        )
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    ),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.None,
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp)
                                        .testTag("recover_hint_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = recoverNewPasswordInput,
                                    onValueChange = {
                                        recoverNewPasswordInput = it
                                        errorMessage = null
                                    },
                                    placeholder = {
                                        Text(
                                            "New Password (min. 6 chars)",
                                            fontSize = 16.sp,
                                            color = textSecondary
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { recoverPasswordVisible = !recoverPasswordVisible },
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (recoverPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (recoverPasswordVisible) "Hide password" else "Show password",
                                                tint = textSecondary
                                            )
                                        }
                                    },
                                    visualTransformation = if (recoverPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    textStyle = TextStyle(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    ),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = inputBg,
                                        unfocusedContainerColor = inputBg,
                                        focusedBorderColor = brandOrange,
                                        unfocusedBorderColor = inputBorder,
                                        cursorColor = brandOrange
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp)
                                        .testTag("recover_new_password_input")
                                )

                                if (recoverNewPasswordInput.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PasswordStrengthIndicator(password = recoverNewPasswordInput)
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = errorMessage!!,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // BOTTOM: LARGE CLEAR CONTINUE BUTTON
            // ==========================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (currentStep) {
                    OnboardingStep.WELCOME_GOOGLE -> {
                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("auth_google_error_banner")
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { launchRealGoogleSignIn() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(authButtonHeight)
                                .testTag("step1_google_continue_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_google_g),
                                            contentDescription = "Google",
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { launchBrowserGoogleSignIn() },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, inputBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("browser_google_signin_button")
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_google_g),
                                    contentDescription = "Google",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sign in with Google in Browser",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Already have a password?",
                                fontSize = 13.5.sp,
                                color = textSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Password Log In",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        errorMessage = null
                                        currentStep = OnboardingStep.LOGIN
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("switch_to_login_button")
                            )
                        }
                    }

                    OnboardingStep.FINISH_PROFILE -> {
                        Button(
                            onClick = {
                                val cleanName = fullNameInput.trim()
                                val cleanUname = usernameInput.trim().removePrefix("@").lowercase()
                                if (cleanUname.isBlank()) {
                                    errorMessage = "Please choose or enter a username."
                                    return@Button
                                }
                                if (cleanUname.length < 3 || !cleanUname.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                                    errorMessage = "Username must be at least 3 characters (letters, numbers, _ or .)."
                                    return@Button
                                }
                                if (usernameAvailabilityError != null) {
                                    errorMessage = usernameAvailabilityError
                                    return@Button
                                }
                                if (cleanName.isBlank()) {
                                    errorMessage = "Please enter your full name."
                                    return@Button
                                }
                                val snap = signedInUserSnapshot
                                val unchanged = snap != null &&
                                    cleanName == snap.displayName &&
                                    cleanUname == snap.username &&
                                    selectedState == snap.stateLocation
                                if (unchanged) {
                                    val finalId = generatedLinoId.ifBlank { snap?.linoId.orEmpty() }
                                    val msg = if (finalId.isNotBlank()) {
                                        "Welcome to Leno! Your Leno ID is $finalId ✓"
                                    } else {
                                        "Welcome to Leno ✓"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    if (finalId.isNotBlank()) {
                                        viewModel.showNotification("Welcome to Leno! Your Leno ID is $finalId")
                                    }
                                    onAuthSuccess()
                                } else {
                                    isLoading = true
                                    errorMessage = null
                                    viewModel.updateProfile(
                                        displayName = cleanName,
                                        username = cleanUname,
                                        bio = snap?.bio ?: "Connecting on Leno ✨",
                                        avatarUrl = snap?.avatarUrl.orEmpty(),
                                        statusMessage = snap?.statusMessage ?: "Hey there! I am using Leno.",
                                        phoneNumber = snap?.phoneNumber.orEmpty(),
                                        stateLocation = selectedState,
                                        studyTrack = snap?.studyTrack.orEmpty()
                                    ) { res ->
                                        isLoading = false
                                        if (res.isSuccess) {
                                            val updated = res.getOrNull()
                                            val finalId = updated?.linoId?.ifBlank { generatedLinoId } ?: generatedLinoId
                                            val msg = if (finalId.isNotBlank()) {
                                                "Welcome to Leno! Your Leno ID is $finalId ✓"
                                            } else {
                                                "Profile saved ✓"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            if (finalId.isNotBlank()) {
                                                viewModel.showNotification("Welcome to Leno! Your Leno ID is $finalId")
                                            }
                                            onAuthSuccess()
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.message ?: "Could not save your username. Please try another."
                                        }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(authButtonHeight)
                                .testTag("enter_lino_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = "Continue & Get Leno ID",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    OnboardingStep.LOGIN -> {
                        Button(
                            onClick = {
                                if (loginIdentifierInput.isBlank() || loginPasswordInput.isBlank()) {
                                    errorMessage = "Please enter both Username/Leno ID and password."
                                    return@Button
                                }
                                if (loginPasswordInput.length < 4) {
                                    errorMessage = "Password must be at least 4 characters."
                                    return@Button
                                }
                                isLoading = true
                                errorMessage = null
                                viewModel.loginWithLino(
                                    identifier = loginIdentifierInput.trim(),
                                    password = loginPasswordInput.trim()
                                ) { res ->
                                    isLoading = false
                                    if (res.isSuccess) {
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = res.exceptionOrNull()?.message ?: "Login failed. Check your credentials."
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(authButtonHeight)
                                .testTag("login_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = "Log In",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = inputBorder)
                            Text(
                                text = "OR",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = inputBorder)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { launchRealGoogleSignIn() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, inputBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("google_login_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_google_g),
                                contentDescription = "Google",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Continue with Google",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "New to Leno?",
                                fontSize = 14.sp,
                                color = textSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sign Up with Google",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        errorMessage = null
                                        currentStep = OnboardingStep.WELCOME_GOOGLE
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("switch_to_register_button")
                            )
                        }
                    }

                    OnboardingStep.FORGOT_PASSWORD -> {
                        Button(
                            onClick = {
                                if (recoverIdentifierInput.isBlank()) {
                                    errorMessage = "Please enter your Username, Leno ID, or Email."
                                    return@Button
                                }
                                if (recoverHintInput.isBlank()) {
                                    errorMessage = "Please enter your Backup Recovery Code (REC-...) or connected Recovery / Google Email."
                                    return@Button
                                }
                                if (recoverNewPasswordInput.trim().length < 6) {
                                    errorMessage = "New password must be at least 6 characters."
                                    return@Button
                                }
                                isLoading = true
                                errorMessage = null
                                viewModel.recoverAccount(
                                    identifier = recoverIdentifierInput.trim(),
                                    verificationHint = recoverHintInput.trim(),
                                    newPassword = recoverNewPasswordInput.trim()
                                ) { res ->
                                    isLoading = false
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Password updated successfully! Logging in...", Toast.LENGTH_SHORT).show()
                                        val recoveredUser = res.getOrNull()
                                        val loginId = recoveredUser?.linoId ?: recoverIdentifierInput.trim()
                                        viewModel.loginWithLino(
                                            identifier = loginId,
                                            password = recoverNewPasswordInput.trim()
                                        ) { loginRes ->
                                            if (loginRes.isSuccess) {
                                                onAuthSuccess()
                                            } else {
                                                loginIdentifierInput = loginId
                                                loginPasswordInput = recoverNewPasswordInput.trim()
                                                currentStep = OnboardingStep.LOGIN
                                            }
                                        }
                                    } else {
                                        errorMessage = res.exceptionOrNull()?.message ?: "Recovery failed. Account not found."
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(authButtonHeight)
                                .testTag("recover_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = "Reset Password & Log In",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = inputBorder)
                            Text(
                                text = "OR",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = inputBorder)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { launchRealGoogleSignIn() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, inputBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("google_recover_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_google_g),
                                contentDescription = "Google",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Recover with Google Account",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Remember your password?",
                                fontSize = 14.sp,
                                color = textSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Back to Log In",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        errorMessage = null
                                        currentStep = OnboardingStep.LOGIN
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("recover_back_to_login_button")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = { showLegalDialog = true },
                    modifier = Modifier.testTag("auth_privacy_terms_button")
                ) {
                    Text(
                        text = "Privacy Policy & Terms of Service",
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
            }
        }
    }

    if (showLegalDialog) {
        com.example.ui.components.LegalInfoDialog(
            onDismiss = { showLegalDialog = false }
        )
    }

    if (showStatePickerDialog) {
        com.example.ui.components.NigerianStatePickerDialog(
            selectedState = selectedState,
            onSelectState = { state ->
                selectedState = state
                showStatePickerDialog = false
            },
            onDismiss = { showStatePickerDialog = false }
        )
    }
}

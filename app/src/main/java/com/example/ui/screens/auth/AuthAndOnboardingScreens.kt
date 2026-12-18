package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.ComplianceDisclaimerBanner
import com.example.ui.components.GoldGlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianOutlinedButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldGlassRim
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverText
import com.example.ui.theme.SlateMutedText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch {
            alpha.animateTo(1f, tween(700))
        }
        delay(1250)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_vault),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.35f),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.7f),
                            ObsidianBlack.copy(alpha = 0.45f),
                            ObsidianBlack
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_crown_foreground),
                contentDescription = "Task King emblem",
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, GoldGlassRim, RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "TASK KING",
                style = MaterialTheme.typography.displayLarge,
                color = BrightGold
            )
            Text(
                text = "VERIFIED TASKS • TRANSPARENT REWARDS",
                style = MaterialTheme.typography.labelSmall,
                color = SilverText
            )
        }
    }
}

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                title = "Curated Daily & Sponsor Tasks",
                subtitle = "Complete daily check-ins, educational quizzes, community missions, and verified sponsor feedback activities.",
                badge = "STEP 01 • EXPLORE",
                icon = Icons.Rounded.TaskAlt,
                imageRes = R.drawable.img_hero_vault
            ),
            OnboardingSlide(
                title = "Transparent Proof & Ledger",
                subtitle = "Every submission receives a unique TK-TX transaction ID, status tracking, and auditable sponsor funding records.",
                badge = "STEP 02 • VERIFY",
                icon = Icons.Rounded.AccountBalanceWallet,
                imageRes = R.drawable.img_rewards_emblem
            ),
            OnboardingSlide(
                title = "Compliance-First Integrity",
                subtitle = "Zero deposits, zero wagering, and zero chance games. Financial payout rails unlock only after full legal & KYC compliance.",
                badge = "STEP 03 • TRUST",
                icon = Icons.Rounded.GppGood,
                imageRes = R.drawable.img_rewards_emblem
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TASK KING",
                style = MaterialTheme.typography.titleLarge,
                color = BrightGold
            )
            TextButton(
                onClick = onComplete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = SilverText)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
        ) { page ->
            val slide = slides[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GoldGlassCard(
                    highlighted = true,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Image(
                            painter = painterResource(id = slide.imageRes),
                            contentDescription = slide.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            StatusPill(text = slide.badge, tone = StatusTone.GOLD)
                        }
                    }
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(slide.icon, contentDescription = null, tint = ChampagneGold)
                            Text(slide.title, style = MaterialTheme.typography.headlineSmall, color = IvoryText)
                        }
                        Text(slide.subtitle, style = MaterialTheme.typography.bodyLarge, color = SilverText)
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 16.dp)
        ) {
            repeat(slides.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 28.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) ChampagneGold else ObsidianBorder)
                )
            }
        }

        GoldPrimaryButton(
            text = if (pagerState.currentPage == slides.lastIndex) "Continue to Sign In" else "Next",
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("onboarding_next_button"),
            onClick = {
                if (pagerState.currentPage < slides.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onComplete()
                }
            }
        )
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* interactive button ready */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_vault),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(0.5f),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.45f),
                            ObsidianBlack.copy(alpha = 0.92f),
                            ObsidianBlack
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Image(
                painter = painterResource(id = R.drawable.ic_crown_foreground),
                contentDescription = "Task King logo",
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.2.dp, GoldGlassRim, RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "TASK KING",
                style = MaterialTheme.typography.displaySmall,
                color = BrightGold
            )
            Text(
                text = "Sign in or register securely with your verified Google account to access tasks, proof reviews, and your reward ledger.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverText,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 460.dp)
            )

            GoldGlassCard(
                highlighted = true,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                StatusPill(text = "SECURE SESSION • GOOGLE IDENTITY", tone = StatusTone.GOLD)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Member & Admin Portal",
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Task King verifies email identity automatically via Google Sign-In, blocks duplicate accounts, and enforces age-based compliance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverText
                )
                Spacer(Modifier.height(16.dp))

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                GoldPrimaryButton(
                    text = if (isLoading) "Authenticating..." else "Sign in with Google",
                    icon = Icons.Rounded.Login,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_sign_in_button"),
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
                    }
                )

                if (isLoading) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ChampagneGold,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Opening Google credential flow...", style = MaterialTheme.typography.bodySmall, color = SilverText)
                    }
                }
            }

            ComplianceDisclaimerBanner(modifier = Modifier.widthIn(max = 520.dp))

            TextButton(
                onClick = onReplayOnboarding,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("View Platform Overview", color = ChampagneGold)
            }
        }
    }
}

@Composable
fun RegistrationScreen(
    email: String,
    emailVerified: Boolean,
    isSubmitting: Boolean,
    feedbackMessage: String?,
    onRegister: (username: String, ageBracket: String, guardianEmail: String?, guardianConsent: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var ageBracket by remember { mutableStateOf("ADULT_18_PLUS") }
    var guardianEmail by remember { mutableStateOf("") }
    var guardianConsent by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("COMPLETE REGISTRATION", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                Text("One verified account per member", style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
            ObsidianOutlinedButton(
                text = "Sign Out",
                icon = Icons.AutoMirrored.Rounded.Logout,
                onClick = onSignOut
            )
        }

        GoldGlassCard(
            highlighted = true,
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = if (emailVerified) EmeraldSuccess else ChampagneGold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(email, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    Text(
                        if (emailVerified) "Email verified via Google Identity" else "Email verification pending",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (emailVerified) EmeraldSuccess else SilverText
                    )
                }
            }
        }

        GoldGlassCard(modifier = Modifier.widthIn(max = 560.dp)) {
            Text("Choose Unique Handle", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.take(30) },
                label = { Text("Username (3-30 characters)") },
                placeholder = { Text("e.g. royal_challenger") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_username_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ChampagneGold,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedLabelColor = ChampagneGold,
                    unfocusedLabelColor = SilverText,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText
                )
            )

            Spacer(Modifier.height(16.dp))
            Text("Age Eligibility & Compliance", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = ageBracket == "ADULT_18_PLUS",
                    onClick = { ageBracket = "ADULT_18_PLUS" },
                    label = { Text("18+ Adult") },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldContainer,
                        selectedLabelColor = BrightGold
                    )
                )
                FilterChip(
                    selected = ageBracket == "UNDER_18",
                    onClick = { ageBracket = "UNDER_18" },
                    label = { Text("Under 18") },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldContainer,
                        selectedLabelColor = BrightGold
                    )
                )
            }

            if (ageBracket == "UNDER_18") {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Under-18 members cannot access restricted financial reward features and require verified guardian contact & consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = guardianEmail,
                    onValueChange = { guardianEmail = it.take(120) },
                    label = { Text("Parent / Guardian Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedLabelColor = ChampagneGold,
                        unfocusedLabelColor = SilverText,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Guardian consent confirmed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = guardianConsent,
                        onCheckedChange = { guardianConsent = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = ChampagneGold)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it },
                    colors = CheckboxDefaults.colors(checkedColor = ChampagneGold, checkmarkColor = ObsidianBlack)
                )
                Text(
                    "I accept Task King's anti-duplicate rules and understand rewards are sponsor-funded with no guaranteed earnings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverText,
                    modifier = Modifier.weight(1f)
                )
            }

            val err = localError ?: feedbackMessage
            if (err != null) {
                Spacer(Modifier.height(8.dp))
                Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
            }

            Spacer(Modifier.height(16.dp))
            GoldPrimaryButton(
                text = if (isSubmitting) "Creating Account..." else "Create Verified Account",
                icon = Icons.Rounded.PersonAdd,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_submit_button"),
                onClick = {
                    val trimmed = username.trim()
                    when {
                        trimmed.length !in 3..30 -> localError = "Username must be 3 to 30 characters."
                        ageBracket == "UNDER_18" && (guardianEmail.isBlank() || !guardianEmail.contains("@")) ->
                            localError = "Enter a valid parent or guardian email."
                        ageBracket == "UNDER_18" && !guardianConsent ->
                            localError = "Guardian consent is required for under-18 registration."
                        !termsAccepted ->
                            localError = "Please accept the platform compliance terms."
                        else -> {
                            localError = null
                            onRegister(
                                trimmed,
                                ageBracket,
                                if (ageBracket == "UNDER_18") guardianEmail.trim() else null,
                                if (ageBracket == "UNDER_18") guardianConsent else true
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun SuspendedAccountScreen(
    username: String,
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GoldGlassCard(
            highlighted = false,
            modifier = Modifier.widthIn(max = 500.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CrimsonError.copy(alpha = 0.15f))
                        .border(1.dp, CrimsonError.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(32.dp))
                }
                StatusPill(text = "ACCOUNT SUSPENDED", tone = StatusTone.ERROR)
                Text("Access Restricted for @$username", style = MaterialTheme.typography.headlineSmall, color = IvoryText)
                Text(
                    "This account has been suspended following a security or compliance review. You can contact Support or sign out.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                GoldPrimaryButton(
                    text = "Contact Support",
                    icon = Icons.Rounded.SupportAgent,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenSupport
                )
                ObsidianOutlinedButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onSignOut
                )
            }
        }
    }
}

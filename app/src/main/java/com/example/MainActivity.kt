package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AuraRankRepository
import com.example.data.Habit
import com.example.data.RankTier
import com.example.ui.AuraRankViewModel
import com.example.ui.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassNavBar
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.NavDestination
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HabitEditorSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RankScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AuraRankTheme
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            AuraRankTheme {
                AuraRankRoot()
            }
        }
    }
}

@Composable
private fun AuraRankRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuraRankShell(
                currentUserId = user.uid,
                displayName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun AuraRankShell(
    currentUserId: String,
    displayName: String?,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AuraRankViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AuraRankViewModel(
                    repository = AuraRankRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val selectedHistoryDateKey by viewModel.selectedHistoryDateKey.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val togglingHabitIds by viewModel.togglingHabitIds.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(2400L)
            viewModel.clearFeedback()
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(
                id = "today",
                label = "Today",
                icon = Icons.Outlined.CheckCircle,
                selectedIcon = Icons.Rounded.CheckCircle,
            ),
            NavDestination(
                id = "rank",
                label = "Rank",
                icon = Icons.Outlined.WorkspacePremium,
                selectedIcon = Icons.Rounded.WorkspacePremium,
            ),
            NavDestination(
                id = "history",
                label = "History",
                icon = Icons.Outlined.CalendarMonth,
                selectedIcon = Icons.Rounded.CalendarMonth,
            ),
        )
    }

    val currentTier = (dashboardState as? UiState.Success)?.data?.profile?.rankTier ?: RankTier.OBSIDIAN

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        val isExpanded = maxWidth >= 720.dp

        // Subtle ambient OLED edge glow matching active rank
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            currentTier.glowColor.copy(alpha = 0.14f),
                            OledBlack,
                        ),
                        radius = 1200f,
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    LiquidGlassNavRail(
                        destinations = destinations,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        accentColor = currentTier.glowColor,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (val state = dashboardState) {
                        UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = currentTier.glowColor,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Syncing your season...",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                )
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LiquidGlassCard(
                                    glowColor = DangerRed,
                                    modifier = Modifier.widthIn(max = 420.dp),
                                ) {
                                    Text(
                                        text = "Sync interrupted",
                                        style = MaterialTheme.typography.headlineMedium,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }

                        is UiState.Success -> {
                            val modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                            Crossfade(targetState = selectedTab, label = "tab_fade") { tab ->
                                when (tab) {
                                    0 -> TodayScreen(
                                        data = state.data,
                                        selectedDateKey = selectedDateKey,
                                        togglingHabitIds = togglingHabitIds,
                                        onSelectDate = viewModel::selectDate,
                                        onToggleHabit = viewModel::toggleHabit,
                                        onAddHabit = {
                                            editingHabit = null
                                            showEditorSheet = true
                                        },
                                        onEditHabit = { habit ->
                                            editingHabit = habit
                                            showEditorSheet = true
                                        },
                                        onDeleteHabit = viewModel::deleteHabit,
                                        onAddStarter = viewModel::addStarterHabit,
                                        onOpenRank = { selectedTab = 1 },
                                        contentPadding = innerPadding,
                                        modifier = modifier,
                                    )

                                    1 -> RankScreen(
                                        data = state.data,
                                        contentPadding = innerPadding,
                                        modifier = modifier,
                                    )

                                    else -> HistoryScreen(
                                        data = state.data,
                                        selectedMonthKey = selectedMonthKey,
                                        selectedDateKey = selectedHistoryDateKey,
                                        userEmail = userEmail,
                                        onShiftMonth = viewModel::shiftHistoryMonth,
                                        onSelectDate = viewModel::selectHistoryDate,
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                            )
                                        },
                                        contentPadding = innerPadding,
                                        modifier = modifier,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass feedback toast
        AnimatedVisibility(
            visible = feedback != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 20.dp, end = 20.dp),
        ) {
            val banner = feedback
            if (banner != null) {
                val color = if (banner.isError) DangerRed else LiquidEmerald
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF141820).copy(alpha = 0.94f))
                        .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Floating Liquid Glass Bottom Pill Bar (Compact/Medium)
        if (!isExpanded) {
            LiquidGlassNavBar(
                destinations = destinations,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                accentColor = currentTier.glowColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 460.dp),
            )
        }
    }

    if (showEditorSheet) {
        HabitEditorSheet(
            editingHabit = editingHabit,
            isSaving = isSaving,
            onDismiss = { showEditorSheet = false },
            onSave = { title, category, difficulty, xpValue, accent, targetPerWeek ->
                viewModel.saveHabit(
                    existingHabit = editingHabit,
                    title = title,
                    category = category,
                    difficulty = difficulty,
                    xpValue = xpValue,
                    accent = accent,
                    targetPerWeek = targetPerWeek,
                    onComplete = { showEditorSheet = false },
                )
            },
        )
    }
}

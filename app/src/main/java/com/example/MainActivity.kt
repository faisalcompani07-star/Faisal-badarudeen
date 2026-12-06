package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.TaskAlarmReceiver
import com.example.ui.DiaryTab
import com.example.ui.DiaryViewModel
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.PopupNotificationDialog
import com.example.ui.screens.CalendarTabScreen
import com.example.ui.screens.ExpensesTabScreen
import com.example.ui.screens.HistoryTabScreen
import com.example.ui.screens.MemoryTabScreen
import com.example.ui.screens.TodayDiaryScreen
import com.example.ui.strings.DiaryStringsProvider
import com.example.ui.strings.DiaryUiStrings
import com.example.ui.theme.DinacharyamTheme
import com.example.ui.theme.LocalDiaryColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        TaskAlarmReceiver.ensureChannel(this)

        setContent {
            val viewModel: DiaryViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isMl = uiState.prefs.language == "ml"
            val strings = DiaryStringsProvider.get(uiState.prefs.language)

            val context = LocalContext.current
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            val requestNotifPermission: () -> Unit = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            DinacharyamTheme(
                darkTheme = uiState.prefs.isDarkTheme,
                isMalayalam = isMl
            ) {
                BackHandler(enabled = uiState.activeTab != DiaryTab.TODAY) {
                    viewModel.selectTab(DiaryTab.TODAY)
                }

                LiquidGlassBackground {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useRail) {
                                    DiaryBottomNavBar(
                                        activeTab = uiState.activeTab,
                                        strings = strings,
                                        onSelectTab = { viewModel.selectTab(it) }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    DiaryNavRail(
                                        activeTab = uiState.activeTab,
                                        strings = strings,
                                        onSelectTab = { viewModel.selectTab(it) }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 680.dp)
                                            .fillMaxSize()
                                    ) {
                                        DiaryTopHeader(
                                            strings = strings,
                                            isMl = isMl,
                                            onPopupClick = {
                                                requestNotifPermission()
                                                viewModel.triggerPopup(
                                                    title = "🔔 ദിനചര്യം Popup",
                                                    message = "Popup notification opened cleanly in Dinacharyam."
                                                )
                                            },
                                            onToggleLanguage = { viewModel.toggleLanguage() },
                                            onToggleTheme = { viewModel.toggleTheme() }
                                        )

                                        Box(modifier = Modifier.weight(1f)) {
                                            when (uiState.activeTab) {
                                                DiaryTab.TODAY -> TodayDiaryScreen(
                                                    uiState = uiState,
                                                    strings = strings,
                                                    viewModel = viewModel,
                                                    onRequestNotificationPermission = requestNotifPermission
                                                )
                                                DiaryTab.CALENDAR -> CalendarTabScreen(
                                                    uiState = uiState,
                                                    viewModel = viewModel
                                                )
                                                DiaryTab.HISTORY -> HistoryTabScreen(
                                                    uiState = uiState,
                                                    strings = strings,
                                                    viewModel = viewModel
                                                )
                                                DiaryTab.EXPENSES -> ExpensesTabScreen(
                                                    uiState = uiState,
                                                    strings = strings,
                                                    viewModel = viewModel
                                                )
                                                DiaryTab.MEMORY -> MemoryTabScreen(
                                                    uiState = uiState,
                                                    strings = strings,
                                                    viewModel = viewModel,
                                                    onRequestNotificationPermission = requestNotifPermission
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        uiState.popup?.let { popupState ->
                            PopupNotificationDialog(
                                popup = popupState,
                                strings = strings,
                                onSnooze = { viewModel.snoozePopupTask() },
                                onDone = { viewModel.markPopupTaskDone() },
                                onDismiss = { viewModel.dismissPopup() }
                            )
                        }

                        uiState.lightboxPhoto?.let { photo ->
                            PhotoLightboxDialog(
                                photo = photo,
                                strings = strings,
                                onDelete = { viewModel.deletePhoto(photo) },
                                onDismiss = { viewModel.closeLightbox() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryTopHeader(
    strings: DiaryUiStrings,
    isMl: Boolean,
    onPopupClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = LocalDiaryColors.current
    LiquidGlassCard(
        cornerRadius = 22,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.appSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPopupClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_popup_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = stringResource(R.string.cd_popup_notification),
                        tint = colors.accentTeal
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.diaryPaperStrong)
                        .border(1.dp, colors.glassBorder, RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleLanguage)
                        .padding(horizontal = 11.dp)
                        .testTag("header_lang_toggle")
                ) {
                    Text(
                        text = if (isMl) "EN / മ" else "മ / EN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkPrimary
                    )
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_theme_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Contrast,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = colors.inkPrimary
                    )
                }
            }
        }
    }
}

private data class NavTabSpec(
    val tab: DiaryTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun navItemsFor(strings: DiaryUiStrings): List<NavTabSpec> {
    return listOf(
        NavTabSpec(DiaryTab.TODAY, strings.tabToday, Icons.Filled.Book, Icons.Outlined.Book, "nav_today"),
        NavTabSpec(DiaryTab.CALENDAR, strings.tabCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
        NavTabSpec(DiaryTab.HISTORY, strings.tabHistory, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
        NavTabSpec(DiaryTab.EXPENSES, strings.tabExpenses, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_expenses"),
        NavTabSpec(DiaryTab.MEMORY, strings.tabMemory, Icons.Filled.SdStorage, Icons.Outlined.SdStorage, "nav_memory")
    )
}

@Composable
private fun DiaryBottomNavBar(
    activeTab: DiaryTab,
    strings: DiaryUiStrings,
    onSelectTab: (DiaryTab) -> Unit
) {
    val colors = LocalDiaryColors.current
    val items = navItemsFor(strings)

    NavigationBar(
        containerColor = colors.diaryPaperStrong.copy(alpha = 0.94f),
        contentColor = colors.inkPrimary,
        windowInsets = WindowInsets.navigationBars,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.glassBorder)
    ) {
        items.forEach { item ->
            val selected = item.tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.accentTeal,
                    selectedTextColor = colors.accentTeal,
                    indicatorColor = colors.accentTeal.copy(alpha = 0.14f),
                    unselectedIconColor = colors.inkMuted,
                    unselectedTextColor = colors.inkMuted
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

@Composable
private fun DiaryNavRail(
    activeTab: DiaryTab,
    strings: DiaryUiStrings,
    onSelectTab: (DiaryTab) -> Unit
) {
    val colors = LocalDiaryColors.current
    val items = navItemsFor(strings)

    NavigationRail(
        containerColor = colors.diaryPaperStrong.copy(alpha = 0.90f),
        contentColor = colors.inkPrimary,
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        items.forEach { item ->
            val selected = item.tab == activeTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.accentTeal,
                    selectedTextColor = colors.accentTeal,
                    indicatorColor = colors.accentTeal.copy(alpha = 0.14f),
                    unselectedIconColor = colors.inkMuted,
                    unselectedTextColor = colors.inkMuted
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.VoltLabViewModel
import kotlinx.coroutines.launch

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val Destinations = listOf(
    NavDestination(AppTab.HUB, R.string.nav_hub, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(AppTab.CALCULATE, R.string.nav_calculate, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavDestination(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
)

@Composable
fun VoltLabApp(
    isDarkTheme: Boolean,
    viewModel: VoltLabViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val copiedMsg = stringResource(R.string.msg_copied)
    val savedMsg = stringResource(R.string.msg_saved)
    val exampleMsg = stringResource(R.string.msg_example_loaded)
    val sentEnergyMsg = stringResource(R.string.msg_sent_energy)
    val clearedMsg = stringResource(R.string.msg_log_cleared)

    fun showSnack(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun copyText(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Elemensys VoltLab Cal Result", text))
        showSnack(copiedMsg)
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Elemensys VoltLab Cal Calculation")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share calculation"))
    }

    // Secondary tabs return cleanly to Hub on system back
    BackHandler(enabled = state.activeTab != AppTab.HUB) {
        viewModel.selectTab(AppTab.HUB)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        Destinations.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == AppTab.HISTORY && state.history.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${state.history.size}") } }) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.weight(1f))
                        Destinations.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == AppTab.HISTORY && state.history.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${state.history.size}") } }) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                when (state.activeTab) {
                    AppTab.HUB -> HomeScreen(
                        isDarkTheme = isDarkTheme,
                        recentRecords = state.history,
                        onToggleTheme = { viewModel.toggleTheme(isDarkTheme) },
                        onOpenCalculator = viewModel::openCalculator,
                        onOpenHistory = { viewModel.selectTab(AppTab.HISTORY) },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.CALCULATE -> CalculatorScreen(
                        state = state,
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { viewModel.toggleTheme(isDarkTheme) },
                        onCopy = ::copyText,
                        onShare = ::shareText,
                        onSave = { rec ->
                            viewModel.saveRecord(rec)
                            showSnack(savedMsg)
                        },
                        onLoadExampleFeedback = { showSnack(exampleMsg) },
                        onSentEnergyFeedback = { showSnack(sentEnergyMsg) },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.HISTORY -> HistoryScreen(
                        records = state.history,
                        onCopy = ::copyText,
                        onShare = ::shareText,
                        onDelete = viewModel::deleteRecord,
                        onClearAll = {
                            viewModel.clearAllHistory()
                            showSnack(clearedMsg)
                        },
                        onExportAll = { shareText(viewModel.exportAllHistory()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.DatabaseState
import com.example.ui.MaudsleyViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ConditionDetailScreen
import com.example.ui.screens.ConditionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MedicationDetailScreen
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.theme.MaudsleyTheme

object Routes {
    const val HOME = "home"
    const val CONDITIONS = "conditions"
    const val MEDICATIONS = "medications"
    const val BOOKMARKS = "bookmarks"
    const val MORE = "more"
    const val CONDITION_DETAIL = "condition/{id}"
    const val MEDICATION_DETAIL = "medication/{id}"

    fun conditionDetail(id: String) = "condition/$id"
    fun medicationDetail(id: String) = "medication/$id"
}

private data class TopTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_TABS = listOf(
    TopTabItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopTabItem(Routes.CONDITIONS, "Conditions", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
    TopTabItem(Routes.MEDICATIONS, "Medications", Icons.Filled.Medication, Icons.Outlined.Medication),
    TopTabItem(Routes.BOOKMARKS, "Bookmarks", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    TopTabItem(Routes.MORE, "More", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MaudsleyViewModel = viewModel()
            MaudsleyApp(viewModel = viewModel)
        }
    }
}

@Composable
fun MaudsleyApp(viewModel: MaudsleyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MaudsleyTheme(
        themePreference = uiState.prefs.themePreference,
        fontScale = uiState.prefs.fontScale,
    ) {
        when (val state = uiState.dbState) {
            is DatabaseState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Loading Maudsley 15th Edition…",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "15 chapters • 170 protocols • 85 monographs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is DatabaseState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Unable to load prescribing database",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadDatabase() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            is DatabaseState.Ready -> {
                val db = state.database
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val isTopLevel = currentRoute in TOP_TABS.map { it.route }

                fun navigateTopTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 720.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (isTopLevel && !useNavigationRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    TOP_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${tab.route}"),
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
                            if (isTopLevel && useNavigationRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight(),
                                ) {
                                    TOP_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTopTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("rail_${tab.route}"),
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = Routes.HOME,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 860.dp),
                                ) {
                                    composable(Routes.HOME) {
                                        HomeScreen(
                                            db = db,
                                            prefs = uiState.prefs,
                                            searchQuery = uiState.searchQuery,
                                            searchResults = uiState.searchResults,
                                            searchSuggestions = uiState.searchSuggestions,
                                            onSearchQueryChange = viewModel::onSearchQueryChange,
                                            onSearchSubmit = viewModel::submitSearch,
                                            onClearSearchHistory = viewModel::clearSearchHistory,
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onOpenMedication = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onToggleConditionBookmark = viewModel::toggleConditionBookmark,
                                            onToggleMedicationBookmark = viewModel::toggleMedicationBookmark,
                                            onBrowseCategory = { cat ->
                                                viewModel.selectConditionCategory(cat)
                                                navigateTopTab(Routes.CONDITIONS)
                                            },
                                            onOpenMedicationsTab = { navigateTopTab(Routes.MEDICATIONS) },
                                            onOpenCoverageTab = { navigateTopTab(Routes.MORE) },
                                        )
                                    }

                                    composable(Routes.CONDITIONS) {
                                        ConditionsScreen(
                                            db = db,
                                            selectedCategory = uiState.selectedConditionCategory,
                                            bookmarkedIds = uiState.prefs.bookmarkedConditionIds,
                                            onSelectCategory = viewModel::selectConditionCategory,
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onToggleBookmark = viewModel::toggleConditionBookmark,
                                        )
                                    }

                                    composable(Routes.MEDICATIONS) {
                                        MedicationsScreen(
                                            db = db,
                                            selectedFilter = uiState.selectedDrugClassFilter,
                                            bookmarkedIds = uiState.prefs.bookmarkedMedicationIds,
                                            onSelectFilter = viewModel::selectDrugClassFilter,
                                            onOpenMedication = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onToggleBookmark = viewModel::toggleMedicationBookmark,
                                        )
                                    }

                                    composable(Routes.BOOKMARKS) {
                                        BookmarksScreen(
                                            db = db,
                                            prefs = uiState.prefs,
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onOpenMedication = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onToggleConditionBookmark = viewModel::toggleConditionBookmark,
                                            onToggleMedicationBookmark = viewModel::toggleMedicationBookmark,
                                        )
                                    }

                                    composable(Routes.MORE) {
                                        MoreScreen(
                                            db = db,
                                            prefs = uiState.prefs,
                                            onSetTheme = viewModel::setThemePreference,
                                            onSetFontScale = viewModel::setFontScale,
                                            onExportAuditReport = viewModel::buildDatabaseBackupSummary,
                                            onExportJsonBackup = viewModel::exportFullJsonToCacheFile,
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                        )
                                    }

                                    composable(
                                        route = Routes.CONDITION_DETAIL,
                                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        val cond = viewModel.getConditionById(id) ?: return@composable
                                        ConditionDetailScreen(
                                            condition = cond,
                                            db = db,
                                            isBookmarked = cond.id in uiState.prefs.bookmarkedConditionIds,
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleConditionBookmark(cond.id) },
                                            onOpenMedication = { medId -> navController.navigate(Routes.medicationDetail(medId)) },
                                            onOpenCondition = { condId -> navController.navigate(Routes.conditionDetail(condId)) },
                                            onRecordViewed = { viewModel.recordConditionViewed(cond.id) },
                                        )
                                    }

                                    composable(
                                        route = Routes.MEDICATION_DETAIL,
                                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        val med = viewModel.getMedicationById(id) ?: return@composable
                                        MedicationDetailScreen(
                                            medication = med,
                                            db = db,
                                            isBookmarked = med.id in uiState.prefs.bookmarkedMedicationIds,
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleMedicationBookmark(med.id) },
                                            onOpenCondition = { condId -> navController.navigate(Routes.conditionDetail(condId)) },
                                            onRecordViewed = { viewModel.recordMedicationViewed(med.id) },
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

package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.remember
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
import com.example.ui.DataLoadState
import com.example.ui.MaudsleyViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ConditionDetailScreen
import com.example.ui.screens.ConditionsScreen
import com.example.ui.screens.CoverageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MedicationDetailScreen
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.TopicDetailScreen
import com.example.ui.theme.MaudsleyTheme

object Routes {
    const val HOME = "home"
    const val CONDITIONS = "conditions"
    const val MEDICATIONS = "medications"
    const val BOOKMARKS = "bookmarks"
    const val MORE = "more"
    const val COVERAGE = "coverage"
    const val TOPIC_DETAIL = "topic/{id}"
    const val CONDITION_DETAIL = "condition/{id}"
    const val MEDICATION_DETAIL = "medication/{id}"
    const val PDF_VIEWER = "pdf/{page}"

    fun topicDetail(id: String) = "topic/${Uri.encode(id)}"
    fun conditionDetail(id: String) = "condition/${Uri.encode(id)}"
    fun medicationDetail(id: String) = "medication/${Uri.encode(id)}"
    fun pdfViewer(page: Int) = "pdf/${page.coerceAtLeast(1)}"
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

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.linkPdf(uri)
        }
    }

    val requestLinkPdf: () -> Unit = {
        pdfPickerLauncher.launch(arrayOf("application/pdf"))
    }

    MaudsleyTheme(
        themePreference = uiState.prefs.themePreference,
        fontScale = uiState.prefs.fontScale,
    ) {
        when (val state = uiState.loadState) {
            is DataLoadState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Loading /data bundle…",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            is DataLoadState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Unable to load prescribing data files",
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
                            Button(onClick = { viewModel.loadData() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            is DataLoadState.Ready -> {
                val bundle = state.bundle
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
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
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
                                            bundle = bundle,
                                            prefs = uiState.prefs,
                                            linkedPdfInfo = uiState.linkedPdfInfo,
                                            searchQuery = uiState.searchQuery,
                                            searchResults = uiState.searchResults,
                                            searchSuggestions = uiState.searchSuggestions,
                                            onSearchQueryChange = viewModel::onSearchQueryChange,
                                            onSearchSubmit = viewModel::submitSearch,
                                            onClearSearchHistory = viewModel::clearSearchHistory,
                                            onOpenTopic = { id -> navController.navigate(Routes.topicDetail(id)) },
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onOpenDrug = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onOpenConditionsTab = { navigateTopTab(Routes.CONDITIONS) },
                                            onOpenMedicationsTab = { navigateTopTab(Routes.MEDICATIONS) },
                                            onOpenCoverage = { navController.navigate(Routes.COVERAGE) },
                                            onRequestLinkPdf = requestLinkPdf,
                                        )
                                    }

                                    composable(Routes.CONDITIONS) {
                                        ConditionsScreen(
                                            bundle = bundle,
                                            selectedChapter = uiState.selectedConditionChapter,
                                            bookmarkedIds = uiState.prefs.bookmarkedConditionIds,
                                            onSelectChapter = viewModel::selectConditionChapter,
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onToggleBookmark = viewModel::toggleConditionBookmark,
                                        )
                                    }

                                    composable(Routes.MEDICATIONS) {
                                        MedicationsScreen(
                                            bundle = bundle,
                                            selectedClassFilter = uiState.selectedDrugClassFilter,
                                            bookmarkedIds = uiState.prefs.bookmarkedMedicationIds,
                                            onSelectClassFilter = viewModel::selectDrugClassFilter,
                                            onOpenDrug = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onToggleBookmark = viewModel::toggleMedicationBookmark,
                                        )
                                    }

                                    composable(Routes.BOOKMARKS) {
                                        BookmarksScreen(
                                            bundle = bundle,
                                            prefs = uiState.prefs,
                                            onOpenTopic = { id -> navController.navigate(Routes.topicDetail(id)) },
                                            onOpenCondition = { id -> navController.navigate(Routes.conditionDetail(id)) },
                                            onOpenDrug = { id -> navController.navigate(Routes.medicationDetail(id)) },
                                            onToggleTopicBookmark = viewModel::toggleTopicBookmark,
                                            onToggleConditionBookmark = viewModel::toggleConditionBookmark,
                                            onToggleDrugBookmark = viewModel::toggleMedicationBookmark,
                                        )
                                    }

                                    composable(Routes.MORE) {
                                        MoreScreen(
                                            bundle = bundle,
                                            prefs = uiState.prefs,
                                            linkedPdfInfo = uiState.linkedPdfInfo,
                                            pdfLinkingInProgress = uiState.pdfLinkingInProgress,
                                            pdfStatusMessage = uiState.pdfStatusMessage,
                                            onRequestLinkPdf = requestLinkPdf,
                                            onUnlinkPdf = viewModel::unlinkPdf,
                                            onOpenPdfPage = { p -> navController.navigate(Routes.pdfViewer(p)) },
                                            onOpenCoverage = { navController.navigate(Routes.COVERAGE) },
                                            onSetTheme = viewModel::setThemePreference,
                                            onSetFontScale = viewModel::setFontScale,
                                            onExportBackupFile = viewModel::exportBackupFile,
                                            onExportBackupJsonText = viewModel::exportBackupJsonText,
                                        )
                                    }

                                    composable(Routes.COVERAGE) {
                                        CoverageScreen(
                                            bundle = bundle,
                                            onBack = { navController.popBackStack() },
                                            onOpenTopic = { id -> navController.navigate(Routes.topicDetail(id)) },
                                        )
                                    }

                                    composable(
                                        route = Routes.TOPIC_DETAIL,
                                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        val topic = viewModel.getTopicById(id) ?: return@composable
                                        TopicDetailScreen(
                                            topic = topic,
                                            bundle = bundle,
                                            isBookmarked = topic.id in uiState.prefs.bookmarkedTopicIds,
                                            isPdfLinked = uiState.linkedPdfInfo.isLinked,
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleTopicBookmark(topic.id) },
                                            onOpenDrug = { drugId -> navController.navigate(Routes.medicationDetail(drugId)) },
                                            onOpenCondition = { condId -> navController.navigate(Routes.conditionDetail(condId)) },
                                            onOpenPdfPage = { page -> navController.navigate(Routes.pdfViewer(page)) },
                                            onRequestLinkPdf = requestLinkPdf,
                                            onRecordViewed = { viewModel.recordTopicViewed(topic.id) },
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
                                            bundle = bundle,
                                            isBookmarked = cond.id in uiState.prefs.bookmarkedConditionIds,
                                            isPdfLinked = uiState.linkedPdfInfo.isLinked,
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleConditionBookmark(cond.id) },
                                            onOpenTopic = { topicId -> navController.navigate(Routes.topicDetail(topicId)) },
                                            onOpenDrug = { drugId -> navController.navigate(Routes.medicationDetail(drugId)) },
                                            onOpenPdfPage = { page -> navController.navigate(Routes.pdfViewer(page)) },
                                            onRequestLinkPdf = requestLinkPdf,
                                            onRecordViewed = { viewModel.recordConditionViewed(cond.id) },
                                        )
                                    }

                                    composable(
                                        route = Routes.MEDICATION_DETAIL,
                                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        val profile = remember(id, bundle) { viewModel.assembleDrugProfile(id) } ?: return@composable
                                        MedicationDetailScreen(
                                            profile = profile,
                                            isBookmarked = id in uiState.prefs.bookmarkedMedicationIds,
                                            isPdfLinked = uiState.linkedPdfInfo.isLinked,
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleMedicationBookmark(id) },
                                            onOpenTopic = { topicId -> navController.navigate(Routes.topicDetail(topicId)) },
                                            onOpenCondition = { condId -> navController.navigate(Routes.conditionDetail(condId)) },
                                            onOpenPdfPage = { page -> navController.navigate(Routes.pdfViewer(page)) },
                                            onRequestLinkPdf = requestLinkPdf,
                                            onRecordViewed = { viewModel.recordMedicationViewed(id) },
                                        )
                                    }

                                    composable(
                                        route = Routes.PDF_VIEWER,
                                        arguments = listOf(navArgument("page") { type = NavType.IntType }),
                                    ) { entry ->
                                        val page = entry.arguments?.getInt("page") ?: 1
                                        PdfViewerScreen(
                                            initialPdfPage = page,
                                            bookToPdfOffset = bundle.tracker.bookToPdfOffset,
                                            expectedPdfPages = bundle.tracker.expectedPdfPages,
                                            linkedPdfInfo = uiState.linkedPdfInfo,
                                            viewerState = uiState.pdfViewerState,
                                            onLoadPage = viewModel::loadPdfPage,
                                            onRequestLinkPdf = requestLinkPdf,
                                            onBack = { navController.popBackStack() },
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

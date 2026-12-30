package com.tdvorak.nothingmodes.nav
import com.tdvorak.nothingmodes.strings.AppLinks

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import android.content.Context
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.ui.util.isFailing
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tdvorak.nothingmodes.ui.screens.QuickDeckSheet
import com.tdvorak.nothingmodes.ui.screens.AutomationListViewModel
import com.tdvorak.nothingmodes.quicksettings.ShowcaseCycleControls
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.ui.screens.ActionCatalogScreen
import com.tdvorak.nothingmodes.ui.screens.ActionConfigScreen
import com.tdvorak.nothingmodes.ui.screens.AutomationDetailScreen
import com.tdvorak.nothingmodes.ui.screens.AutomationGraphScreen
import com.tdvorak.nothingmodes.ui.screens.AutomationListScreen
import com.tdvorak.nothingmodes.ui.screens.ConditionCatalogScreen
import com.tdvorak.nothingmodes.ui.screens.ConditionConfigScreen
import com.tdvorak.nothingmodes.ui.screens.CustomAutomationBuilderScreen
import com.tdvorak.nothingmodes.ui.screens.ExecutionLogScreen
import com.tdvorak.nothingmodes.ui.screens.GlyphEditorScreen
import com.tdvorak.nothingmodes.ui.screens.GlyphPreviewScreen
import com.tdvorak.nothingmodes.ui.screens.GuideScreen
import com.tdvorak.nothingmodes.ui.screens.IntegratedBrowserScreen
import com.tdvorak.nothingmodes.ui.screens.LiveModeFloatingPill
import com.tdvorak.nothingmodes.ui.screens.NotificationLogScreen
import com.tdvorak.nothingmodes.ui.screens.OnboardingScreen
import com.tdvorak.nothingmodes.ui.screens.DescribeRoutineScreen
import com.tdvorak.nothingmodes.ui.screens.PermissionHealthScreen
import com.tdvorak.nothingmodes.ui.screens.PrimaryDestination
import com.tdvorak.nothingmodes.ui.screens.PrimaryNavigationBar
import com.tdvorak.nothingmodes.ui.screens.SettingsScreen
import com.tdvorak.nothingmodes.ui.screens.StudioHubScreen
import com.tdvorak.nothingmodes.ui.screens.TemplateCatalogScreen
import com.tdvorak.nothingmodes.ui.screens.TriggerConfigScreen
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.URLEncoder
import javax.inject.Inject

object Routes {
    const val ONBOARDING = "onboarding"
    const val GUIDE = "guide"
    const val AUTOMATION_LIST = "automations"
    const val STUDIO = "studio"
    const val AUTOMATION_DETAIL = "automation/{id}"
    const val CREATE_AUTOMATION = "create?type={type}"
    const val EDIT_AUTOMATION = "edit/{id}"
    const val CUSTOM_BUILDER = "builder"
    const val DESCRIBE_ROUTINE = "describe_routine"
    const val BUILDER_DRAFT = "builder_draft?draft={draft_json}"
    const val CUSTOM_BUILDER_EDIT = "builder/edit/{id}"
    const val AUTOMATION_GRAPH = "graph/{id}"
    const val TRIGGER_CONFIG = "trigger_config?trigger={trigger_json}&slot={slot}"
    const val CONDITION_CATALOG = "condition_catalog"
    const val CONDITION_CONFIG = "condition_config?condition={condition_json}"
    const val ACTION_CATALOG = "action_catalog"
    const val ACTION_CATALOG_END = "action_catalog_end"
    const val ACTION_CONFIG = "action_config?action={action_json}"
    const val EXECUTION_LOG = "log"
    const val NOTIFICATION_LOG = "notification_log"
    const val GLYPH_PREVIEW = "glyph_preview"
    const val GLYPH_EDITOR = "glyph_editor"
    const val GLYPH_MUSEUM = "glyph_museum"
    const val COMMUNITY_LIBRARY = "community_library"
    const val SETTINGS = "settings"
    const val PERMISSION_HEALTH = "permission_health"
    const val QUICK_SETTINGS = "quick_settings"
    const val TEMPLATES = "templates"

    fun createAutomation(type: AutomationType? = null) = if (type == null) "create" else "create?type=${type.name}"

    fun builderDraft(draftJson: String) = "builder_draft?draft=" + URLEncoder.encode(draftJson, "UTF-8").replace("+", "%20")

    fun automationDetail(id: String) = "automation/$id"

    fun editAutomation(id: String) = "edit/$id"

    fun builderEdit(id: String) = "builder/edit/$id"

    fun automationGraph(id: String) = "graph/$id"

    fun triggerConfig(
        triggerJson: String,
        slot: Int = 0,
    ) = "trigger_config?trigger=" + URLEncoder.encode(triggerJson, "UTF-8") + "&slot=$slot"

    fun conditionConfig(conditionJson: String) = "condition_config?condition=" + URLEncoder.encode(conditionJson, "UTF-8")

    fun actionConfig(actionJson: String) = "action_config?action=" + URLEncoder.encode(actionJson, "UTF-8")
}


@HiltViewModel
class LiveDockViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val store: AutomationStore,
        private val modeActivationProvider: ModeActivationProvider,
    ) : ViewModel() {
        private val _activeSummary = MutableStateFlow(0 to "")
        val activeSummary: StateFlow<Pair<Int, String>> = _activeSummary.asStateFlow()

        private val _hasMissingGrants = MutableStateFlow(false)
        val hasMissingGrants: StateFlow<Boolean> = _hasMissingGrants.asStateFlow()

        private val _dimPercent = MutableStateFlow(0)
        val dimPercent: StateFlow<Int> = _dimPercent.asStateFlow()

        fun refreshLive() {
            viewModelScope.launch {
                _dimPercent.value = UltraDimController.percent
                val all = store.all()
                val activeIds = modeActivationProvider.activeModeIds().toSet()
                if (activeIds.isEmpty()) {
                    _activeSummary.value = 0 to ""
                } else {
                    val first = all.firstOrNull { it.id.value in activeIds }?.name ?: "Mode active"
                    _activeSummary.value = activeIds.size to first
                }
            }
        }

        fun refresh() {
            refreshLive()
            viewModelScope.launch {
                val all = store.all()
                _hasMissingGrants.value =
                    runCatching {
                        permissionHealth(context, CapabilitiesCache.refresh(context), all).any { it.isFailing }
                    }.getOrDefault(false)
            }
        }
    }

@Composable
private fun PrimaryBottomBar(
    selected: PrimaryDestination,
    onHome: () -> Unit,
    onStudio: () -> Unit,
    onActivity: () -> Unit,
    onSystem: () -> Unit,
    onOpenQuickDeck: () -> Unit = onHome,
    liveViewModel: LiveDockViewModel,
) {
    val (activeCount, activeLabel) = liveViewModel.activeSummary.collectAsState().value
    val hasMissingGrants by liveViewModel.hasMissingGrants.collectAsState()
    val dimPercent by liveViewModel.dimPercent.collectAsState()
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PrimaryNavigationBar(
            selected = selected,
            modesActive = activeCount > 0,
            routinesActive = false,
            dimActive = dimPercent > 0,
            hasMissingGrants = hasMissingGrants,
            onSelect = { destination ->
                when (destination) {
                    PrimaryDestination.HOME -> onHome()
                    PrimaryDestination.STUDIO -> onStudio()
                    PrimaryDestination.ACTIVITY -> onActivity()
                    PrimaryDestination.SYSTEM -> onSystem()
                }
            },
        )
    }
}

@Composable
fun NothingModesNavHost(navController: NavHostController = rememberNavController()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val liveViewModel: LiveDockViewModel = hiltViewModel()
    val liveSummary by liveViewModel.activeSummary.collectAsState()
    val liveDimPercent by liveViewModel.dimPercent.collectAsState()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    LaunchedEffect(currentRoute) { liveViewModel.refresh() }
    LaunchedEffect(Unit) {
        while (isActive) {
            liveViewModel.refreshLive()
            delay(2_000)
        }
    }
    val prefs = remember { context.getSharedPreferences("nothing_modes", android.content.Context.MODE_PRIVATE) }
    val onboardingCompleted = remember { prefs.getBoolean("onboarding_completed", false) }
    val startDestination = if (onboardingCompleted) Routes.AUTOMATION_LIST else Routes.ONBOARDING

    fun navigatePrimary(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.AUTOMATION_LIST) { inclusive = false }
            launchSingleTop = true
        }
    }

    fun navigateHomeTab(type: AutomationType) {
        runCatching {
            navController
                .getBackStackEntry(Routes.AUTOMATION_LIST)
                .savedStateHandle["home_tab"] = type.name
        }
        if (!navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)) {
            navController.navigate(Routes.AUTOMATION_LIST)
        }
    }

    var showQuickDeck by remember { mutableStateOf(false) }
    fun openQuickDeck() {
        showQuickDeck = true
    }

    if (showQuickDeck) {
        val deckViewModel: AutomationListViewModel = hiltViewModel()
        val automations by deckViewModel.items.collectAsState()
        val activeIds by deckViewModel.activeIds.collectAsState()
        LaunchedEffect(Unit) { deckViewModel.load() }
        QuickDeckSheet(
            automations = automations,
            activeIds = activeIds,
            onRunNow = { deckViewModel.runNow(it) },
            onEndNow = { deckViewModel.endNow(it) },
            onPause = { automation, minutes -> deckViewModel.pause(automation, minutes) },
            onOpenDetail = { navController.navigate(Routes.automationDetail(it)) },
            onOpenQuickSettings = { navController.navigate(Routes.QUICK_SETTINGS) },
            onDismiss = { showQuickDeck = false },
            cycleControls = { ShowcaseCycleControls() },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
        ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onGuide = { navController.navigate(Routes.GUIDE) },
                onComplete = {
                    prefs.edit().putBoolean("onboarding_completed", true).apply()
                    navController.navigate(Routes.AUTOMATION_LIST) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.GUIDE) {
            GuideScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                onOpenActivity = { navController.navigate(Routes.EXECUTION_LOG) },
                onOpenSetup = { navController.navigate(Routes.ONBOARDING) },
                onOpenQuickSettings = { navController.navigate(Routes.QUICK_SETTINGS) },
            )
        }

        composable(Routes.AUTOMATION_LIST) { entry ->
            AutomationListScreen(
                onAutomationClick = { id -> navController.navigate(Routes.automationDetail(id)) },
                onSettingsClick = { navigatePrimary(Routes.SETTINGS) },
                onLogClick = { navigatePrimary(Routes.EXECUTION_LOG) },
                onStudioClick = { navigatePrimary(Routes.STUDIO) },
                onGraphClick = { id -> navController.navigate(Routes.automationGraph(id)) },
                onQuickSettingsClick = { navController.navigate(Routes.QUICK_SETTINGS) },
                cycleControls = { ShowcaseCycleControls() },
                onCreateClick = { type -> navController.navigate(Routes.createAutomation(type)) },
                onDescribeClick = { navController.navigate(Routes.DESCRIBE_ROUTINE) },
                onTemplatesClick = { navController.navigate(Routes.TEMPLATES) },
                onGuideClick = { navController.navigate(Routes.GUIDE) },
                onHealthClick = { navController.navigate(Routes.PERMISSION_HEALTH) },
                savedMessageFlow = entry.savedStateHandle.getStateFlow("mode_saved_msg", ""),
                onSavedMessageConsumed = { entry.savedStateHandle["mode_saved_msg"] = "" },
                requestedTabFlow = entry.savedStateHandle.getStateFlow("home_tab", ""),
                onRequestedTabConsumed = { entry.savedStateHandle["home_tab"] = "" },
                requestedQuickDeckFlow = entry.savedStateHandle.getStateFlow("open_quick_deck", false),
                onRequestedQuickDeckConsumed = { entry.savedStateHandle["open_quick_deck"] = false },
            )
        }

        composable(Routes.STUDIO) {
            StudioHubScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onQuickSettings = { navController.navigate(Routes.QUICK_SETTINGS) },
                onGlyphEditor = { frames ->
                    navController.navigate(Routes.GLYPH_EDITOR)
                    navController.currentBackStackEntry?.savedStateHandle?.set("studio_glyph_frames", frames)
                },
                onGlyphPreview = { navController.navigate(Routes.GLYPH_PREVIEW) },
                onTemplates = { navController.navigate(Routes.TEMPLATES) },
                onCommunityLibrary = { navController.navigate(Routes.COMMUNITY_LIBRARY) },
                cycleControls = {
                    ShowcaseCycleControls(
                        showWidget = true,
                        onOpenQuickSettings = { navController.navigate(Routes.QUICK_SETTINGS) },
                    )
                },
                bottomBar = {
                    PrimaryBottomBar(
                        selected = PrimaryDestination.STUDIO,
                        onHome = { navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false) },
                        onStudio = {},
                        onActivity = { navigatePrimary(Routes.EXECUTION_LOG) },
                        onSystem = { navigatePrimary(Routes.SETTINGS) },
                        onOpenQuickDeck = ::openQuickDeck,
                        liveViewModel = liveViewModel,
                    )
                },
            )
        }

        composable(
            route = Routes.AUTOMATION_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id") ?: ""
            AutomationDetailScreen(
                automationId = id,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onEdit = { navController.navigate(Routes.builderEdit(id)) },
                onGraph = { navController.navigate(Routes.automationGraph(id)) },
                onOpenAutomation = { target -> navController.navigate(Routes.automationDetail(target)) },
            )
        }

        composable(
            route = Routes.AUTOMATION_GRAPH,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id") ?: ""
            AutomationGraphScreen(
                automationId = id,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                navController = navController,
                onEdit = { navController.navigate(Routes.builderEdit(id)) },
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(
            route = Routes.CREATE_AUTOMATION,
            arguments =
                listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) { backStackEntry ->
            val initialType =
                backStackEntry.arguments
                    ?.getString("type")
                    ?.let { runCatching { AutomationType.valueOf(it) }.getOrNull() }
            CustomAutomationBuilderScreen(
                initialType = initialType,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                navController = navController,
                onConfigureTrigger = { json, slot ->
                    navController.navigate(Routes.triggerConfig(json, slot))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(Routes.DESCRIBE_ROUTINE) {
            DescribeRoutineScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                onEditInBuilder = { json -> navController.navigate(Routes.builderDraft(json)) },
            )
        }

        composable(
            route = Routes.BUILDER_DRAFT,
            arguments = listOf(navArgument("draft_json") { type = NavType.StringType }),
        ) { backStackEntry ->
            val draftJson = backStackEntry.arguments?.getString("draft_json") ?: ""
            CustomAutomationBuilderScreen(
                initialDraftJson = draftJson,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                navController = navController,
                onConfigureTrigger = { json, slot ->
                    navController.navigate(Routes.triggerConfig(json, slot))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(Routes.CUSTOM_BUILDER) {
            CustomAutomationBuilderScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                navController = navController,
                onConfigureTrigger = { json, slot ->
                    navController.navigate(Routes.triggerConfig(json, slot))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(
            route = Routes.CUSTOM_BUILDER_EDIT,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            CustomAutomationBuilderScreen(
                automationId = id,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                navController = navController,
                onConfigureTrigger = { json, slot ->
                    navController.navigate(Routes.triggerConfig(json, slot))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(
            route = Routes.EDIT_AUTOMATION,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            CustomAutomationBuilderScreen(
                automationId = id,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onSaved = { message ->
                    navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false)
                    navController
                        .getBackStackEntry(Routes.AUTOMATION_LIST)
                        .savedStateHandle["mode_saved_msg"] = message
                },
                navController = navController,
                onConfigureTrigger = { json, slot ->
                    navController.navigate(Routes.triggerConfig(json, slot))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onAddEndAction = { navController.navigate(Routes.ACTION_CATALOG_END) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
                onOpenAutomation = { target -> navController.navigate(Routes.builderEdit(target)) },
            )
        }

        composable(
            route = Routes.TRIGGER_CONFIG,
            arguments =
                listOf(
                    navArgument("trigger_json") { type = NavType.StringType },
                    navArgument("slot") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
        ) { backStackEntry ->
            val json = backStackEntry.arguments?.getString("trigger_json") ?: ""
            TriggerConfigScreen(
                triggerJson = json,
                navController = navController,
                slot = backStackEntry.arguments?.getInt("slot") ?: 0,
            )
        }

        composable(Routes.CONDITION_CATALOG) {
            ConditionCatalogScreen(navController = navController)
        }

        composable(
            route = Routes.CONDITION_CONFIG,
            arguments = listOf(navArgument("condition_json") { type = NavType.StringType }),
        ) { backStackEntry ->
            val json = backStackEntry.arguments?.getString("condition_json") ?: ""
            ConditionConfigScreen(
                conditionJson = json,
                navController = navController,
            )
        }

        composable(Routes.ACTION_CATALOG) {
            ActionCatalogScreen(navController = navController)
        }

        composable(Routes.ACTION_CATALOG_END) {
            ActionCatalogScreen(navController = navController, endActions = true)
        }

        composable(
            route = Routes.ACTION_CONFIG,
            arguments = listOf(navArgument("action_json") { type = NavType.StringType }),
        ) { backStackEntry ->
            val json = backStackEntry.arguments?.getString("action_json") ?: ""
            ActionConfigScreen(
                actionJson = json,
                navController = navController,
            )
        }

        composable(Routes.EXECUTION_LOG) {
            ExecutionLogScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onCreateRoutineFromNotification = {
                    navController.navigate(Routes.createAutomation(AutomationType.ROUTINE))
                },
                onOpenFullNotificationLog = { navController.navigate(Routes.NOTIFICATION_LOG) },
                onOpenAutomation = { navController.navigate(Routes.automationDetail(it)) },
                bottomBar = {
                    PrimaryBottomBar(
                        selected = PrimaryDestination.ACTIVITY,
                        onHome = { navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false) },
                        onStudio = { navigatePrimary(Routes.STUDIO) },
                        onActivity = {},
                        onSystem = { navigatePrimary(Routes.SETTINGS) },
                        onOpenQuickDeck = ::openQuickDeck,
                        liveViewModel = liveViewModel,
                    )
                },
            )
        }

        composable(Routes.NOTIFICATION_LOG) {
            NotificationLogScreen(onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) })
        }

        composable(Routes.GLYPH_PREVIEW) {
            GlyphPreviewScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onOpenEditor = { navController.navigate(Routes.GLYPH_EDITOR) },
                onOpenMuseum = { navController.navigate(Routes.GLYPH_MUSEUM) },
                onOpenLibrary = { navController.navigate(Routes.COMMUNITY_LIBRARY) },
            )
        }
        composable(Routes.GLYPH_EDITOR) { entry ->
            val initialDesign by entry.savedStateHandle.getStateFlow<String?>("studio_glyph_frames", null).collectAsState()
            GlyphEditorScreen(
                initialDesign = initialDesign,
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onOpenMuseum = { navController.navigate(Routes.GLYPH_MUSEUM) },
            )
        }
        composable(Routes.GLYPH_MUSEUM) {
            IntegratedBrowserScreen(
                startUrl = AppLinks.GLYPH_MUSEUM_WEB,
                title = stringResource(StringsR.string.glyph_prev_museum),
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
            )
        }
        composable(Routes.COMMUNITY_LIBRARY) {
            IntegratedBrowserScreen(
                startUrl = AppLinks.COMMUNITY_LIBRARY_URL,
                title = stringResource(StringsR.string.glyph_prev_feature_lib),
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                bottomBar = {
                    PrimaryBottomBar(
                        selected = PrimaryDestination.SYSTEM,
                        onHome = { navController.popBackStack(Routes.AUTOMATION_LIST, inclusive = false) },
                        onStudio = { navigatePrimary(Routes.STUDIO) },
                        onActivity = { navigatePrimary(Routes.EXECUTION_LOG) },
                        onSystem = {},
                        onOpenQuickDeck = ::openQuickDeck,
                        liveViewModel = liveViewModel,
                    )
                },
                onOnboarding = { navController.navigate(Routes.ONBOARDING) },
                onGuide = { navController.navigate(Routes.GUIDE) },
                onGlyphPreview = { navController.navigate(Routes.GLYPH_PREVIEW) },
                onNotificationLog = { navController.navigate(Routes.NOTIFICATION_LOG) },
                onPermissionHealth = { navController.navigate(Routes.PERMISSION_HEALTH) },
            )
        }

        composable(Routes.PERMISSION_HEALTH) {
            PermissionHealthScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
            )
        }

        composable(Routes.QUICK_SETTINGS) {
            com.tdvorak.nothingmodes.quicksettings.QuickSettingsScreen(
                onBack = { navController.popBackStackOr(Routes.SETTINGS) },
            )
        }

        composable(Routes.TEMPLATES) {
            TemplateCatalogScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onOpenAutomation = { id -> navController.navigate(Routes.editAutomation(id)) },
            )
        }
    }
        val mainTabRoutes =
            setOf(Routes.AUTOMATION_LIST, Routes.STUDIO, Routes.EXECUTION_LOG, Routes.SETTINGS)
        LiveModeFloatingPill(
            activeCount = liveSummary.first,
            label = liveSummary.second,
            dimPercent = liveDimPercent,
            onClick = ::openQuickDeck,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (currentRoute in mainTabRoutes) 96.dp else 24.dp),
        )
    }
}

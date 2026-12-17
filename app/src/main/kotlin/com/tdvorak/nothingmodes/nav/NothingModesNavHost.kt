package com.tdvorak.nothingmodes.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
import com.tdvorak.nothingmodes.ui.screens.NotificationLogScreen
import com.tdvorak.nothingmodes.ui.screens.OnboardingScreen
import com.tdvorak.nothingmodes.ui.screens.PermissionHealthScreen
import com.tdvorak.nothingmodes.ui.screens.PrimaryDestination
import com.tdvorak.nothingmodes.ui.screens.PrimaryNavigationBar
import com.tdvorak.nothingmodes.ui.screens.SettingsScreen
import com.tdvorak.nothingmodes.ui.screens.TemplateCatalogScreen
import com.tdvorak.nothingmodes.ui.screens.TriggerConfigScreen
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import com.tdvorak.nothingmodes.engine.model.AutomationType
import java.net.URLEncoder

object Routes {
    const val ONBOARDING = "onboarding"
    const val GUIDE = "guide"
    const val AUTOMATION_LIST = "automations"
    const val AUTOMATION_DETAIL = "automation/{id}"
    const val CREATE_AUTOMATION = "create?type={type}"
    const val EDIT_AUTOMATION = "edit/{id}"
    const val CUSTOM_BUILDER = "builder"
    const val CUSTOM_BUILDER_EDIT = "builder/edit/{id}"
    const val AUTOMATION_GRAPH = "graph/{id}"
    const val TRIGGER_CONFIG = "trigger_config?trigger={trigger_json}"
    const val CONDITION_CATALOG = "condition_catalog"
    const val CONDITION_CONFIG = "condition_config?condition={condition_json}"
    const val ACTION_CATALOG = "action_catalog"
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

    fun createAutomation(type: AutomationType) = "create?type=${type.name}"

    fun automationDetail(id: String) = "automation/$id"

    fun editAutomation(id: String) = "edit/$id"

    fun builderEdit(id: String) = "builder/edit/$id"

    fun automationGraph(id: String) = "graph/$id"

    fun triggerConfig(triggerJson: String) = "trigger_config?trigger=" + URLEncoder.encode(triggerJson, "UTF-8")

    fun conditionConfig(conditionJson: String) = "condition_config?condition=" + URLEncoder.encode(conditionJson, "UTF-8")

    fun actionConfig(actionJson: String) = "action_config?action=" + URLEncoder.encode(actionJson, "UTF-8")
}


@Composable
private fun PrimaryBottomBar(
    selected: PrimaryDestination,
    onHomeTab: (AutomationType) -> Unit,
    onActivity: () -> Unit,
    onSettings: () -> Unit,
) {
    PrimaryNavigationBar(
        selected = selected,
        modesActive = false,
        routinesActive = false,
        onSelect = { destination ->
            when (destination) {
                PrimaryDestination.MODES -> onHomeTab(AutomationType.MODE)
                PrimaryDestination.ROUTINES -> onHomeTab(AutomationType.ROUTINE)
                PrimaryDestination.ACTIVITY -> onActivity()
                PrimaryDestination.SETTINGS -> onSettings()
            }
        },
    )
}

@Composable
fun NothingModesNavHost(navController: NavHostController = rememberNavController()) {
    val context = androidx.compose.ui.platform.LocalContext.current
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
            GuideScreen(onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) })
        }

        composable(Routes.AUTOMATION_LIST) { entry ->
            AutomationListScreen(
                onAutomationClick = { id -> navController.navigate(Routes.automationDetail(id)) },
                onSettingsClick = { navigatePrimary(Routes.SETTINGS) },
                onLogClick = { navigatePrimary(Routes.EXECUTION_LOG) },
                onCreateClick = { type -> navController.navigate(Routes.createAutomation(type)) },
                onTemplatesClick = { navController.navigate(Routes.TEMPLATES) },
                onGuideClick = { navController.navigate(Routes.GUIDE) },
                onHealthClick = { navController.navigate(Routes.PERMISSION_HEALTH) },
                savedMessageFlow = entry.savedStateHandle.getStateFlow("mode_saved_msg", ""),
                onSavedMessageConsumed = { entry.savedStateHandle["mode_saved_msg"] = "" },
                requestedTabFlow = entry.savedStateHandle.getStateFlow("home_tab", ""),
                onRequestedTabConsumed = { entry.savedStateHandle["home_tab"] = "" },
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
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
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
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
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
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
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
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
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
                onConfigureTrigger = { json ->
                    navController.navigate(Routes.triggerConfig(json))
                },
                onAddCondition = { navController.navigate(Routes.CONDITION_CATALOG) },
                onEditCondition = { json ->
                    navController.navigate(Routes.conditionConfig(json))
                },
                onAddAction = { navController.navigate(Routes.ACTION_CATALOG) },
                onEditAction = { json ->
                    navController.navigate(Routes.actionConfig(json))
                },
            )
        }

        composable(
            route = Routes.TRIGGER_CONFIG,
            arguments = listOf(navArgument("trigger_json") { type = NavType.StringType }),
        ) { backStackEntry ->
            val json = backStackEntry.arguments?.getString("trigger_json") ?: ""
            TriggerConfigScreen(
                triggerJson = json,
                navController = navController,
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
                bottomBar = {
                    PrimaryBottomBar(
                        selected = PrimaryDestination.ACTIVITY,
                        onHomeTab = ::navigateHomeTab,
                        onActivity = {},
                        onSettings = { navigatePrimary(Routes.SETTINGS) },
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
        composable(Routes.GLYPH_EDITOR) {
            GlyphEditorScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                onOpenMuseum = { navController.navigate(Routes.GLYPH_MUSEUM) },
            )
        }
        composable(Routes.GLYPH_MUSEUM) {
            IntegratedBrowserScreen(
                startUrl = "https://app.glyphmuseum.com",
                title = "Glyph Museum",
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
            )
        }
        composable(Routes.COMMUNITY_LIBRARY) {
            IntegratedBrowserScreen(
                startUrl = "https://nothing-modes-infos-team.tdvorak.dev/library",
                title = "Feature Library",
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) },
                bottomBar = {
                    PrimaryBottomBar(
                        selected = PrimaryDestination.SETTINGS,
                        onHomeTab = ::navigateHomeTab,
                        onActivity = { navigatePrimary(Routes.EXECUTION_LOG) },
                        onSettings = {},
                    )
                },
                onOnboarding = { navController.navigate(Routes.ONBOARDING) },
                onGuide = { navController.navigate(Routes.GUIDE) },
                onGlyphPreview = { navController.navigate(Routes.GLYPH_PREVIEW) },
                onNotificationLog = { navController.navigate(Routes.NOTIFICATION_LOG) },
                onQuickSettings = { navController.navigate(Routes.QUICK_SETTINGS) },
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
            TemplateCatalogScreen(onBack = { navController.popBackStackOr(Routes.AUTOMATION_LIST) })
        }
    }
}

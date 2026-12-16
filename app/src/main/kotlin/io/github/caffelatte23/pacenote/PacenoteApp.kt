package io.github.caffelatte23.pacenote

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import kotlinx.serialization.Serializable

@Serializable internal data object Now

@Serializable internal data object Summary

@Serializable internal data object Routines

@Serializable internal data class Detail(
    val routineId: String,
)

@Serializable internal data class Edit(
    val routineId: String,
)

@Serializable internal data object Add

@Serializable internal data object ThemePicker

@Serializable internal data object Settings

@Serializable internal data object Archive

@Serializable internal data object Onboarding

@Composable
internal fun PacenoteApp(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as PacenoteApplication
    val onboarded = LocalSettings.current.onboarded
    val initial = remember { if (app.skipOnboarding || onboarded) Now else Onboarding }
    AppNavigation(initial, modifier)
}

@Composable
private fun AppNavigation(
    initial: Any,
    modifier: Modifier = Modifier,
) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val selected = tabs.find { entry?.destination?.hasRoute(it.route::class) ?: (it.route == initial) }
    Column(modifier.fillMaxSize().background(LocalPacenoteColors.current.bg)) {
        NavHost(
            controller,
            startDestination = initial,
            modifier = Modifier.weight(1f).safeDrawingPadding(),
            enterTransition = { Motion.enter() },
            exitTransition = { Motion.exit() },
            popEnterTransition = {
                Motion.enter(
                    back = tabs.none { initialState.destination.hasRoute(it.route::class) },
                )
            },
            popExitTransition = { Motion.exit() },
            predictivePopEnterTransition = { Motion.enter(back = true) },
            predictivePopExitTransition = { Motion.exit() },
        ) {
            destinations(controller)
        }
        val bar = updateTransition(selected)
        bar.AnimatedVisibility(
            visible = { it != null },
            enter = fadeIn(Motion.screen()) + expandVertically(Motion.screen(), expandFrom = Alignment.Bottom),
            exit = Motion.exit() + shrinkVertically(Motion.change(), shrinkTowards = Alignment.Bottom),
        ) {
            val visibleTab = selected ?: bar.currentState ?: return@AnimatedVisibility
            BottomTabs(visibleTab, onSelect = { tab ->
                if (selected == null) return@BottomTabs
                controller.navigate(tab.route) {
                    popUpTo<Now> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            })
        }
    }
}

private fun NavGraphBuilder.destinations(controller: NavHostController) {
    composable<Now>(deepLinks = listOf(navDeepLink<Now>(basePath = "pacenote://app/now"))) {
        NowScreen(
            onDetail = { controller.navigate(Detail(it.value.toString())) },
            onAdd = { controller.navigate(Add) },
        )
    }
    composable<Summary>(deepLinks = listOf(navDeepLink<Summary>(basePath = "pacenote://app/summary"))) {
        SummaryScreen(onDetail = { controller.navigate(Detail(it.value.toString())) })
    }
    composable<Routines>(deepLinks = listOf(navDeepLink<Routines>(basePath = "pacenote://app/routines"))) {
        RoutinesScreen(onNavigate = { controller.navigate(it) })
    }
    composable<Detail>(deepLinks = listOf(navDeepLink<Detail>(basePath = "pacenote://app/detail"))) {
        val id = it.toRoute<Detail>().routineId
        DetailScreen(id, onBack = { controller.popBackStack() }, onEdit = { controller.navigate(Edit(id)) })
    }
    composable<Edit>(deepLinks = listOf(navDeepLink<Edit>(basePath = "pacenote://app/edit"))) {
        EditScreen(it.toRoute<Edit>().routineId, onClose = { controller.navigateUp() })
    }
    composable<Add>(deepLinks = listOf(navDeepLink<Add>(basePath = "pacenote://app/add"))) {
        EditScreen(null, onClose = { controller.navigateUp() })
    }
    composable<ThemePicker>(deepLinks = listOf(navDeepLink<ThemePicker>(basePath = "pacenote://app/theme"))) {
        ThemeScreen(onBack = { controller.navigateUp() })
    }
    composable<Settings>(deepLinks = listOf(navDeepLink<Settings>(basePath = "pacenote://app/settings"))) {
        SettingsScreen(onBack = { controller.navigateUp() }, onTheme = { controller.navigate(ThemePicker) })
    }
    composable<Archive>(deepLinks = listOf(navDeepLink<Archive>(basePath = "pacenote://app/archive"))) {
        ArchiveScreen(onClose = { controller.navigateUp() })
    }
    composable<Onboarding>(
        deepLinks = listOf(navDeepLink<Onboarding>(basePath = "pacenote://app/onboarding")),
    ) {
        OnboardingScreen(onDone = {
            controller.navigate(Now) {
                popUpTo<Onboarding> { inclusive = true }
                launchSingleTop = true
            }
        })
    }
}

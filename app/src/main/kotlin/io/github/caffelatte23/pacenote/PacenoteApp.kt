package io.github.caffelatte23.pacenote

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
    // 画面の大きさを変えずにタブを重ね、出入りのたびに画面全体を測り直さない。
    var barHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val inset = WindowInsets.navigationBars.getBottom(density)
    val aboveBar = Modifier.padding(bottom = with(density) { (barHeight - inset).coerceAtLeast(0).toDp() })
    Box(modifier.fillMaxSize().background(LocalPacenoteColors.current.bg)) {
        NavHost(
            controller,
            startDestination = initial,
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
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
            destinations(controller, aboveBar)
        }
        val bar = updateTransition(selected)
        bar.AnimatedVisibility(
            visible = { it != null },
            modifier =
                Modifier.align(Alignment.BottomCenter).onSizeChanged {
                    if (it.height >
                        0
                    ) {
                        barHeight = it.height
                    }
                },
            enter = fadeIn(Motion.screen()) + slideInVertically(Motion.screen()) { it },
            exit = Motion.exit() + slideOutVertically(Motion.leave()) { it },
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

private fun NavGraphBuilder.destinations(
    controller: NavHostController,
    aboveBar: Modifier,
) {
    composable<Now>(deepLinks = listOf(navDeepLink<Now>(basePath = "pacenote://app/now"))) {
        NowScreen(
            onDetail = { controller.navigate(Detail(it.value.toString())) },
            onAdd = { controller.navigate(Add) },
            modifier = aboveBar,
        )
    }
    composable<Summary>(deepLinks = listOf(navDeepLink<Summary>(basePath = "pacenote://app/summary"))) {
        SummaryScreen(onDetail = { controller.navigate(Detail(it.value.toString())) }, modifier = aboveBar)
    }
    composable<Routines>(deepLinks = listOf(navDeepLink<Routines>(basePath = "pacenote://app/routines"))) {
        RoutinesScreen(onNavigate = { controller.navigate(it) }, modifier = aboveBar)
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

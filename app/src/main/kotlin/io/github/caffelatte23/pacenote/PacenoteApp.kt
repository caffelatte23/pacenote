package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.PacenoteFonts
import kotlinx.coroutines.flow.first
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
    val completed by produceState<Boolean?>(if (app.skipOnboarding) true else null, app) {
        if (!app.skipOnboarding) {
            val settings = app.container.repository.settings
            value = settings.setting("onboarded").first() == "true"
        }
    }
    val ready = completed ?: return
    AppNavigation(if (ready) Now else Onboarding, modifier)
}

@Composable
private fun AppNavigation(
    initial: Any,
    modifier: Modifier = Modifier,
) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val selected = tabs.find { entry?.destination?.hasRoute(it.route::class) == true }
    Column(modifier.fillMaxSize().background(LocalPacenoteColors.current.bg)) {
        NavHost(controller, startDestination = initial, modifier = Modifier.weight(1f).safeDrawingPadding()) {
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
            screen<ThemePicker>("theme", R.string.theme_picker)
            screen<Settings>("settings", R.string.settings)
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
        if (selected != null) {
            BottomTabs(selected, onSelect = { tab ->
                controller.navigate(tab.route) {
                    popUpTo<Now> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            })
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.screen(
    path: String,
    title: Int,
    crossinline routineId: (T) -> String = { "" },
) {
    composable<T>(deepLinks = listOf(navDeepLink<T>(basePath = "pacenote://app/$path"))) { entry ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BasicText(
                stringResource(title, routineId(entry.toRoute<T>())),
                style =
                    TextStyle(
                        color = LocalPacenoteColors.current.ink,
                        fontFamily = PacenoteFonts.zenMaruGothic,
                        textAlign = TextAlign.Center,
                    ),
            )
        }
    }
}

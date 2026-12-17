package ir.azanten.app.presentation.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.azanten.app.presentation.screens.auth.LoginChoiceScreen
import ir.azanten.app.presentation.screens.auth.RegularLoginScreen
import ir.azanten.app.presentation.screens.auth.TvLoginScreen
import ir.azanten.app.presentation.screens.browse.AzBrowseScreen
import ir.azanten.app.presentation.screens.club.ClubScreen
import ir.azanten.app.presentation.screens.details.AzLiveDetailScreen
import ir.azanten.app.presentation.screens.details.AzMovieDetailScreen
import ir.azanten.app.presentation.screens.details.AzSeriesDetailScreen
import ir.azanten.app.presentation.screens.home.AzHomeScreen
import ir.azanten.app.presentation.screens.live.LiveScreen
import ir.azanten.app.presentation.screens.mylist.MyListScreen
import ir.azanten.app.presentation.screens.notifications.NotificationsScreen
import ir.azanten.app.presentation.screens.player.AzPlayerScreen
import ir.azanten.app.presentation.screens.player.AzPlayerTarget
import ir.azanten.app.presentation.screens.profile.ProfileScreen
import ir.azanten.app.presentation.screens.search.AzSearchScreen
import ir.azanten.app.presentation.screens.subscriptions.SubscriptionsScreen

@UnstableApi
@Composable
fun HomeFlixNavigation(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.LoginChoice.route
) {
    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Screen.Home.route) {
                saveState = true
                inclusive = false
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(220)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(220)) }
    ) {
        composable(Screen.LoginChoice.route) {
            LoginChoiceScreen(
                onSelectTvLogin = { navController.navigate(Screen.TvLogin.route) },
                onSelectRegularLogin = { navController.navigate(Screen.RegularLogin.route) }
            )
        }

        composable(Screen.TvLogin.route) {
            TvLoginScreen(
                onAuthenticated = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.LoginChoice.route) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.RegularLogin.route) {
            RegularLoginScreen(
                onAuthenticated = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.LoginChoice.route) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Auth.route) {
            LoginChoiceScreen(
                onSelectTvLogin = { navController.navigate(Screen.TvLogin.route) },
                onSelectRegularLogin = { navController.navigate(Screen.RegularLogin.route) }
            )
        }

        composable(Screen.Home.route) {
            AzHomeScreen(
                onNavigate = navigateTopLevel,
                onOpenMovie = { slug -> navController.navigate(Screen.MovieDetail.createRoute(slug)) },
                onOpenSeries = { slug -> navController.navigate(Screen.SeriesDetail.createRoute(slug)) },
                onOpenLive = { slug -> navController.navigate(Screen.LiveDetail.createRoute(slug)) },
                onOpenCategoryBrowse = { catId ->
                    navController.navigate(Screen.Browse.createRoute(categoryId = catId))
                },
                onResumePlayback = { entry ->
                    if (entry.kind == "EPISODE" && entry.seriesSlug != null && entry.seasonId != null) {
                        navController.navigate(
                            Screen.PlayEpisode.createRoute(
                                seriesSlug = entry.seriesSlug,
                                seasonId = entry.seasonId,
                                episodeId = entry.mediaId,
                                resumeSeconds = entry.positionSeconds
                            )
                        )
                    } else {
                        navController.navigate(
                            Screen.PlayMovie.createRoute(
                                movieId = entry.mediaId,
                                slug = entry.slug,
                                resumeSeconds = entry.positionSeconds
                            )
                        )
                    }
                }
            )
        }

        composable(
            route = Screen.Browse.routePattern,
            arguments = Screen.Browse.arguments
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type")?.takeIf { it.isNotBlank() }
            val catId = backStackEntry.arguments?.getLong("categoryId")?.takeIf { it > 0L }
            val search = backStackEntry.arguments?.getString("search")?.takeIf { it.isNotBlank() }
            AzBrowseScreen(
                initialType = type,
                initialCategoryId = catId,
                initialSearch = search,
                onNavigate = navigateTopLevel,
                onOpenMovie = { slug -> navController.navigate(Screen.MovieDetail.createRoute(slug)) },
                onOpenSeries = { slug -> navController.navigate(Screen.SeriesDetail.createRoute(slug)) },
                onOpenLive = { slug -> navController.navigate(Screen.LiveDetail.createRoute(slug)) }
            )
        }

        composable(Screen.Search.route) {
            AzSearchScreen(
                onNavigate = navigateTopLevel,
                onOpenMovie = { slug -> navController.navigate(Screen.MovieDetail.createRoute(slug)) },
                onOpenSeries = { slug -> navController.navigate(Screen.SeriesDetail.createRoute(slug)) },
                onOpenLive = { slug -> navController.navigate(Screen.LiveDetail.createRoute(slug)) }
            )
        }

        composable(Screen.Live.route) {
            LiveScreen(
                onNavigate = navigateTopLevel,
                onOpenLive = { slug -> navController.navigate(Screen.LiveDetail.createRoute(slug)) }
            )
        }

        composable(Screen.MyList.route) {
            MyListScreen(
                onNavigate = navigateTopLevel,
                onOpenMovie = { slug -> navController.navigate(Screen.MovieDetail.createRoute(slug)) },
                onOpenSeries = { slug -> navController.navigate(Screen.SeriesDetail.createRoute(slug)) },
                onOpenLive = { slug -> navController.navigate(Screen.LiveDetail.createRoute(slug)) }
            )
        }

        composable(Screen.Club.route) {
            ClubScreen(onNavigate = navigateTopLevel)
        }

        composable(
            route = Screen.Subscriptions.routePattern,
            arguments = Screen.Subscriptions.arguments
        ) { backStackEntry ->
            val required = backStackEntry.arguments?.getBoolean("required") ?: false
            SubscriptionsScreen(
                requiredNotice = required,
                onNavigate = navigateTopLevel
            )
        }

        composable(Screen.Notifications.route) {
            NotificationsScreen(onNavigate = navigateTopLevel)
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigate = navigateTopLevel,
                onLoggedOut = {
                    navController.navigate(Screen.LoginChoice.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // Detail Routes
        composable(
            route = Screen.MovieDetail.routePattern,
            arguments = Screen.MovieDetail.arguments
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            AzMovieDetailScreen(
                slug = slug,
                onBack = { navController.popBackStack() },
                onPlayMovie = { movieId, movieSlug, resumeSec ->
                    navController.navigate(Screen.PlayMovie.createRoute(movieId, movieSlug, resumeSec))
                }
            )
        }

        composable(
            route = Screen.SeriesDetail.routePattern,
            arguments = Screen.SeriesDetail.arguments
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            AzSeriesDetailScreen(
                slug = slug,
                onBack = { navController.popBackStack() },
                onPlayEpisode = { seriesSlug, seasonId, episodeId ->
                    navController.navigate(Screen.PlayEpisode.createRoute(seriesSlug, seasonId, episodeId))
                }
            )
        }

        composable(
            route = Screen.LiveDetail.routePattern,
            arguments = Screen.LiveDetail.arguments
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            AzLiveDetailScreen(
                slug = slug,
                onBack = { navController.popBackStack() },
                onPlayLive = { liveSlug ->
                    navController.navigate(Screen.PlayLive.createRoute(liveSlug))
                }
            )
        }

        // Player Routes
        composable(
            route = Screen.PlayMovie.routePattern,
            arguments = Screen.PlayMovie.arguments
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getLong("movieId") ?: 0L
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            val resume = backStackEntry.arguments?.getLong("resume") ?: 0L
            AzPlayerScreen(
                target = AzPlayerTarget.Movie(movieId, slug, resume),
                onNavigateBack = { navController.popBackStack() },
                onSubscriptionRequired = {
                    navController.navigate(Screen.Subscriptions.createRoute(required = true)) {
                        popUpTo(Screen.PlayMovie.routePattern) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.PlayEpisode.routePattern,
            arguments = Screen.PlayEpisode.arguments
        ) { backStackEntry ->
            val seriesSlug = backStackEntry.arguments?.getString("seriesSlug").orEmpty()
            val seasonId = backStackEntry.arguments?.getLong("seasonId") ?: 0L
            val episodeId = backStackEntry.arguments?.getLong("episodeId") ?: 0L
            val resume = backStackEntry.arguments?.getLong("resume") ?: 0L
            AzPlayerScreen(
                target = AzPlayerTarget.Episode(seriesSlug, seasonId, episodeId, resume),
                onNavigateBack = { navController.popBackStack() },
                onSubscriptionRequired = {
                    navController.navigate(Screen.Subscriptions.createRoute(required = true)) {
                        popUpTo(Screen.PlayEpisode.routePattern) { inclusive = true }
                    }
                },
                onPlayNextEpisode = { sSlug, sId, nextEpId ->
                    navController.navigate(Screen.PlayEpisode.createRoute(sSlug, sId, nextEpId)) {
                        popUpTo(Screen.PlayEpisode.routePattern) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.PlayLive.routePattern,
            arguments = Screen.PlayLive.arguments
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            AzPlayerScreen(
                target = AzPlayerTarget.Live(slug),
                onNavigateBack = { navController.popBackStack() },
                onSubscriptionRequired = {
                    navController.navigate(Screen.Subscriptions.createRoute(required = true)) {
                        popUpTo(Screen.PlayLive.routePattern) { inclusive = true }
                    }
                }
            )
        }
    }
}

sealed class Screen(val route: String) {
    object LoginChoice : Screen("login-choice")
    object TvLogin : Screen("tv-login")
    object RegularLogin : Screen("regular-login")
    object Auth : Screen("auth")
    object Home : Screen("home")
    object Search : Screen("search")
    object Live : Screen("live")
    object MyList : Screen("my-list")
    object Club : Screen("club")
    object Notifications : Screen("notifications")
    object Profile : Screen("profile")

    object Browse : Screen("browse") {
        const val routePattern = "browse?type={type}&categoryId={categoryId}&search={search}"
        fun createRoute(type: String = "", categoryId: Long = -1L, search: String = ""): String {
            return "browse?type=${Uri.encode(type)}&categoryId=$categoryId&search=${Uri.encode(search)}"
        }
        val arguments = listOf(
            navArgument("type") { type = NavType.StringType; defaultValue = "" },
            navArgument("categoryId") { type = NavType.LongType; defaultValue = -1L },
            navArgument("search") { type = NavType.StringType; defaultValue = "" }
        )
    }

    object Subscriptions : Screen("subscriptions") {
        const val routePattern = "subscriptions?required={required}"
        fun createRoute(required: Boolean = false) = "subscriptions?required=$required"
        val arguments = listOf(
            navArgument("required") { type = NavType.BoolType; defaultValue = false }
        )
    }

    object MovieDetail : Screen("movies/{slug}") {
        const val routePattern = "movies/{slug}"
        fun createRoute(slug: String) = "movies/${Uri.encode(slug)}"
        val arguments = listOf(navArgument("slug") { type = NavType.StringType })
    }

    object SeriesDetail : Screen("serieses/{slug}") {
        const val routePattern = "serieses/{slug}"
        fun createRoute(slug: String) = "serieses/${Uri.encode(slug)}"
        val arguments = listOf(navArgument("slug") { type = NavType.StringType })
    }

    object LiveDetail : Screen("lives/{slug}") {
        const val routePattern = "lives/{slug}"
        fun createRoute(slug: String) = "lives/${Uri.encode(slug)}"
        val arguments = listOf(navArgument("slug") { type = NavType.StringType })
    }

    object PlayMovie : Screen("play/movies/{movieId}/{slug}?resume={resume}") {
        const val routePattern = "play/movies/{movieId}/{slug}?resume={resume}"
        fun createRoute(movieId: Long, slug: String, resumeSeconds: Long = 0L) =
            "play/movies/$movieId/${Uri.encode(slug)}?resume=$resumeSeconds"
        val arguments = listOf(
            navArgument("movieId") { type = NavType.LongType },
            navArgument("slug") { type = NavType.StringType },
            navArgument("resume") { type = NavType.LongType; defaultValue = 0L }
        )
    }

    object PlayEpisode : Screen("play/serieses/{seriesSlug}/{seasonId}/{episodeId}?resume={resume}") {
        const val routePattern = "play/serieses/{seriesSlug}/{seasonId}/{episodeId}?resume={resume}"
        fun createRoute(seriesSlug: String, seasonId: Long, episodeId: Long, resumeSeconds: Long = 0L) =
            "play/serieses/${Uri.encode(seriesSlug)}/$seasonId/$episodeId?resume=$resumeSeconds"
        val arguments = listOf(
            navArgument("seriesSlug") { type = NavType.StringType },
            navArgument("seasonId") { type = NavType.LongType },
            navArgument("episodeId") { type = NavType.LongType },
            navArgument("resume") { type = NavType.LongType; defaultValue = 0L }
        )
    }

    object PlayLive : Screen("play/lives/{slug}") {
        const val routePattern = "play/lives/{slug}"
        fun createRoute(slug: String) = "play/lives/${Uri.encode(slug)}"
        val arguments = listOf(navArgument("slug") { type = NavType.StringType })
    }
}

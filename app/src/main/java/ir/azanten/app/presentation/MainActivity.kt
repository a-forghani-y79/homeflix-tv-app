package ir.azanten.app.presentation

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import ir.azanten.app.data.local.auth.TokenManager
import ir.azanten.app.presentation.navigation.HomeFlixNavigation
import ir.azanten.app.presentation.navigation.Screen
import ir.azanten.app.presentation.theme.HomeFlixTVTheme
import ir.azanten.app.presentation.theme.PrimeBg
import ir.azanten.app.presentation.theme.PrimeBlue
import ir.azanten.app.presentation.update.AppUpdateHost
import ir.azanten.app.presentation.update.AppUpdateViewModel
import ir.azanten.app.util.DeviceCapabilities
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val AUTH_UNINITIALIZED = "__UNINITIALIZED__"

@UnstableApi
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Lock TVs to landscape, allow phones/tablets to rotate naturally (player locks landscape during playback)
        requestedOrientation = if (DeviceCapabilities.isTv(this)) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        setContent {
            val accessToken by tokenManager.getAccessToken.collectAsState(initial = AUTH_UNINITIALIZED)
            val base = LocalDensity.current

            CompositionLocalProvider(
                LocalDensity provides Density(density = base.density, fontScale = 1f),
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                HomeFlixTVTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (accessToken == AUTH_UNINITIALIZED) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(PrimeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PrimeBlue)
                            }
                        } else {
                            val startDest = if (accessToken.isNullOrBlank()) {
                                Screen.LoginChoice.route
                            } else {
                                Screen.Home.route
                            }
                            val updateViewModel: AppUpdateViewModel = hiltViewModel()
                            HomeFlixNavigation(startDestination = startDest)
                            AppUpdateHost(viewModel = updateViewModel)
                        }
                    }
                }
            }
        }
    }
}

package de.touchgrass.ui.auth

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import de.touchgrass.AppContainer
import de.touchgrass.ui.screen
import kotlinx.serialization.Serializable

@Serializable object LoginRoute
@Serializable object RegisterRoute

@Composable
fun AuthNavigation(container: AppContainer) {
    val navController = rememberNavController()

    Scaffold { innerPadding ->
        NavHost(
            navController,
            startDestination = LoginRoute,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            screen<LoginRoute> {
                LoginScreen(
                    viewModel = viewModel { LoginViewModel(container.api, container.session) },
                    onRegisterClick = { navController.navigate(RegisterRoute) },
                )
            }
            screen<RegisterRoute> {
                RegisterScreen(
                    viewModel = viewModel { RegisterViewModel(container.api, container.session) },
                    onLoginClick = { navController.popBackStack() },
                )
            }
        }
    }
}
